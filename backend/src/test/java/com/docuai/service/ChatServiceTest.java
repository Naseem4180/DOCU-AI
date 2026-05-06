package com.docuai.service;

import com.docuai.dto.ChatDto;
import com.docuai.exception.ResourceNotFoundException;
import com.docuai.model.*;
import com.docuai.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChatServiceTest {

    @Mock private ChatSessionRepository sessionRepository;
    @Mock private ChatMessageRepository messageRepository;
    @Mock private DocumentRepository documentRepository;
    @Mock private TranscriptionSegmentRepository segmentRepository;
    @Mock private OpenAiService openAiService;

    @InjectMocks private ChatService chatService;

    private User testUser;
    private Document testDocument;
    private ChatSession testSession;

    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .id(1L)
                .username("testuser")
                .email("test@example.com")
                .password("password")
                .build();

        testDocument = Document.builder()
                .id(1L)
                .user(testUser)
                .originalFileName("test.pdf")
                .fileName("test.pdf")
                .fileType(Document.FileType.PDF)
                .status(Document.ProcessingStatus.READY)
                .extractedText("Document content about AI.")
                .fileSize(1024L)
                .build();

        testSession = ChatSession.builder()
                .id(1L)
                .user(testUser)
                .title("Test Session")
                .documents(new HashSet<>(Set.of(testDocument)))
                .build();
    }

    @Test
    @SuppressWarnings("null")
    void createSession_WithValidDocuments_CreatesSession() {
        ChatDto.CreateSessionRequest req = ChatDto.CreateSessionRequest.builder()
                .documentIds(Set.of(1L))
                .title("My Session")
                .build();

        when(documentRepository.findByIdAndUserId(1L, 1L))
                .thenReturn(Optional.of(testDocument));
        when(sessionRepository.save(any()))
                .thenReturn(testSession);

        ChatDto.SessionResponse res = chatService.createSession(req, testUser);

        assertThat(res.getTitle()).isEqualTo("Test Session");
    }

    @Test
    @SuppressWarnings("null")
    void createSession_WithNonReadyDocument_ThrowsException() {
        testDocument.setStatus(Document.ProcessingStatus.PROCESSING);

        ChatDto.CreateSessionRequest req = ChatDto.CreateSessionRequest.builder()
                .documentIds(Set.of(1L))
                .build();

        when(documentRepository.findByIdAndUserId(1L, 1L))
                .thenReturn(Optional.of(testDocument));

        assertThatThrownBy(() -> chatService.createSession(req, testUser))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @SuppressWarnings("null")
    void createSession_WithInvalidDocumentId_ThrowsNotFound() {
        ChatDto.CreateSessionRequest req = ChatDto.CreateSessionRequest.builder()
                .documentIds(Set.of(99L))
                .build();

        when(documentRepository.findByIdAndUserId(99L, 1L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> chatService.createSession(req, testUser))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @SuppressWarnings("null")
    void getUserSessions_ReturnsPaginatedSessions() {
        when(sessionRepository.findByUserIdOrderByUpdatedAtDesc(eq(1L), any()))
                .thenReturn(new PageImpl<>(List.of(testSession)));

        var result = chatService.getUserSessions(testUser, PageRequest.of(0, 10));

        assertThat(result.getContent()).hasSize(1);
    }

    @Test
    @SuppressWarnings("null")
    void getSessionDetail_WithValidId_ReturnsDetail() {
        when(sessionRepository.findByIdAndUserId(1L, 1L))
                .thenReturn(Optional.of(testSession));
        when(messageRepository.findBySessionIdOrderByCreatedAtAsc(1L))
                .thenReturn(List.of());

        ChatDto.SessionDetailResponse detail =
                chatService.getSessionDetail(1L, testUser);

        assertThat(detail.getId()).isEqualTo(1L);
    }

    @Test
    @SuppressWarnings("null")
    void getSessionDetail_WithInvalidId_ThrowsNotFound() {
        when(sessionRepository.findByIdAndUserId(99L, 1L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> chatService.getSessionDetail(99L, testUser))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @SuppressWarnings("null")
    void sendMessage_WithValidSession_ReturnsAssistantMessage() {
        ChatDto.SendMessageRequest req = ChatDto.SendMessageRequest.builder()
                .content("What is this about?")
                .build();

        ChatMessage saved = ChatMessage.builder()
                .id(2L)
                .session(testSession)
                .role(ChatMessage.MessageRole.ASSISTANT)
                .content("It is about AI.")
                .tokensUsed(100)
                .build();

        when(sessionRepository.findByIdAndUserId(1L, 1L))
                .thenReturn(Optional.of(testSession));

        when(messageRepository.save(any()))
                .thenReturn(saved);

        // ✅ KEEP THIS (used internally)
        lenient().when(segmentRepository.findByDocumentIdOrderByStartTime(anyLong()))
        .thenReturn(List.of());

        when(openAiService.chatCompletion(anyList(), anyString()))
                .thenReturn(new OpenAiService.ChatCompletionResult(
                        "It is about AI.", 100
                ));

        ChatDto.MessageResponse response =
                chatService.sendMessage(1L, req, testUser);

        assertThat(response.getRole())
                .isEqualTo(ChatMessage.MessageRole.ASSISTANT);
    }

    @Test
    @SuppressWarnings("null")
    void deleteSession_WithValidId_DeletesSession() {
        when(sessionRepository.findByIdAndUserId(1L, 1L))
                .thenReturn(Optional.of(testSession));

        chatService.deleteSession(1L, testUser);

        verify(sessionRepository).delete(testSession);
    }

    @Test
    void deleteSession_WithInvalidId_ThrowsNotFound() {
        when(sessionRepository.findByIdAndUserId(99L, 1L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> chatService.deleteSession(99L, testUser))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}