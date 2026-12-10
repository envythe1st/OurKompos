package com.ourkompos.backend.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "order_items")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderItem {

    @EmbeddedId
    private OrderItemId id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("orderId")
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("productId")
    @JoinColumn(name = "product_id", nullable = false)
    private CompostProduct product;

    @Column(name = "qty", nullable = false)
    private Integer qty;

    @Column(name = "snapshot_harga_normal", precision = 10, scale = 2, nullable = false)
    private BigDecimal snapshotHargaNormal;

    @Column(name = "snapshot_harga_deal", precision = 10, scale = 2, nullable = false)
    private BigDecimal snapshotHargaDeal;
}
