package com.motokredit.teller.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record TellerRekeningLookupResponse(
    Long loanContractId,
    String nomorRekeningKredit,
    String nomorKontrak,
    String noReferensiInternal,
    String status,
    Long debtorId,
    String debtorCif,
    String debtorNama,
    BigDecimal saldoTitipan,
    LocalDate tanggalSistem) {}
