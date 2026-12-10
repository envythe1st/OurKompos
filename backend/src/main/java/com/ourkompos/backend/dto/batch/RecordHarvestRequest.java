package com.ourkompos.backend.dto.batch;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class RecordHarvestRequest {

    @NotNull(message = "Hasil panen (kg) wajib diisi")
    @DecimalMin(value = "0.01", message = "Hasil panen harus lebih dari 0 kg")
    private BigDecimal hasilPanenKg;

    @NotNull(message = "Tanggal panen aktual wajib diisi")
    private LocalDate tglPanenAktual;
}
