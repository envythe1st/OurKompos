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
public class ChatLogResponse {
    private Integer id;
    private String promptWarga;
    private String responsAi;
    private LocalDateTime createdAt;
}
