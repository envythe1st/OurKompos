package com.ourkompos.backend.dto.deposit;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class CreateDepositRequest {

    private Integer wargaId;

    private String qrToken;

    @NotNull(message = "Berat timbangan (kg) wajib diisi")
    @DecimalMin(value = "0.01", message = "Berat timbangan harus lebih dari 0 kg")
    private BigDecimal beratKg;

    private String catatanPilahan;
}
