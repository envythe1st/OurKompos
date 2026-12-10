package com.ourkompos.backend.dto.batch;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

@Data
public class StartFermentationRequest {

    @NotNull(message = "Tanggal mulai fermentasi wajib diisi")
    private LocalDate tglMulaiFermentasi;

    @NotNull(message = "Estimasi tanggal panen wajib diisi")
    private LocalDate estimasiPanen;
}
