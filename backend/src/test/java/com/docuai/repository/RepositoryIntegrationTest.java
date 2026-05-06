package com.docuai.repository;

import com.docuai.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;

@DataJpaTest
@ActiveProfiles("test")
class RepositoryIntegrationTest {

    @Autowired private UserRepository userRepository;
    @Autowired private DocumentRepository documentRepository;
    @Autowired private TranscriptionSegmentRepository segmentRepository;
    @Autowired private ChatSessionRepository sessionRepository;
    @Autowired private ChatMessageRepository messageRepository;

    private User savedUser;

    @BeforeEach
    void setUp() {
        savedUser = userRepository.save(User.builder()
                .username("testuser").email("test@example.com")
                .password("hashedpass").role(User.Role.USER).build());
    }

    // --- User Repository ---
    @Test
    @SuppressWarnings("null")
    void userRepository_FindByUsername_ReturnsUser() {
        Optional<User> found = userRepository.findByUsername("testuser");
        assertThat(found).isPresent();
        assertThat(found.get().getEmail()).isEqualTo("test@example.com");
    }

    @Test
    void userRepository_FindByEmail_ReturnsUser() {
        assertThat(userRepository.findByEmail("test@example.com")).isPresent();
    }

    @Test
    void userRepository_ExistsByUsername_ReturnsTrue() {
        assertThat(userRepository.existsByUsername("testuser")).isTrue();
        assertThat(userRepository.existsByUsername("nonexistent")).isFalse();
    }

    @Test
    void userRepository_ExistsByEmail_ReturnsTrue() {
        assertThat(userRepository.existsByEmail("test@example.com")).isTrue();
    }

    // --- Document Repository ---
    @Test
    void documentRepository_FindByUserId_ReturnsPaginated() {
        Document doc = documentRepository.save(Document.builder()
                .user(savedUser).fileName("f.pdf").originalFileName("f.pdf")
                .fileType(Document.FileType.PDF).fileSize(100L).filePath("/tmp/f.pdf")
                .status(Document.ProcessingStatus.READY).build());

        Page<Document> page = documentRepository.findByUserId(savedUser.getId(), PageRequest.of(0, 10));
        assertThat(page.getContent()).hasSize(1);
        assertThat(page.getContent().get(0).getId()).isEqualTo(doc.getId());
    }

    @Test
    void documentRepository_FindByIdAndUserId_ReturnsDoc() {
        Document doc = documentRepository.save(Document.builder()
                .user(savedUser).fileName("f.pdf").originalFileName("f.pdf")
                .fileType(Document.FileType.PDF).fileSize(100L).filePath("/tmp/f.pdf")
                .status(Document.ProcessingStatus.READY).build());

        assertThat(documentRepository.findByIdAndUserId(doc.getId(), savedUser.getId())).isPresent();
        assertThat(documentRepository.findByIdAndUserId(doc.getId(), 999L)).isEmpty();
    }

    @Test
    void documentRepository_SearchByQuery_FindsMatch() {
        documentRepository.save(Document.builder()
                .user(savedUser).fileName("ai.pdf").originalFileName("ai_paper.pdf")
                .fileType(Document.FileType.PDF).fileSize(200L).filePath("/tmp/ai.pdf")
                .extractedText("Machine learning and neural networks").
                status(Document.ProcessingStatus.READY).build());

        List<Document> results = documentRepository.searchByUserIdAndQuery(savedUser.getId(), "neural");
        assertThat(results).hasSize(1);
    }

    @Test
    void documentRepository_CountByUserId_ReturnsCount() {
        documentRepository.save(Document.builder()
                .user(savedUser).fileName("f.pdf").originalFileName("f.pdf")
                .fileType(Document.FileType.PDF).fileSize(100L).filePath("/tmp/f.pdf")
                .status(Document.ProcessingStatus.READY).build());

        assertThat(documentRepository.countByUserId(savedUser.getId())).isEqualTo(1L);
    }

    // --- TranscriptionSegment Repository ---
    @Test
    void segmentRepository_FindByDocumentAndKeyword_ReturnsMatches() {
        Document doc = documentRepository.save(Document.builder()
                .user(savedUser).fileName("v.mp4").originalFileName("v.mp4")
                .fileType(Document.FileType.VIDEO).fileSize(500L).filePath("/tmp/v.mp4")
                .status(Document.ProcessingStatus.READY).build());

        segmentRepository.save(TranscriptionSegment.builder()
                .document(doc).segmentText("Hello world this is a test")
                .startTime(0.0).endTime(5.0).build());
        segmentRepository.save(TranscriptionSegment.builder()
                .document(doc).segmentText("No match here")
                .startTime(5.0).endTime(10.0).build());

        List<TranscriptionSegment> results = segmentRepository
                .findByDocumentIdAndKeyword(doc.getId(), "Hello");
        assertThat(results).hasSize(1);
        assertThat(results.get(0).getStartTime()).isEqualTo(0.0);
    }

    @Test
    void segmentRepository_FindByDocumentIdOrderByStartTime_ReturnsSorted() {
        Document doc = documentRepository.save(Document.builder()
                .user(savedUser).fileName("v.mp4").originalFileName("v.mp4")
                .fileType(Document.FileType.VIDEO).fileSize(500L).filePath("/tmp/v.mp4")
                .status(Document.ProcessingStatus.READY).build());

        segmentRepository.save(TranscriptionSegment.builder()
                .document(doc).segmentText("Second").startTime(10.0).endTime(15.0).build());
        segmentRepository.save(TranscriptionSegment.builder()
                .document(doc).segmentText("First").startTime(0.0).endTime(5.0).build());

        List<TranscriptionSegment> segs = segmentRepository
                .findByDocumentIdOrderByStartTime(doc.getId());
        assertThat(segs.get(0).getStartTime()).isLessThan(segs.get(1).getStartTime());
    }
}
