package com.motokredit.pembukuan.persediaan.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record TransaksiPersediaanResponse(
    Long id,
    String jenis,
    String status,
    Long userTransaksiId,
    String kodeCabang,
    BigDecimal harga,
    Long coaDebetId,
    String coaDebetLabel,
    Long coaKreditId,
    String coaKreditLabel,
    Long masterParentCoaId,
    Long journalEntryId,
    LocalDate tanggalSet,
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
    String keterangan,
    String nama,
    Integer kuantitas,
    List<PersediaanFotoItem> foto,
    boolean pengkinianMenunggu,
    Instant createdAt,
    Instant updatedAt) {}
