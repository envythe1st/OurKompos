package com.ourkompos.backend.repository;

import com.ourkompos.backend.entity.WasteDeposit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface WasteDepositRepository extends JpaRepository<WasteDeposit, Integer> {
    List<WasteDeposit> findByWargaIdOrderByCreatedAtDesc(Integer wargaId);

    @Query("SELECT COALESCE(SUM(w.beratKg), 0) FROM WasteDeposit w WHERE w.warga.id = :wargaId")
    BigDecimal sumBeratKgByWargaId(@Param("wargaId") Integer wargaId);
}
