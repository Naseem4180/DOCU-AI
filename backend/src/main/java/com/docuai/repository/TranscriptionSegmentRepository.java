package com.docuai.repository;

import com.docuai.model.TranscriptionSegment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TranscriptionSegmentRepository extends JpaRepository<TranscriptionSegment, Long> {
    List<TranscriptionSegment> findByDocumentIdOrderByStartTime(Long documentId);

    @Query("SELECT ts FROM TranscriptionSegment ts WHERE ts.document.id = :documentId " +
           "AND LOWER(ts.segmentText) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "ORDER BY ts.startTime ASC")
    List<TranscriptionSegment> findByDocumentIdAndKeyword(
            @Param("documentId") Long documentId,
            @Param("keyword") String keyword);
}
