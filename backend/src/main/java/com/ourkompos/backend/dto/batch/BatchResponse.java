package com.ourkompos.backend.dto.batch;

import com.ourkompos.backend.entity.BatchStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BatchResponse {
    private Integer id;
    private String kodeBatch;
    private BatchStatus statusProses;
    private BigDecimal totalOrganikKg;
    private BigDecimal hasilPanenKg;
    private BigDecimal sisaCurahKg;
    private LocalDate tglMulaiFermentasi;
    private LocalDate estimasiPanen;
    private LocalDate tglPanenAktual;
}
