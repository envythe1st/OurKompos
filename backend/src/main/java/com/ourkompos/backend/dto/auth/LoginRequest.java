package com.ourkompos.backend.dto.auth;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class LoginRequest {

    @NotBlank(message = "Nomor HP wajib diisi")
    private String noHp;

    @NotBlank(message = "Password wajib diisi")
    private String password;
}
