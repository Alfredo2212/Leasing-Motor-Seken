package com.motokredit.accounting.web.dto;

import java.math.BigDecimal;

public record JournalLineResponse(
    short lineNo,
    Long coaId,
    String coaKode,
    String coaNama,
    String side,
    BigDecimal nominal,
    String keteranganSistem,
    String keteranganUser,
    /** Tag cabang baris jurnal (Cabang §12.2 / §19.1). */
    String kodeCabang) {}
