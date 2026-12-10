package com.ourkompos.backend.repository;

import com.ourkompos.backend.entity.Order;
import com.ourkompos.backend.entity.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderRepository extends JpaRepository<Order, Integer> {
    List<Order> findByWargaIdOrderByCreatedAtDesc(Integer wargaId);
    List<Order> findByStatusPesananOrderByCreatedAtDesc(OrderStatus statusPesanan);
}
