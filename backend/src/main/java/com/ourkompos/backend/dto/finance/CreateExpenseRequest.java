package com.ourkompos.backend.dto.finance;

import com.ourkompos.backend.entity.LedgerCategory;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class CreateExpenseRequest {

    @NotNull(message = "Kategori pengeluaran wajib diisi")
    private LedgerCategory kategori;

    @NotNull(message = "Nominal pengeluaran wajib diisi")
    @DecimalMin(value = "0.01", message = "Nominal harus lebih dari 0")
    private BigDecimal nominal;

    @NotBlank(message = "Keterangan pengeluaran wajib diisi")
    private String keterangan;
}
