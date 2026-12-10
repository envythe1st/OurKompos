package com.ourkompos.backend.controller;

import com.ourkompos.backend.dto.ApiResponse;
import com.ourkompos.backend.dto.batch.*;
import com.ourkompos.backend.entity.BatchStatus;
import com.ourkompos.backend.service.CompostLifecycleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/batches")
@RequiredArgsConstructor
public class BatchController {

    private final CompostLifecycleService compostLifecycleService;

    @GetMapping("/summary")
    public ResponseEntity<ApiResponse<BatchSummaryResponse>> getSummary() {
        return ResponseEntity.ok(ApiResponse.ok("Ringkasan siklus kompos berhasil diambil",
                compostLifecycleService.getSummary()));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<BatchResponse>>> getBatches(
            @RequestParam(required = false) BatchStatus status
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Daftar batch kompos berhasil diambil",
                compostLifecycleService.getBatches(status)));
    }

    @PatchMapping("/{id}/ferment")
    @PreAuthorize("hasRole('PENGURUS_RW')")
    public ResponseEntity<ApiResponse<BatchResponse>> startFermentation(
            @PathVariable Integer id,
            @RequestBody(required = false) StartFermentationRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Batch kompos masuk tahap fermentasi",
                compostLifecycleService.startFermentation(id, request)));
    }

    @PatchMapping("/{id}/harvest")
    @PreAuthorize("hasRole('PENGURUS_RW')")
    public ResponseEntity<ApiResponse<BatchResponse>> recordHarvest(
            @PathVariable Integer id,
            @Valid @RequestBody RecordHarvestRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Panen kompos berhasil dicatat",
                compostLifecycleService.recordHarvest(id, request)));
    }

    @PostMapping("/{id}/pack")
    @PreAuthorize("hasRole('PENGURUS_RW')")
    public ResponseEntity<ApiResponse<BatchResponse>> packCompost(
            @PathVariable Integer id,
            @Valid @RequestBody PackCompostRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Pengemasan kompos berhasil dicatat",
                compostLifecycleService.packCompost(id, request)));
    }
}
