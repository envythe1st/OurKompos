package com.ourkompos.backend.dto.finance;

import com.ourkompos.backend.entity.LedgerCategory;
import com.ourkompos.backend.entity.LedgerMutationType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LedgerEntryResponse {
    private Integer id;
    private Integer orderId;
    private String nomorInvoice;
    private LedgerMutationType tipeMutasi;
    private LedgerCategory kategori;
    private BigDecimal nominal;
    private String keterangan;
    private Integer createdById;
    private String createdByNama;
    private LocalDateTime createdAt;
}
