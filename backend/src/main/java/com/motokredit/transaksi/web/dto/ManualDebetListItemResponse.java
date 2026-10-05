package com.motokredit.transaksi.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Baris eligible Manual Debet Angsuran (grain: 1 angsuran). */
public record ManualDebetListItemResponse(
    Long scheduleId,
    Long loanContractId,
    String nomorRekeningKredit,
    String debtorNama,
    int noAngsuran,
    LocalDate tglJatuhTempo,
    int hariTunggak,
    BigDecimal sisaPokok,
    BigDecimal sisaBunga,
    BigDecimal denda,
    String status,
    BigDecimal saldoTitipan,
    Short kolSaatIni) {}
