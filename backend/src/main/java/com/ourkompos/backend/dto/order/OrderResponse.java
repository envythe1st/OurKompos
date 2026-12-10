package com.ourkompos.backend.dto.order;

import com.ourkompos.backend.entity.OrderStatus;
import com.ourkompos.backend.entity.PaymentMethod;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderResponse {
    private Integer id;
    private String nomorInvoice;
    private Integer wargaId;
    private String namaWarga;
    private String noRumah;
    private BigDecimal subtotalNormal;
    private BigDecimal diskonTerpakai;
    private BigDecimal totalBayar;
    private PaymentMethod metodeBayar;
    private OrderStatus statusPesanan;
    private LocalDateTime createdAt;
    private LocalDateTime paidAt;
    private List<OrderItemResponse> items;
}
