package com.ourkompos.backend.service;

import com.ourkompos.backend.dto.auth.UserProfileResponse;
import com.ourkompos.backend.dto.deposit.CreateDepositRequest;
import com.ourkompos.backend.dto.deposit.DepositResponse;
import com.ourkompos.backend.entity.*;
import com.ourkompos.backend.exception.BusinessRuleException;
import com.ourkompos.backend.exception.ResourceNotFoundException;
import com.ourkompos.backend.repository.CompostBatchRepository;
import com.ourkompos.backend.repository.UserRepository;
import com.ourkompos.backend.repository.WasteDepositRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DepositService {

    private static final BigDecimal GREEN_CREDIT_RATE_PER_KG = new BigDecimal("1000.00");

    private final WasteDepositRepository wasteDepositRepository;
    private final UserRepository userRepository;
    private final CompostBatchRepository compostBatchRepository;

    @Transactional
    public DepositResponse recordDeposit(CreateDepositRequest request, String petugasNoHp) {
        User petugas = userRepository.findByNoHp(petugasNoHp)
                .orElseThrow(() -> new ResourceNotFoundException("Petugas RW tidak ditemukan"));

        User warga = resolveWarga(request);
        if (warga.getRole() != Role.WARGA) {
            throw new BusinessRuleException("Penyetor harus pengguna dengan role WARGA");
        }

        CompostBatch activeBatch = compostBatchRepository.findFirstByStatusProses(BatchStatus.TERKUMPUL)
                .orElseGet(this::createNewTerkumpulBatch);

        BigDecimal beratKg = request.getBeratKg().setScale(2, RoundingMode.HALF_UP);
        BigDecimal kreditDiskon = beratKg.multiply(GREEN_CREDIT_RATE_PER_KG).setScale(2, RoundingMode.HALF_UP);

        activeBatch.setTotalOrganikKg(activeBatch.getTotalOrganikKg().add(beratKg));
        compostBatchRepository.save(activeBatch);

        warga.setSaldoDiskon(warga.getSaldoDiskon().add(kreditDiskon));
        userRepository.save(warga);

        WasteDeposit deposit = WasteDeposit.builder()
                .warga(warga)
                .batch(activeBatch)
                .petugas(petugas)
                .beratKg(beratKg)
                .kreditDiskonDidapat(kreditDiskon)
                .catatanPilahan(request.getCatatanPilahan())
                .build();

        WasteDeposit saved = wasteDepositRepository.save(deposit);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<DepositResponse> getMyHistory(String wargaNoHp) {
        User warga = userRepository.findByNoHp(wargaNoHp)
                .orElseThrow(() -> new ResourceNotFoundException("Warga tidak ditemukan"));
        return wasteDepositRepository.findByWargaIdOrderByCreatedAtDesc(warga.getId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<UserProfileResponse> getUnreachedCitizens() {
        return userRepository.findUnreachedWarga()
                .stream()
                .map(u -> UserProfileResponse.builder()
                        .id(u.getId())
                        .noRumah(u.getNoRumah())
                        .namaLengkap(u.getNamaLengkap())
                        .noHp(u.getNoHp())
                        .role(u.getRole())
                        .qrToken(u.getQrToken())
                        .saldoDiskon(u.getSaldoDiskon())
                        .createdAt(u.getCreatedAt())
                        .build())
                .toList();
    }

    private User resolveWarga(CreateDepositRequest request) {
        if (request.getQrToken() != null && !request.getQrToken().isBlank()) {
            return userRepository.findByQrToken(request.getQrToken().trim())
                    .orElseThrow(() -> new ResourceNotFoundException("Warga dengan QR token tersebut tidak ditemukan"));
        }
        if (request.getWargaId() != null) {
            return userRepository.findById(request.getWargaId())
                    .orElseThrow(() -> new ResourceNotFoundException("Warga dengan ID " + request.getWargaId() + " tidak ditemukan"));
        }
        throw new BusinessRuleException("qrToken atau wargaId wajib diisi");
    }

    private CompostBatch createNewTerkumpulBatch() {
        String datePart = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
        CompostBatch batch = CompostBatch.builder()
                .kodeBatch("BATCH-" + datePart + "-" + suffix)
                .statusProses(BatchStatus.TERKUMPUL)
                .totalOrganikKg(BigDecimal.ZERO)
                .hasilPanenKg(BigDecimal.ZERO)
                .sisaCurahKg(BigDecimal.ZERO)
                .build();
        return compostBatchRepository.save(batch);
    }

    private DepositResponse toResponse(WasteDeposit d) {
        return DepositResponse.builder()
                .id(d.getId())
                .wargaId(d.getWarga().getId())
                .namaWarga(d.getWarga().getNamaLengkap())
                .noRumah(d.getWarga().getNoRumah())
                .batchId(d.getBatch().getId())
                .kodeBatch(d.getBatch().getKodeBatch())
                .petugasId(d.getPetugas().getId())
                .namaPetugas(d.getPetugas().getNamaLengkap())
                .beratKg(d.getBeratKg())
                .kreditDiskonDidapat(d.getKreditDiskonDidapat())
                .catatanPilahan(d.getCatatanPilahan())
                .createdAt(d.getCreatedAt())
                .build();
    }
}
