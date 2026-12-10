package com.ourkompos.backend.controller;

import com.ourkompos.backend.dto.ApiResponse;
import com.ourkompos.backend.dto.order.CreateOrderRequest;
import com.ourkompos.backend.dto.order.OrderResponse;
import com.ourkompos.backend.entity.OrderStatus;
import com.ourkompos.backend.service.OrderAndFinanceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderAndFinanceService orderAndFinanceService;

    @PostMapping
    @PreAuthorize("hasRole('WARGA')")
    public ResponseEntity<ApiResponse<OrderResponse>> createOrder(
            @Valid @RequestBody CreateOrderRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Pesanan kompos berhasil dibuat",
                        orderAndFinanceService.createOrder(request, authentication.getName())));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<OrderResponse>>> getOrders(
            @RequestParam(required = false) OrderStatus status,
            Authentication authentication
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Daftar pesanan berhasil diambil",
                orderAndFinanceService.getOrders(authentication.getName(), status)));
    }

    @PatchMapping("/{id}/confirm-paid")
    @PreAuthorize("hasRole('PENGURUS_RW')")
    public ResponseEntity<ApiResponse<OrderResponse>> confirmPaid(
            @PathVariable Integer id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Pembayaran pesanan berhasil dikonfirmasi LUNAS",
                orderAndFinanceService.confirmPaid(id, authentication.getName())));
    }

    @PatchMapping("/{id}/complete")
    @PreAuthorize("hasRole('PENGURUS_RW')")
    public ResponseEntity<ApiResponse<OrderResponse>> completeOrder(@PathVariable Integer id) {
        return ResponseEntity.ok(ApiResponse.ok("Pesanan selesai diambil warga",
                orderAndFinanceService.completeOrder(id)));
    }

    @PatchMapping("/{id}/cancel")
    public ResponseEntity<ApiResponse<OrderResponse>> cancelOrder(
            @PathVariable Integer id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Pesanan berhasil dibatalkan",
                orderAndFinanceService.cancelOrder(id, authentication.getName())));
    }
}
