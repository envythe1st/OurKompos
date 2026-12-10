package com.ourkompos.backend.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "waste_deposits")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WasteDeposit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "warga_id", nullable = false)
    private User warga;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "batch_id", nullable = false)
    private CompostBatch batch;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "petugas_id", nullable = false)
    private User petugas;

    @Column(name = "berat_kg", precision = 10, scale = 2, nullable = false)
    private BigDecimal beratKg;

    @Column(name = "kredit_diskon_didapat", precision = 10, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal kreditDiskonDidapat = BigDecimal.ZERO;

    @Column(name = "catatan_pilahan", columnDefinition = "TEXT")
    private String catatanPilahan;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void prePersist() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (kreditDiskonDidapat == null) {
            kreditDiskonDidapat = BigDecimal.ZERO;
        }
    }
}
