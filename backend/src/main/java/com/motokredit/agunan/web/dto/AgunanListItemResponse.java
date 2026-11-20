package com.motokredit.agunan.web.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** Ringkas untuk list agunan & overview kredit. */
public record AgunanListItemResponse(
    Long id,
    Long loanContractId,
    String status,
    String noReferensiInternal,
    String nomorKontrak,
    String debtorCif,
    String debtorNama,
    String loanStatus,
    String jenisKendaraan,
    String merk,
    String tipe,
    String nomorPolisi,
    BigDecimal nilaiTaksasi,
    int jumlahFoto,
  /** Cabang kontrak / home draft kredit terkait (filter §19.9). */
    String listCabang,
    Instant createdAt) {}
