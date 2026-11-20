package com.motokredit.loan.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record LoanContractListItemResponse(
    Long id,
    String noReferensiInternal,
    Long debtorId,
    String debtorCif,
    String debtorNama,
    Long productId,
    String productKode,
    String status,
    BigDecimal plafon,
    Integer tenorBulan,
    String nomorKontrak,
    String nomorRekeningKredit,
    /** Dimensi filter §19.9 (home pembuat atau cabang kontrak). */
    String listCabang,
    Instant createdAt) {}
