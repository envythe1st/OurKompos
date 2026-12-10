package com.ourkompos.backend.repository;

import com.ourkompos.backend.entity.OrderItem;
import com.ourkompos.backend.entity.OrderItemId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderItemRepository extends JpaRepository<OrderItem, OrderItemId> {
    List<OrderItem> findByOrderId(Integer orderId);
}
