package com.ourkompos.backend.dto.batch;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BatchSummaryResponse {
    private BigDecimal terkumpulKg;
    private BigDecimal sedangDiprosesKg;
    private BigDecimal siapJualCurahKg;
    private BigDecimal totalHasilPanenKg;
    private Integer stokKemasanTotal;
}
