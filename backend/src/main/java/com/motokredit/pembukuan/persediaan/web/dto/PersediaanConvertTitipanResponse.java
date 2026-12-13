package com.motokredit.pembukuan.persediaan.web.dto;

import java.math.BigDecimal;

/** Rekening titipan kontrak yang akan didebet saat Jadikan Agunan. */
public record PersediaanConvertTitipanResponse(
    Long loanContractId,
    String nomorRekeningKredit,
    String debtorNama,
    BigDecimal saldoTitipan,
    Long coaTitipanId,
    String coaTitipanLabel,
    /** Cabang kontrak / rekening yang akan didebet. */
    String kodeCabangNorek) {}
