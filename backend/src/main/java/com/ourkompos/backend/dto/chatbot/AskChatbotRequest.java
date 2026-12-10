package com.ourkompos.backend.dto.chatbot;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AskChatbotRequest {

    @NotBlank(message = "Pertanyaan tidak boleh kosong")
    private String prompt;
}
