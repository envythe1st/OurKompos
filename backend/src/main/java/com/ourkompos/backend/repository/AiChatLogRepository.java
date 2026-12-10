package com.ourkompos.backend.repository;

import com.ourkompos.backend.entity.AiChatLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AiChatLogRepository extends JpaRepository<AiChatLog, Integer> {
    List<AiChatLog> findByWargaIdOrderByCreatedAtDesc(Integer wargaId);
}
