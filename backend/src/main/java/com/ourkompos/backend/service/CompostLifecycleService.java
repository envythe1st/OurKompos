package com.ourkompos.backend.service;

import com.ourkompos.backend.dto.batch.*;
import com.ourkompos.backend.dto.product.CreateProductRequest;
import com.ourkompos.backend.dto.product.ProductResponse;
import com.ourkompos.backend.dto.product.UpdateProductRequest;
import com.ourkompos.backend.entity.*;
import com.ourkompos.backend.exception.BusinessRuleException;
import com.ourkompos.backend.exception.ResourceNotFoundException;
import com.ourkompos.backend.repository.CompostBatchRepository;
import com.ourkompos.backend.repository.CompostProductRepository;
import com.ourkompos.backend.repository.PackagingLogRepository;
import com.ourkompos.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CompostLifecycleService {

    private final CompostBatchRepository compostBatchRepository;
    private final CompostProductRepository compostProductRepository;
    private final PackagingLogRepository packagingLogRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public BatchSummaryResponse getSummary() {
        List<CompostBatch> batches = compostBatchRepository.findAll();
        BigDecimal terkumpulKg = BigDecimal.ZERO;
        BigDecimal sedangDiprosesKg = BigDecimal.ZERO;
        BigDecimal siapJualCurahKg = BigDecimal.ZERO;
        BigDecimal totalHasilPanenKg = BigDecimal.ZERO;

        for (CompostBatch b : batches) {
            switch (b.getStatusProses()) {
                case TERKUMPUL -> terkumpulKg = terkumpulKg.add(b.getTotalOrganikKg());
                case SEDANG_DIPROSES -> sedangDiprosesKg = sedangDiprosesKg.add(b.getTotalOrganikKg());
                case SIAP_JUAL -> {
                    siapJualCurahKg = siapJualCurahKg.add(b.getSisaCurahKg());
                    totalHasilPanenKg = totalHasilPanenKg.add(b.getHasilPanenKg());
                }
            }
        }

        int stokKemasanTotal = compostProductRepository.findAllByIsActiveTrueOrderByIdAsc()
                .stream()
                .mapToInt(CompostProduct::getStokKemasan)
                .sum();

        return BatchSummaryResponse.builder()
                .terkumpulKg(terkumpulKg)
                .sedangDiprosesKg(sedangDiprosesKg)
                .siapJualCurahKg(siapJualCurahKg)
                .totalHasilPanenKg(totalHasilPanenKg)
                .stokKemasanTotal(stokKemasanTotal)
                .build();
    }

    @Transactional(readOnly = true)
    public List<BatchResponse> getBatches(BatchStatus status) {
        List<CompostBatch> list = (status != null)
                ? compostBatchRepository.findAllByStatusProsesOrderByIdDesc(status)
                : compostBatchRepository.findAll(Sort.by(Sort.Direction.DESC, "id"));
        return list.stream().map(this::toBatchResponse).toList();
    }

    @Transactional
    public BatchResponse startFermentation(Integer batchId, StartFermentationRequest request) {
        CompostBatch batch = compostBatchRepository.findById(batchId)
                .orElseThrow(() -> new ResourceNotFoundException("Batch kompos tidak ditemukan"));

        if (batch.getStatusProses() != BatchStatus.TERKUMPUL) {
            throw new BusinessRuleException("Hanya batch berstatus TERKUMPUL yang dapat memulai fermentasi");
        }

        LocalDate mulai = (request != null && request.getTglMulaiFermentasi() != null)
                ? request.getTglMulaiFermentasi()
                : LocalDate.now();
        LocalDate estimasi = (request != null && request.getEstimasiPanen() != null)
                ? request.getEstimasiPanen()
                : mulai.plusDays(21);

        if (estimasi.isBefore(mulai)) {
            throw new BusinessRuleException("Estimasi panen tidak boleh lebih awal dari tanggal mulai fermentasi");
        }

        batch.setStatusProses(BatchStatus.SEDANG_DIPROSES);
        batch.setTglMulaiFermentasi(mulai);
        batch.setEstimasiPanen(estimasi);

        return toBatchResponse(compostBatchRepository.save(batch));
    }

    @Transactional
    public BatchResponse recordHarvest(Integer batchId, RecordHarvestRequest request) {
        CompostBatch batch = compostBatchRepository.findById(batchId)
                .orElseThrow(() -> new ResourceNotFoundException("Batch kompos tidak ditemukan"));

        if (batch.getStatusProses() != BatchStatus.SEDANG_DIPROSES) {
            throw new BusinessRuleException("Hanya batch berstatus SEDANG_DIPROSES yang dapat dicatat panennya");
        }

        LocalDate tglPanen = (request.getTglPanenAktual() != null)
                ? request.getTglPanenAktual()
                : LocalDate.now();

        if (batch.getTglMulaiFermentasi() != null && tglPanen.isBefore(batch.getTglMulaiFermentasi())) {
            throw new BusinessRuleException("Tanggal panen aktual tidak boleh sebelum tanggal mulai fermentasi");
        }

        BigDecimal hasilPanen = request.getHasilPanenKg().setScale(2, RoundingMode.HALF_UP);
        batch.setStatusProses(BatchStatus.SIAP_JUAL);
        batch.setHasilPanenKg(hasilPanen);
        batch.setSisaCurahKg(hasilPanen);
        batch.setTglPanenAktual(tglPanen);

        return toBatchResponse(compostBatchRepository.save(batch));
    }

    @Transactional
    public BatchResponse packCompost(Integer batchId, PackCompostRequest request) {
        CompostBatch batch = compostBatchRepository.findById(batchId)
                .orElseThrow(() -> new ResourceNotFoundException("Batch kompos tidak ditemukan"));

        if (batch.getStatusProses() != BatchStatus.SIAP_JUAL) {
            throw new BusinessRuleException("Pengemasan hanya dapat dilakukan pada batch berstatus SIAP_JUAL");
        }

        CompostProduct product = compostProductRepository.findById(request.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Produk kompos tidak ditemukan"));

        BigDecimal curahTerpakai = product.getBeratKemasanKg()
                .multiply(BigDecimal.valueOf(request.getJumlahKemasanJadi()))
                .setScale(2, RoundingMode.HALF_UP);

        if (batch.getSisaCurahKg().compareTo(curahTerpakai) < 0) {
            throw new BusinessRuleException("Stok curah kompos tidak mencukupi (tersisa: " + batch.getSisaCurahKg() + " kg)");
        }

        batch.setSisaCurahKg(batch.getSisaCurahKg().subtract(curahTerpakai));
        compostBatchRepository.save(batch);

        product.setStokKemasan(product.getStokKemasan() + request.getJumlahKemasanJadi());
        compostProductRepository.save(product);

        PackagingLog log = PackagingLog.builder()
                .batch(batch)
                .product(product)
                .curahTerpakaiKg(curahTerpakai)
                .jumlahKemasanJadi(request.getJumlahKemasanJadi())
                .build();
        packagingLogRepository.save(log);

        return toBatchResponse(batch);
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> getProductsForUser(String noHp) {
        User user = userRepository.findByNoHp(noHp)
                .orElseThrow(() -> new ResourceNotFoundException("Pengguna tidak ditemukan"));
        BigDecimal saldoDiskon = user.getSaldoDiskon() != null ? user.getSaldoDiskon() : BigDecimal.ZERO;

        return compostProductRepository.findAllByIsActiveTrueOrderByIdAsc()
                .stream()
                .map(p -> toProductResponse(p, saldoDiskon))
                .toList();
    }

    @Transactional
    public ProductResponse createProduct(CreateProductRequest request) {
        if (request.getHargaNormal().compareTo(request.getHargaDasarPenyetor()) <= 0) {
            throw new BusinessRuleException("Harga normal harus lebih besar dari harga dasar penyetor");
        }

        CompostProduct product = CompostProduct.builder()
                .namaProduk(request.getNamaProduk().trim())
                .beratKemasanKg(request.getBeratKemasanKg().setScale(2, RoundingMode.HALF_UP))
                .hargaNormal(request.getHargaNormal().setScale(2, RoundingMode.HALF_UP))
                .hargaDasarPenyetor(request.getHargaDasarPenyetor().setScale(2, RoundingMode.HALF_UP))
                .stokKemasan(request.getStokKemasan() != null ? request.getStokKemasan() : 0)
                .isActive(Boolean.TRUE)
                .build();

        return toProductResponse(compostProductRepository.save(product), BigDecimal.ZERO);
    }

    @Transactional
    public ProductResponse updateProduct(Integer productId, UpdateProductRequest request) {
        CompostProduct product = compostProductRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Produk kompos tidak ditemukan"));

        if (request.getHargaNormal().compareTo(request.getHargaDasarPenyetor()) <= 0) {
            throw new BusinessRuleException("Harga normal harus lebih besar dari harga dasar penyetor");
        }

        product.setNamaProduk(request.getNamaProduk().trim());
        product.setBeratKemasanKg(request.getBeratKemasanKg().setScale(2, RoundingMode.HALF_UP));
        product.setHargaNormal(request.getHargaNormal().setScale(2, RoundingMode.HALF_UP));
        product.setHargaDasarPenyetor(request.getHargaDasarPenyetor().setScale(2, RoundingMode.HALF_UP));
        product.setStokKemasan(request.getStokKemasan());
        product.setIsActive(request.getIsActive());

        return toProductResponse(compostProductRepository.save(product), BigDecimal.ZERO);
    }

    private BatchResponse toBatchResponse(CompostBatch b) {
        return BatchResponse.builder()
                .id(b.getId())
                .kodeBatch(b.getKodeBatch())
                .statusProses(b.getStatusProses())
                .totalOrganikKg(b.getTotalOrganikKg())
                .hasilPanenKg(b.getHasilPanenKg())
                .sisaCurahKg(b.getSisaCurahKg())
                .tglMulaiFermentasi(b.getTglMulaiFermentasi())
                .estimasiPanen(b.getEstimasiPanen())
                .tglPanenAktual(b.getTglPanenAktual())
                .build();
    }

    private ProductResponse toProductResponse(CompostProduct p, BigDecimal saldoDiskon) {
        BigDecimal maxDiscount = p.getHargaNormal().subtract(p.getHargaDasarPenyetor());
        BigDecimal appliedDiscount = maxDiscount.min(saldoDiskon).max(BigDecimal.ZERO);
        BigDecimal estimasiHargaWarga = p.getHargaNormal().subtract(appliedDiscount);

        return ProductResponse.builder()
                .id(p.getId())
                .namaProduk(p.getNamaProduk())
                .beratKemasanKg(p.getBeratKemasanKg())
                .hargaNormal(p.getHargaNormal())
                .hargaDasarPenyetor(p.getHargaDasarPenyetor())
                .estimasiHargaWarga(estimasiHargaWarga)
                .stokKemasan(p.getStokKemasan())
                .isActive(p.getIsActive())
                .build();
    }
}
