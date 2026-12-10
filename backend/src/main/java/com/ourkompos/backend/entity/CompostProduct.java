package com.ourkompos.backend.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "compost_products")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CompostProduct {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "nama_produk", length = 100, nullable = false, unique = true)
    private String namaProduk;

    @Column(name = "berat_kemasan_kg", precision = 5, scale = 2, nullable = false)
    private BigDecimal beratKemasanKg;

    @Column(name = "harga_normal", precision = 10, scale = 2, nullable = false)
    private BigDecimal hargaNormal;

    @Column(name = "harga_dasar_penyetor", precision = 10, scale = 2, nullable = false)
    private BigDecimal hargaDasarPenyetor;

    @Column(name = "stok_kemasan", nullable = false)
    @Builder.Default
    private Integer stokKemasan = 0;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = Boolean.TRUE;
}
