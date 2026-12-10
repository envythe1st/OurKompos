package com.ourkompos.backend.controller;

import com.ourkompos.backend.dto.ApiResponse;
import com.ourkompos.backend.dto.chatbot.*;
import com.ourkompos.backend.service.ChatbotService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/chatbot")
@RequiredArgsConstructor
public class ChatbotController {

    private final ChatbotService chatbotService;

    @PostMapping("/ask")
    @PreAuthorize("hasRole('WARGA')")
    public ResponseEntity<ApiResponse<ChatbotAnswerResponse>> ask(
            @Valid @RequestBody AskChatbotRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Respons asisten AI berhasil diperoleh",
                chatbotService.ask(request, authentication.getName())));
    }

    @GetMapping("/history")
    @PreAuthorize("hasRole('WARGA')")
    public ResponseEntity<ApiResponse<List<ChatLogResponse>>> getHistory(Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.ok("Riwayat percakapan berhasil diambil",
                chatbotService.getHistory(authentication.getName())));
    }

    @PostMapping("/knowledge-base")
    @PreAuthorize("hasRole('PENGURUS_RW')")
    public ResponseEntity<ApiResponse<KnowledgeBaseResponse>> saveKnowledgeBase(
            @Valid @RequestBody KnowledgeBaseRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Knowledge base AI berhasil disimpan",
                        chatbotService.saveOrUpdateKnowledgeBase(request)));
    }
}
