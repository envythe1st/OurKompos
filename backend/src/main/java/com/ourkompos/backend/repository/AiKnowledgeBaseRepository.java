package com.ourkompos.backend.repository;

import com.ourkompos.backend.entity.AiKnowledgeBase;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AiKnowledgeBaseRepository extends JpaRepository<AiKnowledgeBase, Integer> {
    List<AiKnowledgeBase> findAllByIsActiveTrueOrderByIdAsc();
}
