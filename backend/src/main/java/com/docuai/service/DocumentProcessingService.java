package com.docuai.service;

import com.docuai.model.Document;
import com.docuai.model.TranscriptionSegment;
import com.docuai.repository.DocumentRepository;
import com.docuai.repository.TranscriptionSegmentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class DocumentProcessingService {

    private final DocumentRepository documentRepository;
    private final TranscriptionSegmentRepository segmentRepository;
    private final OpenAiService openAiService;

    @Value("${file.upload.dir}")
    private String uploadDir;

    @Async
    @Transactional
    public void processDocument(Long documentId) {
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new RuntimeException("Document not found: " + documentId));

        try {
            document.setStatus(Document.ProcessingStatus.PROCESSING);
            documentRepository.save(document);

            String extractedText = switch (document.getFileType()) {
                case PDF -> extractTextFromPdf(document.getFilePath());
                case AUDIO, VIDEO -> transcribeMediaFile(document);
            };

            document.setExtractedText(extractedText);

            // Generate summary
            if (extractedText != null && !extractedText.isBlank()) {
                String summary = openAiService.summarizeText(
                        truncateText(extractedText, 8000),
                        document.getFileType().name().toLowerCase()
                );
                document.setSummary(summary);
            }

            document.setStatus(Document.ProcessingStatus.READY);
            documentRepository.save(document);

            log.info("Successfully processed document: {}", documentId);

        } catch (Exception e) {
            log.error("Failed to process document {}: {}", documentId, e.getMessage(), e);

            document.setStatus(Document.ProcessingStatus.FAILED);
            document.setErrorMessage(e.getMessage());
            documentRepository.save(document);
        }
    }

    private String extractTextFromPdf(String filePath) throws IOException {
        File pdfFile = new File(filePath);

        try (PDDocument document = Loader.loadPDF(pdfFile)) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            return stripper.getText(document);
        }
    }

    @Transactional
    protected String transcribeMediaFile(Document document) {
        File mediaFile = new File(document.getFilePath());

        OpenAiService.TranscriptionResult result =
                openAiService.transcribeAudio(mediaFile, null);

        document.setDurationSeconds(result.duration());

        List<TranscriptionSegment> segments = new ArrayList<>();

        for (OpenAiService.SegmentInfo seg : result.segments()) {
            TranscriptionSegment segment = TranscriptionSegment.builder()
                    .document(document)
                    .segmentText(seg.text())
                    .startTime(seg.startTime())
                    .endTime(seg.endTime())
                    .confidence(Math.exp(seg.confidence()))
                    .build();

            segments.add(segment);
        }

        segmentRepository.saveAll(segments);

        return result.fullText();
    }

    private String truncateText(String text, int maxChars) {
        if (text == null || text.length() <= maxChars) return text;
        return text.substring(0, maxChars) + "... [truncated]";
    }
}