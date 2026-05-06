package com.docuai.model;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.lang.NonNull;

import java.time.LocalDateTime;

@Entity
@Table(name = "transcription_segments")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class TranscriptionSegment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "document_id", nullable = false)
    @NonNull
    private Document document;

    @Column(name = "segment_text", nullable = false, columnDefinition = "TEXT")
    @NonNull
    private String segmentText;

    @Column(name = "start_time", nullable = false)
    @NonNull
    private Double startTime;

    @Column(name = "end_time", nullable = false)
    @NonNull
    private Double endTime;

    @Column(name = "speaker")
    private String speaker;

    @Column(name = "confidence")
    private Double confidence;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
