package com.ourkompos.backend.dto.product;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class UpdateProductRequest {

    @NotBlank(message = "Nama produk wajib diisi")
    @Size(max = 100, message = "Nama produk maksimal 100 karakter")
    private String namaProduk;

    @NotNull(message = "Berat kemasan (kg) wajib diisi")
    @DecimalMin(value = "0.01", message = "Berat kemasan harus lebih dari 0 kg")
    private BigDecimal beratKemasanKg;

    @NotNull(message = "Harga normal wajib diisi")
    @DecimalMin(value = "0.01", message = "Harga normal harus lebih dari 0")
    private BigDecimal hargaNormal;

    @NotNull(message = "Harga dasar penyetor wajib diisi")
    @DecimalMin(value = "0.00", message = "Harga dasar penyetor tidak boleh negatif")
    private BigDecimal hargaDasarPenyetor;

    @NotNull(message = "Stok kemasan wajib diisi")
    @Min(value = 0, message = "Stok kemasan tidak boleh negatif")
    private Integer stokKemasan;

    @NotNull(message = "Status aktif produk wajib diisi")
    private Boolean isActive;
}
