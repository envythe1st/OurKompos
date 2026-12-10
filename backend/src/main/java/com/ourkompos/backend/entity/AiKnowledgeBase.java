package com.ourkompos.backend.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "ai_knowledge_base")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AiKnowledgeBase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "kategori_topik", length = 50, nullable = false)
    private String kategoriTopik;

    @Column(name = "pertanyaan_referensi", columnDefinition = "TEXT", nullable = false)
    private String pertanyaanReferensi;

    @Column(name = "konten_sop", columnDefinition = "TEXT", nullable = false)
    private String kontenSop;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = Boolean.TRUE;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    @PreUpdate
    void touchUpdatedAt() {
        updatedAt = LocalDateTime.now();
    }
}
