package com.ourkompos.backend.repository;

import com.ourkompos.backend.entity.RwCashLedger;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RwCashLedgerRepository extends JpaRepository<RwCashLedger, Integer> {
    List<RwCashLedger> findAllByOrderByCreatedAtDesc();
}
