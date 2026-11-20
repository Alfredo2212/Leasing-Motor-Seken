package com.motokredit.pembukuan.rincianaba.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record RincianAbaRowResponse(
    Long id,
    Long coaId,
    String jenis,
    String nomorRekening,
    BigDecimal nominal,
    BigDecimal bungaPa,
    LocalDate tanggalBuka,
    /** Tenor bulan — terisi untuk DEPOSITO; null untuk Tabungan/Giro. */
    Integer jangkaWaktuBulan,
    /** Jatuh tempo = tanggalBuka + jangkaWaktuBulan; null jika bukan Deposito. */
    LocalDate tanggalJatuhTempo,
    String keteranganSistem,
    String keteranganUser,
    String status,
    String kodeCabang,
    String sourceTxnType,
    Long sourceTxnId,
    Instant createdAt,
    Instant updatedAt) {}
