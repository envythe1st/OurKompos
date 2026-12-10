package com.ourkompos.backend.controller;

import com.ourkompos.backend.dto.ApiResponse;
import com.ourkompos.backend.dto.product.CreateProductRequest;
import com.ourkompos.backend.dto.product.ProductResponse;
import com.ourkompos.backend.dto.product.UpdateProductRequest;
import com.ourkompos.backend.service.CompostLifecycleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final CompostLifecycleService compostLifecycleService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<ProductResponse>>> getProducts(Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.ok("Katalog produk kompos berhasil diambil",
                compostLifecycleService.getProductsForUser(authentication.getName())));
    }

    @PostMapping
    @PreAuthorize("hasRole('PENGURUS_RW')")
    public ResponseEntity<ApiResponse<ProductResponse>> createProduct(
            @Valid @RequestBody CreateProductRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Produk kompos berhasil ditambahkan",
                        compostLifecycleService.createProduct(request)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('PENGURUS_RW')")
    public ResponseEntity<ApiResponse<ProductResponse>> updateProduct(
            @PathVariable Integer id,
            @Valid @RequestBody UpdateProductRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Produk kompos berhasil diperbarui",
                compostLifecycleService.updateProduct(id, request)));
    }
}
