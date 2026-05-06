package com.docuai.service;

import com.docuai.dto.ChatDto;
import com.docuai.dto.DocumentDto;
import com.docuai.exception.ResourceNotFoundException;
import com.docuai.model.*;
import com.docuai.repository.ChatMessageRepository;
import com.docuai.repository.ChatSessionRepository;
import com.docuai.repository.DocumentRepository;
import com.docuai.repository.TranscriptionSegmentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ChatService {

    private final ChatSessionRepository sessionRepository;
    private final ChatMessageRepository messageRepository;
    private final DocumentRepository documentRepository;
    private final TranscriptionSegmentRepository segmentRepository;
    private final OpenAiService openAiService;

    private static final int MAX_CONTEXT_CHARS = 12000;

    @Transactional
    public ChatDto.SessionResponse createSession(ChatDto.CreateSessionRequest request, User user) {
        Set<Document> documents = new HashSet<>();
        for (Long docId : request.getDocumentIds()) {
            Document doc = documentRepository.findByIdAndUserId(docId, user.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Document not found: " + docId));
            if (doc.getStatus() != Document.ProcessingStatus.READY) {
                throw new IllegalStateException("Document is not ready: " + doc.getOriginalFileName());
            }
            documents.add(doc);
        }

        String title = request.getTitle() != null ? request.getTitle()
                : "Chat - " + documents.iterator().next().getOriginalFileName();

        ChatSession session = ChatSession.builder()
                .user(user)
                .title(title)
                .documents(documents)
                .build();

        session = sessionRepository.save(session);
        return ChatDto.SessionResponse.from(session);
    }

    public Page<ChatDto.SessionResponse> getUserSessions(User user, Pageable pageable) {
        return sessionRepository.findByUserIdOrderByUpdatedAtDesc(user.getId(), pageable)
                .map(ChatDto.SessionResponse::from);
    }

    public ChatDto.SessionDetailResponse getSessionDetail(Long sessionId, User user) {
        ChatSession session = sessionRepository.findByIdAndUserId(sessionId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Chat session not found"));

        List<ChatDto.MessageResponse> messages = messageRepository
                .findBySessionIdOrderByCreatedAtAsc(sessionId)
                .stream()
                .map(ChatDto.MessageResponse::from)
                .collect(Collectors.toList());

        return ChatDto.SessionDetailResponse.builder()
                .id(session.getId())
                .title(session.getTitle())
                .documents(session.getDocuments().stream()
                        .map(DocumentDto.Response::from)
                        .collect(Collectors.toList()))
                .messages(messages)
                .createdAt(session.getCreatedAt())
                .updatedAt(session.getUpdatedAt())
                .build();
    }

    @Transactional
    public ChatDto.MessageResponse sendMessage(Long sessionId, ChatDto.SendMessageRequest request, User user) {
        ChatSession session = sessionRepository.findByIdAndUserId(sessionId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Chat session not found"));

        // Save user message
        ChatMessage userMessage = ChatMessage.builder()
                .session(session)
                .role(ChatMessage.MessageRole.USER)
                .content(request.getContent())
                .build();
        messageRepository.save(userMessage);

        // Build context from documents
        String documentContext = buildDocumentContext(session.getDocuments());

        // Build conversation history (last 10 messages)
        List<ChatMessage> history = messageRepository.findBySessionIdOrderByCreatedAtAsc(sessionId);
        List<Map<String, String>> conversationMessages = buildConversationHistory(history);

        // System prompt
        String systemPrompt = buildSystemPrompt(documentContext, session.getDocuments());

        // Get AI response
        OpenAiService.ChatCompletionResult result = openAiService.chatCompletion(conversationMessages, systemPrompt);

        // Parse timestamp reference from response if any
        Double timestampRef = extractTimestampFromResponse(result.content(), session.getDocuments());
        Document referencedDoc = findReferencedDocument(result.content(), session.getDocuments());

        // Save assistant message
        ChatMessage assistantMessage = ChatMessage.builder()
                .session(session)
                .role(ChatMessage.MessageRole.ASSISTANT)
                .content(result.content())
                .timestampReference(timestampRef)
                .document(referencedDoc)
                .tokensUsed(result.tokensUsed())
                .build();
        assistantMessage = messageRepository.save(assistantMessage);

        return ChatDto.MessageResponse.from(assistantMessage);
    }

    @Transactional
    public void deleteSession(Long sessionId, User user) {
        ChatSession session = sessionRepository.findByIdAndUserId(sessionId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Chat session not found"));
        sessionRepository.delete(session);
    }

    private String buildDocumentContext(Set<Document> documents) {
        StringBuilder ctx = new StringBuilder();
        int remainingChars = MAX_CONTEXT_CHARS;

        for (Document doc : documents) {
            if (doc.getExtractedText() == null || doc.getExtractedText().isBlank()) continue;

            ctx.append("\n\n=== Document: ").append(doc.getOriginalFileName()).append(" ===\n");

            // Add transcription segments for media files
            if (doc.getFileType() != Document.FileType.PDF) {
                List<TranscriptionSegment> segments = segmentRepository
                        .findByDocumentIdOrderByStartTime(doc.getId());
                for (TranscriptionSegment seg : segments) {
                    String segText = String.format("[%.1fs - %.1fs] %s\n",
                            seg.getStartTime(), seg.getEndTime(), seg.getSegmentText());
                    if (ctx.length() + segText.length() > remainingChars) break;
                    ctx.append(segText);
                }
            } else {
                String text = doc.getExtractedText();
                if (text.length() > remainingChars) {
                    text = text.substring(0, remainingChars) + "... [truncated]";
                }
                ctx.append(text);
            }

            remainingChars = MAX_CONTEXT_CHARS - ctx.length();
            if (remainingChars <= 0) break;
        }

        return ctx.toString();
    }

    private String buildSystemPrompt(String documentContext, Set<Document> documents) {
        boolean hasMedia = documents.stream()
                .anyMatch(d -> d.getFileType() != Document.FileType.PDF);

        String timestampInstructions = hasMedia
                ? """
                  When answering questions about audio/video content, include the relevant timestamp in your response.
                  Format timestamps as [TIMESTAMP: X.X] where X.X is the time in seconds.
                  Example: "The speaker discusses this topic at [TIMESTAMP: 45.3]"
                  """ : "";

        return """
                You are an intelligent document Q&A assistant. You have been provided with the content
                of uploaded documents. Answer questions accurately based ONLY on the provided document content.
                
                If the answer is not found in the documents, say "I couldn't find this information in the uploaded documents."
                Be concise but thorough. Quote relevant parts when helpful.
                %s
                
                DOCUMENT CONTENT:
                %s
                """.formatted(timestampInstructions, documentContext);
    }

    private List<Map<String, String>> buildConversationHistory(List<ChatMessage> history) {
        // Take last 10 messages (5 exchanges) to stay within context limits
        int start = Math.max(0, history.size() - 10);
        return history.subList(start, history.size()).stream()
                .filter(m -> m.getRole() != ChatMessage.MessageRole.SYSTEM)
                .map(m -> Map.of(
                        "role", m.getRole().name().toLowerCase(),
                        "content", m.getContent()
                ))
                .collect(Collectors.toList());
    }

    private Double extractTimestampFromResponse(String content, Set<Document> documents) {
        boolean hasMedia = documents.stream()
                .anyMatch(d -> d.getFileType() != Document.FileType.PDF);
        if (!hasMedia) return null;

        java.util.regex.Pattern pattern = java.util.regex.Pattern.compile("\\[TIMESTAMP:\\s*(\\d+\\.?\\d*)\\]");
        java.util.regex.Matcher matcher = pattern.matcher(content);
        if (matcher.find()) {
            return Double.parseDouble(matcher.group(1));
        }
        return null;
    }

    private Document findReferencedDocument(String content, Set<Document> documents) {
        for (Document doc : documents) {
            if (content.contains(doc.getOriginalFileName())) {
                return doc;
            }
        }
        // Return first media document if timestamp found
        return documents.stream()
                .filter(d -> d.getFileType() != Document.FileType.PDF)
                .findFirst()
                .orElse(null);
    }
}
