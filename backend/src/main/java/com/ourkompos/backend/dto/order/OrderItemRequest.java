package com.ourkompos.backend.dto.order;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class OrderItemRequest {

    @NotNull(message = "ID produk wajib diisi")
    private Integer productId;

    @NotNull(message = "Jumlah (qty) wajib diisi")
    @Min(value = 1, message = "Jumlah minimal 1")
    private Integer qty;
}
