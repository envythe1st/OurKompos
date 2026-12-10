package com.ourkompos.backend.controller;

import com.ourkompos.backend.dto.ApiResponse;
import com.ourkompos.backend.dto.auth.UserProfileResponse;
import com.ourkompos.backend.dto.deposit.CreateDepositRequest;
import com.ourkompos.backend.dto.deposit.DepositResponse;
import com.ourkompos.backend.service.DepositService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/deposits")
@RequiredArgsConstructor
public class DepositController {

    private final DepositService depositService;

    @PostMapping
    @PreAuthorize("hasRole('PENGURUS_RW')")
    public ResponseEntity<ApiResponse<DepositResponse>> createDeposit(
            @Valid @RequestBody CreateDepositRequest request,
            Authentication authentication
    ) {
        DepositResponse response = depositService.recordDeposit(request, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Setoran sampah organik berhasil dicatat", response));
    }

    @GetMapping("/my-history")
    @PreAuthorize("hasRole('WARGA')")
    public ResponseEntity<ApiResponse<List<DepositResponse>>> getMyHistory(Authentication authentication) {
        List<DepositResponse> history = depositService.getMyHistory(authentication.getName());
        return ResponseEntity.ok(ApiResponse.ok("Riwayat setoran berhasil diambil", history));
    }

    @GetMapping("/unreached-citizens")
    @PreAuthorize("hasRole('PENGURUS_RW')")
    public ResponseEntity<ApiResponse<List<UserProfileResponse>>> getUnreachedCitizens() {
        List<UserProfileResponse> citizens = depositService.getUnreachedCitizens();
        return ResponseEntity.ok(ApiResponse.ok("Daftar warga target edukasi KKN berhasil diambil", citizens));
    }
}
