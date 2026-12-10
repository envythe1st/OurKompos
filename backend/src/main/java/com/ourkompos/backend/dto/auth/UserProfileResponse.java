package com.ourkompos.backend.dto.auth;

import com.ourkompos.backend.entity.Role;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserProfileResponse {
    private Integer id;
    private String noRumah;
    private String namaLengkap;
    private String noHp;
    private Role role;
    private String qrToken;
    private BigDecimal saldoDiskon;
    private LocalDateTime createdAt;
}
