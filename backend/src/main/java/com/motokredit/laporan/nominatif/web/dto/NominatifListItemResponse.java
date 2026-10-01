package com.motokredit.laporan.nominatif.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Satu baris console Laporan Nominatif Kredit (satu rekening / kontrak). */
public record NominatifListItemResponse(
    Long loanContractId,
    String nomorRekeningKredit,
    String nomorKontrak,
    String noReferensiInternal,
    String debtorCif,
    String debtorNama,
    Long productId,
    String productKode,
    String productNama,
    String status,
    BigDecimal plafon,
    BigDecimal saldoBerjalan,
    BigDecimal sisaPokok,
    BigDecimal sisaBunga,
    BigDecimal denda,
    BigDecimal saldoTitipan,
    Short kolSaatIni,
    Integer maxHariTunggak,
    Integer tenorBulan,
    LocalDate tanggalMulai) {}
