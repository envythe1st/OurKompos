package com.ourkompos.backend.dto.chatbot;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class KnowledgeBaseRequest {

    private Integer id;

    @NotBlank(message = "Kategori topik wajib diisi")
    @Size(max = 50, message = "Kategori topik maksimal 50 karakter")
    private String kategoriTopik;

    @NotBlank(message = "Pertanyaan referensi wajib diisi")
    private String pertanyaanReferensi;

    @NotBlank(message = "Konten SOP wajib diisi")
    private String kontenSop;

    private Boolean isActive = Boolean.TRUE;
}
