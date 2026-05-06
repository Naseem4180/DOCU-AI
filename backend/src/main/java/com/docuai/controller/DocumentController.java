package com.docuai.controller;

import com.docuai.dto.DocumentDto;
import com.docuai.dto.response.ApiResponse;
import com.docuai.model.User;
import com.docuai.service.DocumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;

@RestController
@RequestMapping("/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documentService;

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<DocumentDto.Response>> upload(
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal User user) throws IOException {
        DocumentDto.Response response = documentService.uploadDocument(file, user);
        return ResponseEntity.ok(ApiResponse.success("File uploaded and processing started", response));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<ApiResponse.PageResponse<DocumentDto.Response>>> getDocuments(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal User user) {
        var pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        var result = documentService.getUserDocuments(user, pageable);
        return ResponseEntity.ok(ApiResponse.success(ApiResponse.PageResponse.from(result)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<DocumentDto.DetailResponse>> getDocument(
            @PathVariable Long id,
            @AuthenticationPrincipal User user) {
        DocumentDto.DetailResponse response = documentService.getDocumentDetail(id, user);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/{id}/timestamps")
    public ResponseEntity<ApiResponse<DocumentDto.TimestampResult>> getTimestamps(
            @PathVariable Long id,
            @RequestParam String topic,
            @AuthenticationPrincipal User user) {
        DocumentDto.TimestampResult result = documentService.getTimestamps(id, topic, user);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @GetMapping("/{id}/stream")
    public ResponseEntity<Resource> streamFile(
            @PathVariable Long id,
            @AuthenticationPrincipal User user) {
        File file = documentService.getDocumentFile(id, user);
        Resource resource = new FileSystemResource(file);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + file.getName() + "\"")
                .header(HttpHeaders.ACCEPT_RANGES, "bytes")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(resource);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteDocument(
            @PathVariable Long id,
            @AuthenticationPrincipal User user) {
        documentService.deleteDocument(id, user);
        return ResponseEntity.ok(ApiResponse.<Void>success("Document deleted successfully", null));
    }
}
