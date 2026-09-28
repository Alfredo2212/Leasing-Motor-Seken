package com.motokredit.loan.web.dto;

import java.math.BigDecimal;

/** Ringkas agunan di overview kredit (Section 3.4). */
public record LoanAgunanRingkasDto(
    Long id,
    String jenisKendaraan,
    String merk,
    String tipe,
    String nomorPolisi,
    BigDecimal nilaiTaksasi,
    int jumlahFoto) {}
