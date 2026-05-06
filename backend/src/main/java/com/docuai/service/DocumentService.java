package com.docuai.service;

import com.docuai.dto.DocumentDto;
import com.docuai.exception.ResourceNotFoundException;
import com.docuai.model.Document;
import com.docuai.model.User;
import com.docuai.repository.DocumentRepository;
import com.docuai.repository.TranscriptionSegmentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class DocumentService {

    private final DocumentRepository documentRepository;
    private final TranscriptionSegmentRepository segmentRepository;
    private final DocumentProcessingService processingService;

    @Value("${file.upload.dir}")
    private String uploadDir;

    private static final Set<String> ALLOWED_PDF_TYPES = Set.of("application/pdf");
    private static final Set<String> ALLOWED_AUDIO_TYPES = Set.of(
            "audio/mpeg", "audio/wav", "audio/x-wav", "audio/mp4",
            "audio/ogg", "audio/flac", "audio/x-m4a"
    );
    private static final Set<String> ALLOWED_VIDEO_TYPES = Set.of(
            "video/mp4", "video/avi", "video/quicktime",
            "video/x-matroska", "video/webm", "video/x-msvideo"
    );

    public DocumentDto.Response uploadDocument(MultipartFile file, User user) throws IOException {
        String mimeType = file.getContentType();
        Document.FileType fileType = determineFileType(mimeType);

        // Create upload directory
        Path uploadPath = Paths.get(uploadDir, String.valueOf(user.getId()));
        Files.createDirectories(uploadPath);

        // Generate unique filename
        String uniqueFileName = UUID.randomUUID() + "_" + sanitizeFileName(file.getOriginalFilename());
        Path filePath = uploadPath.resolve(uniqueFileName);

        // Save file
        Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

        // Create document record
        Document document = Document.builder()
                .user(user)
                .fileName(uniqueFileName)
                .originalFileName(file.getOriginalFilename())
                .fileType(fileType)
                .fileSize(file.getSize())
                .filePath(filePath.toString())
                .mimeType(mimeType)
                .status(Document.ProcessingStatus.UPLOADING)
                .build();

        document = documentRepository.save(document);

        // Async processing
        processingService.processDocument(document.getId());

        return DocumentDto.Response.from(document);
    }

    public Page<DocumentDto.Response> getUserDocuments(User user, Pageable pageable) {
        return documentRepository.findByUserId(user.getId(), pageable)
                .map(DocumentDto.Response::from);
    }

    public DocumentDto.DetailResponse getDocumentDetail(Long documentId, User user) {
        Document document = documentRepository.findByIdAndUserId(documentId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Document not found"));

        DocumentDto.DetailResponse response = DocumentDto.DetailResponse.from(document);

        // Add transcription segments if media
        if (document.getFileType() != Document.FileType.PDF) {
            List<DocumentDto.SegmentDto> segments = segmentRepository
                    .findByDocumentIdOrderByStartTime(documentId)
                    .stream()
                    .map(DocumentDto.SegmentDto::from)
                    .collect(Collectors.toList());
            response.setTranscriptionSegments(segments);
        }

        return response;
    }

    public DocumentDto.TimestampResult getTimestamps(Long documentId, String topic, User user) {
        Document document = documentRepository.findByIdAndUserId(documentId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Document not found"));

        if (document.getFileType() == Document.FileType.PDF) {
            throw new IllegalArgumentException("Timestamps only available for audio/video files");
        }

        List<DocumentDto.SegmentDto> matchingSegments = segmentRepository
                .findByDocumentIdAndKeyword(documentId, topic)
                .stream()
                .map(DocumentDto.SegmentDto::from)
                .collect(Collectors.toList());

        Double firstOccurrence = matchingSegments.isEmpty() ? null : matchingSegments.get(0).getStartTime();

        return DocumentDto.TimestampResult.builder()
                .topic(topic)
                .segments(matchingSegments)
                .firstOccurrence(firstOccurrence)
                .build();
    }

    @Transactional
    public void deleteDocument(Long documentId, User user) {
        Document document = documentRepository.findByIdAndUserId(documentId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Document not found"));

        // Delete physical file
        try {
            Files.deleteIfExists(Paths.get(document.getFilePath()));
        } catch (IOException e) {
            log.warn("Could not delete file: {}", document.getFilePath());
        }

        documentRepository.delete(document);
    }

    public File getDocumentFile(Long documentId, User user) {
        Document document = documentRepository.findByIdAndUserId(documentId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Document not found"));
        return new File(document.getFilePath());
    }

    private Document.FileType determineFileType(String mimeType) {
        if (mimeType == null) throw new IllegalArgumentException("Cannot determine file type");
        if (ALLOWED_PDF_TYPES.contains(mimeType)) return Document.FileType.PDF;
        if (ALLOWED_AUDIO_TYPES.contains(mimeType)) return Document.FileType.AUDIO;
        if (ALLOWED_VIDEO_TYPES.contains(mimeType)) return Document.FileType.VIDEO;
        throw new IllegalArgumentException("Unsupported file type: " + mimeType);
    }

    private String sanitizeFileName(String fileName) {
        if (fileName == null) return "file";
        return fileName.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}
