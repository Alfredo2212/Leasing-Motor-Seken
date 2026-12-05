package com.motokredit.pembukuan.persediaan.web.dto;

import java.math.BigDecimal;

public record PostPersediaanMutasiRequest(
    String arah,
    Integer kuantitas,
    BigDecimal hargaTotal,
    Long coaLawanId,
    Long assigneeUserId,
    String jalur,
    String password) {}
