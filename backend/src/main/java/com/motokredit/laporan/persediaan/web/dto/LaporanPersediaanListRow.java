package com.motokredit.laporan.persediaan.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Projection JPQL — dimensi filter = {@code u.homeBranch} (home pembuat). */
public record LaporanPersediaanListRow(
    Long id,
    String jenis,
    String status,
    BigDecimal harga,
    LocalDate tanggalSet,
    String jenisKendaraan,
    String merk,
    String tipe,
    String nomorPolisi,
    String nama,
    Integer kuantitas,
    Long coaDebetId,
    Long coaKreditId,
    Long userTransaksiId,
    String userUsername,
    String userNama,
    String creatorHomeBranch) {}