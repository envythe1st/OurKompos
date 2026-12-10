package com.ourkompos.backend.dto.batch;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class PackCompostRequest {

    @NotNull(message = "ID produk wajib diisi")
    private Integer productId;

    @NotNull(message = "Jumlah kemasan jadi wajib diisi")
    @Min(value = 1, message = "Jumlah kemasan minimal 1")
    private Integer jumlahKemasanJadi;
}
