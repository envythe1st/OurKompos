package com.ourkompos.backend.dto.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RegisterRequest {

    @NotBlank(message = "Nomor rumah wajib diisi untuk warga")
    @Size(max = 20, message = "Nomor rumah maksimal 20 karakter")
    private String noRumah;

    @NotBlank(message = "Nama lengkap wajib diisi")
    @Size(max = 100, message = "Nama lengkap maksimal 100 karakter")
    private String namaLengkap;

    @NotBlank(message = "Nomor HP wajib diisi")
    @Size(max = 20, message = "Nomor HP maksimal 20 karakter")
    private String noHp;

    @NotBlank(message = "Password wajib diisi")
    @Size(min = 6, message = "Password minimal 6 karakter")
    private String password;
}
