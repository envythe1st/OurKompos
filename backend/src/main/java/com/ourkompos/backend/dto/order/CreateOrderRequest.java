package com.ourkompos.backend.dto.order;

import com.ourkompos.backend.entity.PaymentMethod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class CreateOrderRequest {

    @NotNull(message = "Metode pembayaran wajib dipilih (TUNAI atau QRIS)")
    private PaymentMethod metodeBayar;

    @NotEmpty(message = "Daftar item pesanan tidak boleh kosong")
    @Valid
    private List<OrderItemRequest> items;
}
