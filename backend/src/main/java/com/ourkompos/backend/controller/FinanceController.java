package com.ourkompos.backend.controller;

import com.ourkompos.backend.dto.ApiResponse;
import com.ourkompos.backend.dto.finance.CashSummaryResponse;
import com.ourkompos.backend.dto.finance.CreateExpenseRequest;
import com.ourkompos.backend.dto.finance.LedgerEntryResponse;
import com.ourkompos.backend.service.OrderAndFinanceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/finance")
@RequiredArgsConstructor
public class FinanceController {

    private final OrderAndFinanceService orderAndFinanceService;

    @GetMapping("/ledger")
    public ResponseEntity<ApiResponse<CashSummaryResponse>> getLedger() {
        return ResponseEntity.ok(ApiResponse.ok("Buku Kas Digital RW berhasil diambil",
                orderAndFinanceService.getCashLedger()));
    }

    @PostMapping("/expense")
    @PreAuthorize("hasRole('PENGURUS_RW')")
    public ResponseEntity<ApiResponse<LedgerEntryResponse>> recordExpense(
            @Valid @RequestBody CreateExpenseRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Pengeluaran operasional RW berhasil dicatat",
                        orderAndFinanceService.recordExpense(request, authentication.getName())));
    }
}
