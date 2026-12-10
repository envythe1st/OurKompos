package com.ourkompos.backend.repository;

import com.ourkompos.backend.entity.BatchStatus;
import com.ourkompos.backend.entity.CompostBatch;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CompostBatchRepository extends JpaRepository<CompostBatch, Integer> {
    Optional<CompostBatch> findFirstByStatusProses(BatchStatus statusProses);
    List<CompostBatch> findAllByStatusProsesOrderByIdDesc(BatchStatus statusProses);
}
