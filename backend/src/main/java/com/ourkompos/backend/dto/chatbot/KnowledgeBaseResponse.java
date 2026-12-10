package com.ourkompos.backend.dto.chatbot;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class KnowledgeBaseResponse {
    private Integer id;
    private String kategoriTopik;
    private String pertanyaanReferensi;
    private String kontenSop;
    private Boolean isActive;
    private LocalDateTime updatedAt;
}
