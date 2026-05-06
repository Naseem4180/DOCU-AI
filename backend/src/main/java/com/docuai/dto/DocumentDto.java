package com.docuai.dto;

import com.docuai.model.Document;
import com.docuai.model.TranscriptionSegment;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

public class DocumentDto {

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class Response {
        private Long id;
        private String fileName;
        private String originalFileName;
        private Document.FileType fileType;
        private Long fileSize;
        private String mimeType;
        private Document.ProcessingStatus status;
        private String summary;
        private Double durationSeconds;
        private String errorMessage;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;

        public static Response from(Document doc) {
            return Response.builder()
                    .id(doc.getId())
                    .fileName(doc.getFileName())
                    .originalFileName(doc.getOriginalFileName())
                    .fileType(doc.getFileType())
                    .fileSize(doc.getFileSize())
                    .mimeType(doc.getMimeType())
                    .status(doc.getStatus())
                    .summary(doc.getSummary())
                    .durationSeconds(doc.getDurationSeconds())
                    .errorMessage(doc.getErrorMessage())
                    .createdAt(doc.getCreatedAt())
                    .updatedAt(doc.getUpdatedAt())
                    .build();
        }
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class DetailResponse {
        private Long id;
        private String fileName;
        private String originalFileName;
        private Document.FileType fileType;
        private Long fileSize;
        private String mimeType;
        private Document.ProcessingStatus status;
        private String extractedText;
        private String summary;
        private Double durationSeconds;
        private List<SegmentDto> transcriptionSegments;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;

        public static DetailResponse from(Document doc) {
            return DetailResponse.builder()
                    .id(doc.getId())
                    .fileName(doc.getFileName())
                    .originalFileName(doc.getOriginalFileName())
                    .fileType(doc.getFileType())
                    .fileSize(doc.getFileSize())
                    .mimeType(doc.getMimeType())
                    .status(doc.getStatus())
                    .extractedText(doc.getExtractedText())
                    .summary(doc.getSummary())
                    .durationSeconds(doc.getDurationSeconds())
                    .createdAt(doc.getCreatedAt())
                    .updatedAt(doc.getUpdatedAt())
                    .build();
        }
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class SegmentDto {
        private Long id;
        private String segmentText;
        private Double startTime;
        private Double endTime;
        private String speaker;
        private Double confidence;

        public static SegmentDto from(TranscriptionSegment seg) {
            return SegmentDto.builder()
                    .id(seg.getId())
                    .segmentText(seg.getSegmentText())
                    .startTime(seg.getStartTime())
                    .endTime(seg.getEndTime())
                    .speaker(seg.getSpeaker())
                    .confidence(seg.getConfidence())
                    .build();
        }
    }

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class TimestampResult {
        private String topic;
        private List<SegmentDto> segments;
        private Double firstOccurrence;
    }
}
