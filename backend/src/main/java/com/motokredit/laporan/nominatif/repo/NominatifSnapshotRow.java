package com.motokredit.laporan.nominatif.repo;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Baris join snapshot kontrak + master live untuk console nominatif.
 * {@code statusLive} tidak ditampilkan: populasi snapshot selalu ACTIVE pada malam itu.
 */
public record NominatifSnapshotRow(
    Long loanContractId,
    String nomorRekeningKredit,
    String nomorKontrak,
    String noReferensiInternal,
    String debtorCif,
    String debtorNama,
    Long productId,
    String productKode,
    String productNama,
    BigDecimal plafon,
    Integer tenorBulan,
    LocalDate tanggalMulai,
    Short kolSaatItu,
    Short kolCifSaatItu,
    BigDecimal saldoTitipan,
    String statusLive,
    String kodeCabang) {}
