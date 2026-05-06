package com.docuai.dto;

import com.docuai.model.ChatMessage;
import com.docuai.model.ChatSession;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class ChatDto {

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class CreateSessionRequest {
        private String title;
        @NotNull(message = "At least one document ID is required")
        private Set<Long> documentIds;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class SessionResponse {
        private Long id;
        private String title;
        private List<DocumentDto.Response> documents;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;

        public static SessionResponse from(ChatSession session) {
            return SessionResponse.builder()
                    .id(session.getId())
                    .title(session.getTitle())
                    .documents(session.getDocuments().stream()
                            .map(DocumentDto.Response::from)
                            .collect(Collectors.toList()))
                    .createdAt(session.getCreatedAt())
                    .updatedAt(session.getUpdatedAt())
                    .build();
        }
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class SendMessageRequest {
        @NotBlank(message = "Message content is required")
        private String content;
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class MessageResponse {
        private Long id;
        private ChatMessage.MessageRole role;
        private String content;
        private Double timestampReference;
        private Long documentId;
        private String documentName;
        private Integer tokensUsed;
        private LocalDateTime createdAt;

        public static MessageResponse from(ChatMessage msg) {
            return MessageResponse.builder()
                    .id(msg.getId())
                    .role(msg.getRole())
                    .content(msg.getContent())
                    .timestampReference(msg.getTimestampReference())
                    .documentId(msg.getDocument() != null ? msg.getDocument().getId() : null)
                    .documentName(msg.getDocument() != null ? msg.getDocument().getOriginalFileName() : null)
                    .tokensUsed(msg.getTokensUsed())
                    .createdAt(msg.getCreatedAt())
                    .build();
        }
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class SessionDetailResponse {
        private Long id;
        private String title;
        private List<DocumentDto.Response> documents;
        private List<MessageResponse> messages;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
    }
}
