package com.ourkompos.backend.repository;

import com.ourkompos.backend.entity.PackagingLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PackagingLogRepository extends JpaRepository<PackagingLog, Integer> {
}
