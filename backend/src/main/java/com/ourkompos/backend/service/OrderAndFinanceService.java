package com.ourkompos.backend.service;

import com.ourkompos.backend.dto.finance.CashSummaryResponse;
import com.ourkompos.backend.dto.finance.CreateExpenseRequest;
import com.ourkompos.backend.dto.finance.LedgerEntryResponse;
import com.ourkompos.backend.dto.order.CreateOrderRequest;
import com.ourkompos.backend.dto.order.OrderItemRequest;
import com.ourkompos.backend.dto.order.OrderItemResponse;
import com.ourkompos.backend.dto.order.OrderResponse;
import com.ourkompos.backend.entity.*;
import com.ourkompos.backend.exception.BusinessRuleException;
import com.ourkompos.backend.exception.ResourceNotFoundException;
import com.ourkompos.backend.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@RequiredArgsConstructor
public class OrderAndFinanceService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final CompostProductRepository compostProductRepository;
    private final UserRepository userRepository;
    private final RwCashLedgerRepository rwCashLedgerRepository;

    @Transactional
    public OrderResponse createOrder(CreateOrderRequest request, String wargaNoHp) {
        User warga = userRepository.findByNoHp(wargaNoHp)
                .orElseThrow(() -> new ResourceNotFoundException("Warga tidak ditemukan"));

        Map<Integer, Integer> mergedQtyByProduct = new LinkedHashMap<>();
        for (OrderItemRequest itemReq : request.getItems()) {
            mergedQtyByProduct.merge(itemReq.getProductId(), itemReq.getQty(), Integer::sum);
        }

        BigDecimal remainingSaldo = warga.getSaldoDiskon() != null ? warga.getSaldoDiskon() : BigDecimal.ZERO;
        BigDecimal subtotalNormal = BigDecimal.ZERO;
        BigDecimal totalDiskon = BigDecimal.ZERO;

        List<PreparedItem> preparedItems = new ArrayList<>();

        for (Map.Entry<Integer, Integer> entry : mergedQtyByProduct.entrySet()) {
            CompostProduct product = compostProductRepository.findById(entry.getKey())
                    .orElseThrow(() -> new ResourceNotFoundException("Produk dengan ID " + entry.getKey() + " tidak ditemukan"));

            if (!Boolean.TRUE.equals(product.getIsActive())) {
                throw new BusinessRuleException("Produk '" + product.getNamaProduk() + "' sedang tidak aktif");
            }
            int qty = entry.getValue();
            if (product.getStokKemasan() < qty) {
                throw new BusinessRuleException("Stok kemasan '" + product.getNamaProduk() + "' tidak mencukupi (tersedia: " + product.getStokKemasan() + ")");
            }

            BigDecimal itemNormalTotal = product.getHargaNormal()
                    .multiply(BigDecimal.valueOf(qty))
                    .setScale(2, RoundingMode.HALF_UP);
            BigDecimal maxItemDiscount = product.getHargaNormal()
                    .subtract(product.getHargaDasarPenyetor())
                    .multiply(BigDecimal.valueOf(qty))
                    .setScale(2, RoundingMode.HALF_UP);

            BigDecimal itemDiscount = maxItemDiscount.min(remainingSaldo).max(BigDecimal.ZERO);
            remainingSaldo = remainingSaldo.subtract(itemDiscount);

            BigDecimal dealUnitPrice = itemNormalTotal.subtract(itemDiscount)
                    .divide(BigDecimal.valueOf(qty), 2, RoundingMode.HALF_UP);

            subtotalNormal = subtotalNormal.add(itemNormalTotal);
            totalDiskon = totalDiskon.add(itemDiscount);

            preparedItems.add(new PreparedItem(product, qty, product.getHargaNormal(), dealUnitPrice));
        }

        BigDecimal totalBayar = subtotalNormal.subtract(totalDiskon).setScale(2, RoundingMode.HALF_UP);

        warga.setSaldoDiskon(remainingSaldo.setScale(2, RoundingMode.HALF_UP));
        userRepository.save(warga);

        Order order = Order.builder()
                .nomorInvoice(generateInvoiceNumber())
                .warga(warga)
                .subtotalNormal(subtotalNormal)
                .diskonTerpakai(totalDiskon)
                .totalBayar(totalBayar)
                .metodeBayar(request.getMetodeBayar())
                .statusPesanan(OrderStatus.MENUNGGU_BAYAR)
                .build();

        Order savedOrder = orderRepository.save(order);

        List<OrderItem> savedItems = new ArrayList<>();
        for (PreparedItem pi : preparedItems) {
            OrderItem item = OrderItem.builder()
                    .id(new OrderItemId(savedOrder.getId(), pi.product().getId()))
                    .order(savedOrder)
                    .product(pi.product())
                    .qty(pi.qty())
                    .snapshotHargaNormal(pi.hargaNormal())
                    .snapshotHargaDeal(pi.hargaDeal())
                    .build();
            savedItems.add(orderItemRepository.save(item));
        }

        return toOrderResponse(savedOrder, savedItems);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getOrders(String noHp, OrderStatus status) {
        User currentUser = userRepository.findByNoHp(noHp)
                .orElseThrow(() -> new ResourceNotFoundException("Pengguna tidak ditemukan"));

        List<Order> orders;
        if (currentUser.getRole() == Role.PENGURUS_RW) {
            orders = (status != null)
                    ? orderRepository.findByStatusPesananOrderByCreatedAtDesc(status)
                    : orderRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt"));
        } else {
            orders = orderRepository.findByWargaIdOrderByCreatedAtDesc(currentUser.getId());
            if (status != null) {
                orders = orders.stream().filter(o -> o.getStatusPesanan() == status).toList();
            }
        }

        return orders.stream()
                .map(o -> toOrderResponse(o, orderItemRepository.findByOrderId(o.getId())))
                .toList();
    }

    @Transactional
    public OrderResponse confirmPaid(Integer orderId, String petugasNoHp) {
        User petugas = userRepository.findByNoHp(petugasNoHp)
                .orElseThrow(() -> new ResourceNotFoundException("Petugas RW tidak ditemukan"));

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Pesanan tidak ditemukan"));

        if (order.getStatusPesanan() != OrderStatus.MENUNGGU_BAYAR) {
            throw new BusinessRuleException("Hanya pesanan berstatus MENUNGGU_BAYAR yang dapat dikonfirmasi lunas");
        }

        List<OrderItem> items = orderItemRepository.findByOrderId(order.getId());
        for (OrderItem item : items) {
            CompostProduct product = item.getProduct();
            if (product.getStokKemasan() < item.getQty()) {
                throw new BusinessRuleException("Stok kemasan '" + product.getNamaProduk() + "' tidak mencukupi saat konfirmasi");
            }
            product.setStokKemasan(product.getStokKemasan() - item.getQty());
            compostProductRepository.save(product);
        }

        order.setStatusPesanan(OrderStatus.LUNAS);
        order.setPaidAt(LocalDateTime.now());
        Order savedOrder = orderRepository.save(order);

        if (savedOrder.getTotalBayar().compareTo(BigDecimal.ZERO) > 0) {
            RwCashLedger ledger = RwCashLedger.builder()
                    .order(savedOrder)
                    .tipeMutasi(LedgerMutationType.MASUK)
                    .kategori(LedgerCategory.PENJUALAN_KOMPOS)
                    .nominal(savedOrder.getTotalBayar())
                    .keterangan("Pembayaran " + savedOrder.getMetodeBayar() + " pesanan " + savedOrder.getNomorInvoice())
                    .createdBy(petugas)
                    .build();
            rwCashLedgerRepository.save(ledger);
        }

        return toOrderResponse(savedOrder, items);
    }

    @Transactional
    public OrderResponse completeOrder(Integer orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Pesanan tidak ditemukan"));

        if (order.getStatusPesanan() != OrderStatus.LUNAS) {
            throw new BusinessRuleException("Hanya pesanan berstatus LUNAS yang dapat diselesaikan (DIAMBIL)");
        }

        order.setStatusPesanan(OrderStatus.DIAMBIL);
        Order saved = orderRepository.save(order);
        return toOrderResponse(saved, orderItemRepository.findByOrderId(saved.getId()));
    }

    @Transactional
    public OrderResponse cancelOrder(Integer orderId, String currentNoHp) {
        User currentUser = userRepository.findByNoHp(currentNoHp)
                .orElseThrow(() -> new ResourceNotFoundException("Pengguna tidak ditemukan"));

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Pesanan tidak ditemukan"));

        if (currentUser.getRole() == Role.WARGA && !order.getWarga().getId().equals(currentUser.getId())) {
            throw new AccessDeniedException("Anda tidak berhak membatalkan pesanan warga lain");
        }

        if (order.getStatusPesanan() != OrderStatus.MENUNGGU_BAYAR) {
            throw new BusinessRuleException("Pesanan yang sudah LUNAS/DIAMBIL/DIBATALKAN tidak dapat dibatalkan");
        }

        if (order.getDiskonTerpakai() != null && order.getDiskonTerpakai().compareTo(BigDecimal.ZERO) > 0) {
            User warga = order.getWarga();
            warga.setSaldoDiskon(warga.getSaldoDiskon().add(order.getDiskonTerpakai()));
            userRepository.save(warga);
        }

        order.setStatusPesanan(OrderStatus.DIBATALKAN);
        Order saved = orderRepository.save(order);
        return toOrderResponse(saved, orderItemRepository.findByOrderId(saved.getId()));
    }

    @Transactional(readOnly = true)
    public CashSummaryResponse getCashLedger() {
        List<RwCashLedger> entries = rwCashLedgerRepository.findAllByOrderByCreatedAtDesc();

        BigDecimal totalMasuk = BigDecimal.ZERO;
        BigDecimal totalKeluar = BigDecimal.ZERO;

        List<LedgerEntryResponse> mutasi = new ArrayList<>();
        for (RwCashLedger entry : entries) {
            if (entry.getTipeMutasi() == LedgerMutationType.MASUK) {
                totalMasuk = totalMasuk.add(entry.getNominal());
            } else {
                totalKeluar = totalKeluar.add(entry.getNominal());
            }
            mutasi.add(toLedgerResponse(entry));
        }

        return CashSummaryResponse.builder()
                .totalMasuk(totalMasuk)
                .totalKeluar(totalKeluar)
                .saldoKas(totalMasuk.subtract(totalKeluar))
                .mutasi(mutasi)
                .build();
    }

    @Transactional
    public LedgerEntryResponse recordExpense(CreateExpenseRequest request, String petugasNoHp) {
        if (request.getKategori() == LedgerCategory.PENJUALAN_KOMPOS) {
            throw new BusinessRuleException("Kategori PENJUALAN_KOMPOS hanya untuk pemasukan otomatis penjualan");
        }

        User petugas = userRepository.findByNoHp(petugasNoHp)
                .orElseThrow(() -> new ResourceNotFoundException("Petugas RW tidak ditemukan"));

        RwCashLedger entry = RwCashLedger.builder()
                .tipeMutasi(LedgerMutationType.KELUAR)
                .kategori(request.getKategori())
                .nominal(request.getNominal().setScale(2, RoundingMode.HALF_UP))
                .keterangan(request.getKeterangan().trim())
                .createdBy(petugas)
                .build();

        return toLedgerResponse(rwCashLedgerRepository.save(entry));
    }

    private String generateInvoiceNumber() {
        String datePart = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
        return "INV-" + datePart + "-" + suffix;
    }

    private OrderResponse toOrderResponse(Order o, List<OrderItem> items) {
        List<OrderItemResponse> itemResponses = items.stream()
                .map(i -> OrderItemResponse.builder()
                        .productId(i.getProduct().getId())
                        .namaProduk(i.getProduct().getNamaProduk())
                        .qty(i.getQty())
                        .snapshotHargaNormal(i.getSnapshotHargaNormal())
                        .snapshotHargaDeal(i.getSnapshotHargaDeal())
                        .build())
                .toList();

        return OrderResponse.builder()
                .id(o.getId())
                .nomorInvoice(o.getNomorInvoice())
                .wargaId(o.getWarga().getId())
                .namaWarga(o.getWarga().getNamaLengkap())
                .noRumah(o.getWarga().getNoRumah())
                .subtotalNormal(o.getSubtotalNormal())
                .diskonTerpakai(o.getDiskonTerpakai())
                .totalBayar(o.getTotalBayar())
                .metodeBayar(o.getMetodeBayar())
                .statusPesanan(o.getStatusPesanan())
                .createdAt(o.getCreatedAt())
                .paidAt(o.getPaidAt())
                .items(itemResponses)
                .build();
    }

    private LedgerEntryResponse toLedgerResponse(RwCashLedger entry) {
        return LedgerEntryResponse.builder()
                .id(entry.getId())
                .orderId(entry.getOrder() != null ? entry.getOrder().getId() : null)
                .nomorInvoice(entry.getOrder() != null ? entry.getOrder().getNomorInvoice() : null)
                .tipeMutasi(entry.getTipeMutasi())
                .kategori(entry.getKategori())
                .nominal(entry.getNominal())
                .keterangan(entry.getKeterangan())
                .createdById(entry.getCreatedBy().getId())
                .createdByNama(entry.getCreatedBy().getNamaLengkap())
                .createdAt(entry.getCreatedAt())
                .build();
    }

    private record PreparedItem(CompostProduct product, int qty, BigDecimal hargaNormal, BigDecimal hargaDeal) {
    }
}
