package com.docuai.service;

import com.docuai.dto.DocumentDto;
import com.docuai.exception.ResourceNotFoundException;
import com.docuai.model.Document;
import com.docuai.model.TranscriptionSegment;
import com.docuai.model.User;
import com.docuai.repository.DocumentRepository;
import com.docuai.repository.TranscriptionSegmentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DocumentServiceTest {

    @Mock private DocumentRepository documentRepository;
    @Mock private TranscriptionSegmentRepository segmentRepository;
    @Mock private DocumentProcessingService processingService;

    @InjectMocks private DocumentService documentService;

    @TempDir Path tempDir;

    private User testUser;
    private Document testDocument;

    @BeforeEach
    @SuppressWarnings("null")
    void setUp() {
        ReflectionTestUtils.setField(documentService, "uploadDir", tempDir.toString());

        testUser = User.builder().id(1L).username("testuser").email("test@example.com").password("password").build();

        testDocument = Document.builder()
                .id(1L).user(testUser).fileName("uuid_test.pdf")
                .originalFileName("test.pdf").fileType(Document.FileType.PDF)
                .fileSize(1024L).filePath(tempDir.resolve("1/uuid_test.pdf").toString())
                .mimeType("application/pdf").status(Document.ProcessingStatus.READY)
                .extractedText("Sample extracted text content").summary("Sample summary").build();
    }

    @Test
    @SuppressWarnings("null")
    void uploadDocument_WithPdf_CreatesDocumentAndTriggersProcessing() throws IOException {
        MockMultipartFile file = new MockMultipartFile("file", "test.pdf", "application/pdf", "PDF content".getBytes());
        when(documentRepository.save(any(Document.class))).thenReturn(testDocument);
        doNothing().when(processingService).processDocument(anyLong());

        DocumentDto.Response response = documentService.uploadDocument(file, testUser);

        assertThat(response).isNotNull();
        verify(documentRepository).save(any(Document.class));
        verify(processingService).processDocument(anyLong());
    }

    @Test
    void uploadDocument_WithUnsupportedType_ThrowsException() {
        MockMultipartFile file = new MockMultipartFile("file", "test.exe", "application/octet-stream", "data".getBytes());
        assertThatThrownBy(() -> documentService.uploadDocument(file, testUser))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("Unsupported file type");
    }

    @Test
    @SuppressWarnings("null")
    void getUserDocuments_ReturnsPageOfDocuments() {
        when(documentRepository.findByUserId(eq(1L), any())).thenReturn(new PageImpl<>(List.of(testDocument)));
        var result = documentService.getUserDocuments(testUser, PageRequest.of(0, 20));
        assertThat(result.getContent()).hasSize(1);
    }

    @Test
    void getDocumentDetail_WithValidId_ReturnsDetail() {
        when(documentRepository.findByIdAndUserId(1L, 1L)).thenReturn(Optional.of(testDocument));
        DocumentDto.DetailResponse response = documentService.getDocumentDetail(1L, testUser);
        assertThat(response.getExtractedText()).isEqualTo("Sample extracted text content");
    }

    @Test
    void getDocumentDetail_WithInvalidId_ThrowsNotFound() {
        when(documentRepository.findByIdAndUserId(99L, 1L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> documentService.getDocumentDetail(99L, testUser)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getTimestamps_ForPdfDocument_ThrowsException() {
        when(documentRepository.findByIdAndUserId(1L, 1L)).thenReturn(Optional.of(testDocument));
        assertThatThrownBy(() -> documentService.getTimestamps(1L, "topic", testUser))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("Timestamps only available for audio/video");
    }

    @Test
    void getTimestamps_ForAudioDocument_ReturnsMatchingSegments() {
        Document audioDoc = Document.builder().id(2L).user(testUser).fileType(Document.FileType.AUDIO)
                .status(Document.ProcessingStatus.READY).originalFileName("audio.mp3")
                .fileName("audio.mp3").filePath("/tmp/audio.mp3").fileSize(1024L).build();
        TranscriptionSegment segment = TranscriptionSegment.builder().id(1L).document(audioDoc)
                .segmentText("machine learning is great").startTime(10.5).endTime(15.0).build();

        when(documentRepository.findByIdAndUserId(2L, 1L)).thenReturn(Optional.of(audioDoc));
        when(segmentRepository.findByDocumentIdAndKeyword(2L, "machine learning")).thenReturn(List.of(segment));

        DocumentDto.TimestampResult result = documentService.getTimestamps(2L, "machine learning", testUser);
        assertThat(result.getSegments()).hasSize(1);
        assertThat(result.getFirstOccurrence()).isEqualTo(10.5);
    }

    @Test
    @SuppressWarnings("null")
    void deleteDocument_WithValidId_DeletesDocument() throws IOException {
        Path filePath = tempDir.resolve("1/test.pdf");
        filePath.getParent().toFile().mkdirs();
        filePath.toFile().createNewFile();
        Document doc = Document.builder().id(1L).user(testUser).filePath(filePath.toString())
                .originalFileName("test.pdf").fileName("test.pdf").fileSize(100L).fileType(Document.FileType.PDF).build();
        when(documentRepository.findByIdAndUserId(1L, 1L)).thenReturn(Optional.of(doc));

        documentService.deleteDocument(1L, testUser);
        verify(documentRepository).delete(doc);
    }

    @Test
    void deleteDocument_WithInvalidId_ThrowsNotFound() {
        when(documentRepository.findByIdAndUserId(99L, 1L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> documentService.deleteDocument(99L, testUser)).isInstanceOf(ResourceNotFoundException.class);
    }
}
