package com.ourkompos.backend.dto.finance;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CashSummaryResponse {
    private BigDecimal totalMasuk;
    private BigDecimal totalKeluar;
    private BigDecimal saldoKas;
    private List<LedgerEntryResponse> mutasi;
}
