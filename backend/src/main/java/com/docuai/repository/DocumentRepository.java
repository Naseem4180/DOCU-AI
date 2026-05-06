package com.docuai.repository;

import com.docuai.model.Document;
import com.docuai.model.Document.FileType;
import com.docuai.model.Document.ProcessingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DocumentRepository extends JpaRepository<Document, Long> {
    Page<Document> findByUserId(Long userId, Pageable pageable);
    List<Document> findByUserIdAndStatus(Long userId, ProcessingStatus status);
    List<Document> findByUserIdAndFileType(Long userId, FileType fileType);
    Optional<Document> findByIdAndUserId(Long id, Long userId);

    @Query("SELECT d FROM Document d WHERE d.user.id = :userId " +
           "AND (LOWER(d.originalFileName) LIKE LOWER(CONCAT('%', :query, '%')) " +
           "OR LOWER(d.extractedText) LIKE LOWER(CONCAT('%', :query, '%')))")
    List<Document> searchByUserIdAndQuery(@Param("userId") Long userId, @Param("query") String query);

    long countByUserId(Long userId);
    long countByUserIdAndStatus(Long userId, ProcessingStatus status);
}
