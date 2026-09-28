package com.motokredit.collection.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Baris list Collection JTO — sumber live installment_schedules. */
public record JtoListItemResponse(
    Long scheduleId,
    Long loanContractId,
    String nomorRekeningKredit,
    String nomorKontrak,
    String debtorNama,
    int noAngsuran,
    LocalDate tglJatuhTempo,
    int hariTunggak,
    BigDecimal sisaPokok,
    BigDecimal sisaBunga,
    BigDecimal denda,
    Short kolSaatIni,
    String status) {}
