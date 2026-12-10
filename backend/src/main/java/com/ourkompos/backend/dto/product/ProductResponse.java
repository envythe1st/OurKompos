package com.ourkompos.backend.dto.product;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductResponse {
    private Integer id;
    private String namaProduk;
    private BigDecimal beratKemasanKg;
    private BigDecimal hargaNormal;
    private BigDecimal hargaDasarPenyetor;
    private BigDecimal estimasiHargaWarga;
    private Integer stokKemasan;
    private Boolean isActive;
}
