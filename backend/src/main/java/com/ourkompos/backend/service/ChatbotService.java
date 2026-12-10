package com.ourkompos.backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.ourkompos.backend.dto.chatbot.*;
import com.ourkompos.backend.entity.AiChatLog;
import com.ourkompos.backend.entity.AiKnowledgeBase;
import com.ourkompos.backend.entity.CompostProduct;
import com.ourkompos.backend.entity.User;
import com.ourkompos.backend.exception.BusinessRuleException;
import com.ourkompos.backend.exception.ResourceNotFoundException;
import com.ourkompos.backend.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ChatbotService {

    private final AiKnowledgeBaseRepository aiKnowledgeBaseRepository;
    private final AiChatLogRepository aiChatLogRepository;
    private final CompostProductRepository compostProductRepository;
    private final WasteDepositRepository wasteDepositRepository;
    private final UserRepository userRepository;
    private final RestClient geminiRestClient;

    @Value("${app.gemini.api-key:}")
    private String geminiApiKey;

    @Value("${app.gemini.model:gemini-2.5-flash}")
    private String geminiModel;

    @Transactional
    public ChatbotAnswerResponse ask(AskChatbotRequest request, String wargaNoHp) {
        User warga = userRepository.findByNoHp(wargaNoHp)
                .orElseThrow(() -> new ResourceNotFoundException("Warga tidak ditemukan"));

        List<AiKnowledgeBase> knowledgeList = aiKnowledgeBaseRepository.findAllByIsActiveTrueOrderByIdAsc();
        List<CompostProduct> activeProducts = compostProductRepository.findAllByIsActiveTrueOrderByIdAsc();
        BigDecimal totalSetorKg = wasteDepositRepository.sumBeratKgByWargaId(warga.getId());

        String systemPrompt = buildDynamicSystemPrompt(warga, totalSetorKg, knowledgeList, activeProducts);
        String aiReply = callGeminiApi(systemPrompt, request.getPrompt().trim());

        AiChatLog savedLog = aiChatLogRepository.save(AiChatLog.builder()
                .warga(warga)
                .promptWarga(request.getPrompt().trim())
                .responsAi(aiReply)
                .build());

        return ChatbotAnswerResponse.builder()
                .logId(savedLog.getId())
                .promptWarga(savedLog.getPromptWarga())
                .responsAi(savedLog.getResponsAi())
                .createdAt(savedLog.getCreatedAt())
                .build();
    }

    @Transactional(readOnly = true)
    public List<ChatLogResponse> getHistory(String wargaNoHp) {
        User warga = userRepository.findByNoHp(wargaNoHp)
                .orElseThrow(() -> new ResourceNotFoundException("Warga tidak ditemukan"));

        return aiChatLogRepository.findByWargaIdOrderByCreatedAtDesc(warga.getId())
                .stream()
                .map(log -> ChatLogResponse.builder()
                        .id(log.getId())
                        .promptWarga(log.getPromptWarga())
                        .responsAi(log.getResponsAi())
                        .createdAt(log.getCreatedAt())
                        .build())
                .toList();
    }

    @Transactional
    public KnowledgeBaseResponse saveOrUpdateKnowledgeBase(KnowledgeBaseRequest request) {
        AiKnowledgeBase kb;
        if (request.getId() != null) {
            kb = aiKnowledgeBaseRepository.findById(request.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Knowledge base dengan ID " + request.getId() + " tidak ditemukan"));
        } else {
            kb = new AiKnowledgeBase();
        }

        kb.setKategoriTopik(request.getKategoriTopik().trim());
        kb.setPertanyaanReferensi(request.getPertanyaanReferensi().trim());
        kb.setKontenSop(request.getKontenSop().trim());
        kb.setIsActive(request.getIsActive() != null ? request.getIsActive() : Boolean.TRUE);

        AiKnowledgeBase saved = aiKnowledgeBaseRepository.save(kb);
        return KnowledgeBaseResponse.builder()
                .id(saved.getId())
                .kategoriTopik(saved.getKategoriTopik())
                .pertanyaanReferensi(saved.getPertanyaanReferensi())
                .kontenSop(saved.getKontenSop())
                .isActive(saved.getIsActive())
                .updatedAt(saved.getUpdatedAt())
                .build();
    }

    String buildDynamicSystemPrompt(
            User warga,
            BigDecimal totalSetorKg,
            List<AiKnowledgeBase> knowledgeList,
            List<CompostProduct> activeProducts
    ) {
        StringBuilder sb = new StringBuilder();
        sb.append("Anda adalah Asisten Virtual Edukasi Bank Kompos & Kas Digital RW (ourKompos). ")
          .append("Jawab pertanyaan warga dengan ramah, ringkas, akurat dalam Bahasa Indonesia berdasarkan konteks berikut.\n\n");

        sb.append("=== PROFIL WARGA PENANYA ===\n")
          .append("Nama: ").append(warga.getNamaLengkap()).append("\n")
          .append("Nomor Rumah: ").append(warga.getNoRumah() != null ? warga.getNoRumah() : "-").append("\n")
          .append("Total Sampah Organik Disetor: ").append(totalSetorKg).append(" kg\n")
          .append("Saldo Green Credit (Diskon Kompos): Rp").append(warga.getSaldoDiskon()).append("\n\n");

        sb.append("=== STOK & HARGA PRODUK KOMPOS TERKINI ===\n");
        if (activeProducts.isEmpty()) {
            sb.append("Belum ada produk kompos aktif.\n");
        } else {
            for (CompostProduct p : activeProducts) {
                sb.append("- ").append(p.getNamaProduk())
                  .append(" (").append(p.getBeratKemasanKg()).append(" kg)")
                  .append(" | Harga Normal: Rp").append(p.getHargaNormal())
                  .append(" | Harga Dasar Penyetor: Rp").append(p.getHargaDasarPenyetor())
                  .append(" | Stok: ").append(p.getStokKemasan()).append(" kemasan\n");
            }
        }
        sb.append("\n");

        sb.append("=== KNOWLEDGE BASE & SOP BANK KOMPOS RW ===\n");
        if (knowledgeList.isEmpty()) {
            sb.append("Belum ada SOP terdaftar.\n");
        } else {
            for (AiKnowledgeBase kb : knowledgeList) {
                sb.append("[").append(kb.getKategoriTopik()).append("] ")
                  .append(kb.getPertanyaanReferensi()).append("\n")
                  .append("SOP: ").append(kb.getKontenSop()).append("\n\n");
            }
        }

        return sb.toString();
    }

    private String callGeminiApi(String systemPrompt, String userPrompt) {
        if (geminiApiKey == null || geminiApiKey.isBlank()) {
            throw new BusinessRuleException("GEMINI_API_KEY belum dikonfigurasi pada environment server");
        }

        Map<String, Object> payload = Map.of(
                "systemInstruction", Map.of(
                        "parts", List.of(Map.of("text", systemPrompt))
                ),
                "contents", List.of(
                        Map.of(
                                "role", "user",
                                "parts", List.of(Map.of("text", userPrompt))
                        )
                )
        );

        try {
            JsonNode response = geminiRestClient.post()
                    .uri("/models/{model}:generateContent?key={key}", geminiModel, geminiApiKey)
                    .body(payload)
                    .retrieve()
                    .body(JsonNode.class);

            if (response == null) {
                throw new BusinessRuleException("Respons kosong dari Gemini API");
            }

            JsonNode textNode = response.path("candidates").path(0)
                    .path("content").path("parts").path(0).path("text");

            if (textNode.isMissingNode() || textNode.asText().isBlank()) {
                throw new BusinessRuleException("Gemini API tidak mengembalikan teks jawaban");
            }

            return textNode.asText().trim();
        } catch (RestClientException ex) {
            throw new BusinessRuleException("Gagal menghubungi Gemini API: " + ex.getMessage());
        }
    }
}
