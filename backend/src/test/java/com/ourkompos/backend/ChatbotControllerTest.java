package com.ourkompos.backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ourkompos.backend.dto.chatbot.AskChatbotRequest;
import com.ourkompos.backend.dto.chatbot.KnowledgeBaseRequest;
import com.ourkompos.backend.entity.Role;
import com.ourkompos.backend.entity.User;
import com.ourkompos.backend.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@TestPropertySource(properties = "app.gemini.api-key=")
class ChatbotControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void knowledgeBaseAndHistoryEndpointsWork() throws Exception {
        User warga = userRepository.save(User.builder()
                .noRumah("C-88")
                .namaLengkap("Warga Chat")
                .noHp("081555666777")
                .passwordHash(passwordEncoder.encode("pass123"))
                .role(Role.WARGA)
                .qrToken("QR-CHAT-UJI-1")
                .saldoDiskon(new BigDecimal("2000.00"))
                .build());

        KnowledgeBaseRequest kbReq = new KnowledgeBaseRequest();
        kbReq.setKategoriTopik("PILAH_SAMPAH");
        kbReq.setPertanyaanReferensi("Apakah kulit durian boleh masuk kompos?");
        kbReq.setKontenSop("Kulit durian dan tulang keras sebaiknya tidak dimasukkan karena lama terurai.");

        mockMvc.perform(post("/api/chatbot/knowledge-base")
                        .with(user("081000000000").roles("PENGURUS_RW"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(kbReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.kategoriTopik").value("PILAH_SAMPAH"));

        mockMvc.perform(get("/api/chatbot/history")
                        .with(user(warga.getNoHp()).roles("WARGA")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").isArray());

        AskChatbotRequest askReq = new AskChatbotRequest();
        askReq.setPrompt("Cek saldo saya");
        // Without GEMINI_API_KEY configured in test env, returns clean 400 BusinessRuleException
        mockMvc.perform(post("/api/chatbot/ask")
                        .with(user(warga.getNoHp()).roles("WARGA"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(askReq)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }
}
