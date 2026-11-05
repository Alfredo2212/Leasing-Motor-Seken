package com.motokredit.agunan.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record AgunanResponse(
    Long id,
    Long loanContractId,
    String status,
    String noReferensiInternal,
    String nomorKontrak,
    String nomorRekeningKredit,
    String debtorCif,
    String debtorNama,
    String loanStatus,
    String jenisKendaraan,
    String merk,
    String tipe,
    Integer tahunPembuatan,
    String nomorPolisi,
    String nomorMesin,
    String nomorRangka,
    String warna,
    String stnkNomor,
    LocalDate stnkBerlakuMulai,
    LocalDate stnkBerlakuSampai,
    String bpkbAtasNama,
    String bpkbNomor,
    LocalDate bpkbTanggalDikeluarkan,
    String bpkbPemilik,
    BigDecimal nilaiTaksasi,
    String keterangan,
    List<AgunanFotoItemResponse> foto,
    Instant createdAt,
    Instant updatedAt,
    boolean pengkinianMenunggu) {}
