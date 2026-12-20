package com.motokredit.master.transaksi.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record MasterTransaksiMappingResponse(
    Long userId,
    String username,
    String fullName,
    List<MasterTransaksiMappingItemResponse> mappings,
    Instant updatedAt,
    /** Home cabang user yang mapping-nya sedang dibuka. */
    String homeBranch,
    /** Saldo leaf Khasanah pada slice {@code homeBranch} user terpilih. Null jika belum ada leaf. */
    BigDecimal kasKasanahSaldo,
    String kasKasanahKode,
    String kasKasanahNama) {}
