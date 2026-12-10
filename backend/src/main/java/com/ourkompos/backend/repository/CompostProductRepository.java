package com.ourkompos.backend.repository;

import com.ourkompos.backend.entity.CompostProduct;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CompostProductRepository extends JpaRepository<CompostProduct, Integer> {
    List<CompostProduct> findAllByIsActiveTrueOrderByIdAsc();
}
