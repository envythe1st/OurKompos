package com.ourkompos.backend.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "no_rumah", length = 20, unique = true)
    private String noRumah;

    @Column(name = "nama_lengkap", length = 100, nullable = false)
    private String namaLengkap;

    @Column(name = "no_hp", length = 20, nullable = false, unique = true)
    private String noHp;

    @Column(name = "password_hash", columnDefinition = "TEXT", nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", length = 20, nullable = false)
    @Builder.Default
    private Role role = Role.WARGA;

    @Column(name = "qr_token", length = 64, nullable = false, unique = true)
    private String qrToken;

    @Column(name = "saldo_diskon", precision = 10, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal saldoDiskon = BigDecimal.ZERO;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void prePersist() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (saldoDiskon == null) {
            saldoDiskon = BigDecimal.ZERO;
        }
        if (role == null) {
            role = Role.WARGA;
        }
    }
}
