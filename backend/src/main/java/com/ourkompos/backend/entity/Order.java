package com.ourkompos.backend.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "nomor_invoice", length = 30, nullable = false, unique = true)
    private String nomorInvoice;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "warga_id", nullable = false)
    private User warga;

    @Column(name = "subtotal_normal", precision = 10, scale = 2, nullable = false)
    private BigDecimal subtotalNormal;

    @Column(name = "diskon_terpakai", precision = 10, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal diskonTerpakai = BigDecimal.ZERO;

    @Column(name = "total_bayar", precision = 10, scale = 2, nullable = false)
    private BigDecimal totalBayar;

    @Enumerated(EnumType.STRING)
    @Column(name = "metode_bayar", length = 10, nullable = false)
    private PaymentMethod metodeBayar;

    @Enumerated(EnumType.STRING)
    @Column(name = "status_pesanan", length = 20, nullable = false)
    @Builder.Default
    private OrderStatus statusPesanan = OrderStatus.MENUNGGU_BAYAR;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "paid_at")
    private LocalDateTime paidAt;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<OrderItem> items = new ArrayList<>();

    @PrePersist
    void prePersist() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (diskonTerpakai == null) {
            diskonTerpakai = BigDecimal.ZERO;
        }
        if (statusPesanan == null) {
            statusPesanan = OrderStatus.MENUNGGU_BAYAR;
        }
    }
}
