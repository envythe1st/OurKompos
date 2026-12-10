package com.ourkompos.backend.dto.deposit;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DepositResponse {
    private Integer id;
    private Integer wargaId;
    private String namaWarga;
    private String noRumah;
    private Integer batchId;
    private String kodeBatch;
    private Integer petugasId;
    private String namaPetugas;
    private BigDecimal beratKg;
    private BigDecimal kreditDiskonDidapat;
    private String catatanPilahan;
    private LocalDateTime createdAt;
}
