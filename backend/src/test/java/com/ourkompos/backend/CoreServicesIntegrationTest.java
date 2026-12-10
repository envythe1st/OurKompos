package com.ourkompos.backend;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ourkompos.backend.dto.auth.RegisterRequest;
import com.ourkompos.backend.dto.batch.PackCompostRequest;
import com.ourkompos.backend.dto.batch.RecordHarvestRequest;
import com.ourkompos.backend.dto.deposit.CreateDepositRequest;
import com.ourkompos.backend.dto.finance.CreateExpenseRequest;
import com.ourkompos.backend.dto.order.CreateOrderRequest;
import com.ourkompos.backend.dto.order.OrderItemRequest;
import com.ourkompos.backend.entity.*;
import com.ourkompos.backend.repository.CompostBatchRepository;
import com.ourkompos.backend.repository.CompostProductRepository;
import com.ourkompos.backend.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CoreServicesIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CompostProductRepository compostProductRepository;

    @Autowired
    private CompostBatchRepository compostBatchRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void endToEndDepositLifecycleOrderAndFinanceFlow() throws Exception {
        // 1. Create test PENGURUS_RW and WARGA
        User pengurus = userRepository.save(User.builder()
                .namaLengkap("Petugas Uji")
                .noHp("081111222333")
                .passwordHash(passwordEncoder.encode("pass123"))
                .role(Role.PENGURUS_RW)
                .qrToken("QR-PETUGAS-UJI-1")
                .saldoDiskon(BigDecimal.ZERO)
                .build());

        RegisterRequest regReq = new RegisterRequest();
        regReq.setNoRumah("U-01");
        regReq.setNamaLengkap("Warga Setor");
        regReq.setNoHp("081222333444");
        regReq.setPassword("pass123");

        MvcResult regRes = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(regReq)))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode regJson = objectMapper.readTree(regRes.getResponse().getContentAsString());
        String wargaToken = regJson.path("data").path("accessToken").asText();
        String wargaQrToken = regJson.path("data").path("user").path("qrToken").asText();

        SecurityMockMvcRequestPostProcessors.UserRequestPostProcessor pengurusAuth =
                user(pengurus.getNoHp()).roles("PENGURUS_RW");

        // 2. Record deposit 5.00 kg -> +5000.00 saldoDiskon
        CreateDepositRequest depReq = new CreateDepositRequest();
        depReq.setQrToken(wargaQrToken);
        depReq.setBeratKg(new BigDecimal("5.00"));
        depReq.setCatatanPilahan("Bersih, bebas plastik");

        MvcResult depRes = mockMvc.perform(post("/api/deposits")
                        .with(pengurusAuth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(depReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.kreditDiskonDidapat").value(5000.0))
                .andReturn();

        Integer batchId = objectMapper.readTree(depRes.getResponse().getContentAsString())
                .path("data").path("batchId").asInt();

        // Warga checks my-history
        mockMvc.perform(get("/api/deposits/my-history")
                        .header("Authorization", "Bearer " + wargaToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].beratKg").value(5.0));

        // 3. Lifecycle: ferment -> harvest -> pack
        mockMvc.perform(patch("/api/batches/" + batchId + "/ferment")
                        .with(pengurusAuth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.statusProses").value("SEDANG_DIPROSES"));

        RecordHarvestRequest harvestReq = new RecordHarvestRequest();
        harvestReq.setHasilPanenKg(new BigDecimal("20.00"));
        harvestReq.setTglPanenAktual(LocalDate.now());

        mockMvc.perform(patch("/api/batches/" + batchId + "/harvest")
                        .with(pengurusAuth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(harvestReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.statusProses").value("SIAP_JUAL"))
                .andExpect(jsonPath("$.data.sisaCurahKg").value(20.0));

        CompostProduct product = compostProductRepository.findAllByIsActiveTrueOrderByIdAsc().stream()
                .findFirst()
                .orElseThrow();
        int initialStock = product.getStokKemasan();

        PackCompostRequest packReq = new PackCompostRequest();
        packReq.setProductId(product.getId());
        packReq.setJumlahKemasanJadi(2);

        mockMvc.perform(post("/api/batches/" + batchId + "/pack")
                        .with(pengurusAuth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(packReq)))
                .andExpect(status().isOk());

        CompostProduct updatedProduct = compostProductRepository.findById(product.getId()).orElseThrow();
        assertThat(updatedProduct.getStokKemasan()).isEqualTo(initialStock + 2);

        // 4. Products GET with personal discount simulation
        mockMvc.perform(get("/api/products")
                        .header("Authorization", "Bearer " + wargaToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].estimasiHargaWarga").isNumber());

        // 5. Order create + cancel (refunds saldoDiskon)
        OrderItemRequest itemReq = new OrderItemRequest();
        itemReq.setProductId(product.getId());
        itemReq.setQty(1);

        CreateOrderRequest orderReq = new CreateOrderRequest();
        orderReq.setMetodeBayar(PaymentMethod.QRIS);
        orderReq.setItems(List.of(itemReq));

        MvcResult cancelOrderRes = mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + wargaToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(orderReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.statusPesanan").value("MENUNGGU_BAYAR"))
                .andReturn();

        Integer cancelOrderId = objectMapper.readTree(cancelOrderRes.getResponse().getContentAsString())
                .path("data").path("id").asInt();

        mockMvc.perform(patch("/api/orders/" + cancelOrderId + "/cancel")
                        .header("Authorization", "Bearer " + wargaToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.statusPesanan").value("DIBATALKAN"));

        User wargaAfterCancel = userRepository.findByNoHp("081222333444").orElseThrow();
        assertThat(wargaAfterCancel.getSaldoDiskon()).isEqualByComparingTo("5000.00");

        // 6. Order create -> confirm-paid -> complete -> finance ledger & expense
        MvcResult paidOrderRes = mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + wargaToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(orderReq)))
                .andExpect(status().isCreated())
                .andReturn();

        Integer paidOrderId = objectMapper.readTree(paidOrderRes.getResponse().getContentAsString())
                .path("data").path("id").asInt();

        mockMvc.perform(patch("/api/orders/" + paidOrderId + "/confirm-paid")
                        .with(pengurusAuth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.statusPesanan").value("LUNAS"))
                .andExpect(jsonPath("$.data.paidAt").isNotEmpty());

        mockMvc.perform(patch("/api/orders/" + paidOrderId + "/complete")
                        .with(pengurusAuth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.statusPesanan").value("DIAMBIL"));

        CreateExpenseRequest expenseReq = new CreateExpenseRequest();
        expenseReq.setKategori(LedgerCategory.PEMBELIAN_BAHAN);
        expenseReq.setNominal(new BigDecimal("15000.00"));
        expenseReq.setKeterangan("Beli EM4 1 liter");

        mockMvc.perform(post("/api/finance/expense")
                        .with(pengurusAuth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(expenseReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.tipeMutasi").value("KELUAR"));

        mockMvc.perform(get("/api/finance/ledger")
                        .header("Authorization", "Bearer " + wargaToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.saldoKas").isNumber());
    }
}
