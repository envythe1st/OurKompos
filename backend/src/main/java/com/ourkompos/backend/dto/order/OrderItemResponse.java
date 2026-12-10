package com.ourkompos.backend.dto.order;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderItemResponse {
    private Integer productId;
    private String namaProduk;
    private Integer qty;
    private BigDecimal snapshotHargaNormal;
    private BigDecimal snapshotHargaDeal;
}
