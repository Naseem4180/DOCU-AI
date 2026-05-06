package com.docuai.controller;

import com.docuai.dto.ChatDto;
import com.docuai.dto.response.ApiResponse;
import com.docuai.model.User;
import com.docuai.service.ChatService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    @PostMapping("/sessions")
    public ResponseEntity<ApiResponse<ChatDto.SessionResponse>> createSession(
            @Valid @RequestBody ChatDto.CreateSessionRequest request,
            @AuthenticationPrincipal User user) {
        ChatDto.SessionResponse session = chatService.createSession(request, user);
        return ResponseEntity.ok(ApiResponse.success("Chat session created", session));
    }

    @GetMapping("/sessions")
    public ResponseEntity<ApiResponse<ApiResponse.PageResponse<ChatDto.SessionResponse>>> getSessions(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal User user) {
        var pageable = PageRequest.of(page, size, Sort.by("updatedAt").descending());
        var result = chatService.getUserSessions(user, pageable);
        return ResponseEntity.ok(ApiResponse.success(ApiResponse.PageResponse.from(result)));
    }

    @GetMapping("/sessions/{sessionId}")
    public ResponseEntity<ApiResponse<ChatDto.SessionDetailResponse>> getSession(
            @PathVariable Long sessionId,
            @AuthenticationPrincipal User user) {
        ChatDto.SessionDetailResponse session = chatService.getSessionDetail(sessionId, user);
        return ResponseEntity.ok(ApiResponse.success(session));
    }

    @PostMapping("/sessions/{sessionId}/messages")
    public ResponseEntity<ApiResponse<ChatDto.MessageResponse>> sendMessage(
            @PathVariable Long sessionId,
            @Valid @RequestBody ChatDto.SendMessageRequest request,
            @AuthenticationPrincipal User user) {
        ChatDto.MessageResponse message = chatService.sendMessage(sessionId, request, user);
        return ResponseEntity.ok(ApiResponse.success(message));
    }

    @DeleteMapping("/sessions/{sessionId}")
    public ResponseEntity<ApiResponse<Void>> deleteSession(
            @PathVariable Long sessionId,
            @AuthenticationPrincipal User user) {
        chatService.deleteSession(sessionId, user);
        return ResponseEntity.ok(ApiResponse.<Void>success("Session deleted", null));
    }
}
