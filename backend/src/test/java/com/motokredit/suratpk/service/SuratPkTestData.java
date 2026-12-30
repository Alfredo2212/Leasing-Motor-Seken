package com.motokredit.suratpk.service;

import com.motokredit.agunan.web.dto.AgunanResponse;
import com.motokredit.debitur.web.dto.DebiturResponse;
import com.motokredit.loan.web.dto.LoanContractResponse;
import java.lang.reflect.Constructor;
import java.lang.reflect.RecordComponent;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

/** Membangun record DTO besar dari nama komponen; sisanya null atau nilai nol. */
final class SuratPkTestData {

  static final LocalDate HARI_INI = LocalDate.of(2026, 5, 25);

  private SuratPkTestData() {}

  static <T extends Record> T rec(Class<T> type, Object... pasangan) {
    Map<String, Object> nilai = new HashMap<>();
    for (int i = 0; i < pasangan.length; i += 2) {
      nilai.put((String) pasangan[i], pasangan[i + 1]);
    }
    RecordComponent[] komponen = type.getRecordComponents();
    Class<?>[] tipe = new Class<?>[komponen.length];
    Object[] args = new Object[komponen.length];
    for (int i = 0; i < komponen.length; i++) {
      tipe[i] = komponen[i].getType();
      Object v = nilai.remove(komponen[i].getName());
      if (v == null && tipe[i] == boolean.class) {
        v = false;
      } else if (v == null && tipe[i] == int.class) {
        v = 0;
      }
      args[i] = v;
    }
    if (!nilai.isEmpty()) {
      throw new IllegalArgumentException("Komponen tidak dikenal: " + nilai.keySet());
    }
    try {
      Constructor<T> c = type.getDeclaredConstructor(tipe);
      return c.newInstance(args);
    } catch (ReflectiveOperationException ex) {
      throw new IllegalStateException(ex);
    }
  }

  static LoanContractResponse kredit() {
    return rec(
        LoanContractResponse.class,
        "id", 10L,
        "noReferensiInternal", "REF/2026/00001",
        "debtorId", 20L,
        "status", "ACTIVE",
        "hargaKendaraan", new BigDecimal("10500000.00"),
        "uangMuka", new BigDecimal("4500000.00"),
        "tenorBulan", 12,
        "tanggalMulai", LocalDate.of(2026, 6, 25));
  }

  static DebiturResponse nasabah() {
    return rec(
        DebiturResponse.class,
        "id", 20L,
        "cif", "CIF001",
        "nik", "2103010603640001",
        "namaLengkap", "Budi Santoso",
        "tempatLahir", "Tanjung",
        "tanggalLahir", LocalDate.of(1964, 3, 6),
        "namaGadisIbuKandung", "Siti",
        "nomorHandphone", "081234567890",
        "teleponRumah", "0771123456",
        "ktpKabkotaId", 1L,
        "ktpKecamatanId", 2L,
        "ktpKelurahanId", 3L,
        "ktpRt", "001",
        "ktpRw", "006",
        "ktpAlamatLengkap", "JL. Mawar",
        "statusPekerjaan", "Wiraswasta",
        "namaPerusahaan", "Toko Maju",
        "jabatan", "Pemilik",
        "teleponKantor", "0771654321",
        "alamatKantor", "JL. Melati",
        "penghasilanPokok", new BigDecimal("5000000.00"),
        "totalPenghasilan", new BigDecimal("6000000.00"),
        "status", "COMPLETE");
  }

  static AgunanResponse agunan(long id, String status) {
    return rec(
        AgunanResponse.class,
        "id", id,
        "loanContractId", 10L,
        "status", status,
        "merk", "Yamaha",
        "tipe", "Lexi",
        "tahunPembuatan", 2024,
        "nomorPolisi", "BP 1234 AB",
        "nomorMesin", "MSN001",
        "nomorRangka", "RGK001",
        "warna", "Hitam",
        "bpkbAtasNama", "Andi",
        "bpkbPemilik", "Orang Lain",
        "bpkbNomor", "B-001",
        "bpkbTanggalDikeluarkan", LocalDate.of(2024, 1, 15));
  }
}
