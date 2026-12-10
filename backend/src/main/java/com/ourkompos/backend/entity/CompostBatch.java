package com.ourkompos.backend.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "compost_batches")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CompostBatch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "kode_batch", length = 30, nullable = false, unique = true)
    private String kodeBatch;

    @Enumerated(EnumType.STRING)
    @Column(name = "status_proses", length = 20, nullable = false)
    @Builder.Default
    private BatchStatus statusProses = BatchStatus.TERKUMPUL;

    @Column(name = "total_organik_kg", precision = 10, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal totalOrganikKg = BigDecimal.ZERO;

    @Column(name = "hasil_panen_kg", precision = 10, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal hasilPanenKg = BigDecimal.ZERO;

    @Column(name = "sisa_curah_kg", precision = 10, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal sisaCurahKg = BigDecimal.ZERO;

    @Column(name = "tgl_mulai_fermentasi")
    private LocalDate tglMulaiFermentasi;

    @Column(name = "estimasi_panen")
    private LocalDate estimasiPanen;

    @Column(name = "tgl_panen_aktual")
    private LocalDate tglPanenAktual;
}
