package com.motokredit.loan.web.dto;

import java.math.BigDecimal;

/** Biaya kontrak — Phase 6.2.2: pilih jenis Master Kredit + nominal (nama snapshot). */
public record LoanBiayaStubDto(Long jenisBiayaId, String nama, BigDecimal nominal) {}
