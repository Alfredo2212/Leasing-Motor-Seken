package com.motokredit.suratpk.model;

import com.motokredit.agunan.web.dto.AgunanResponse;
import com.motokredit.debitur.web.dto.DebiturResponse;
import com.motokredit.loan.web.dto.LoanContractResponse;
import java.time.LocalDate;

/**
 * Data aplikasi yang menjadi sumber Surat PK untuk satu kredit.
 *
 * @param agunan agunan COMPLETE yang dipakai, atau null
 */
public record SuratPkData(
    LoanContractResponse kredit,
    DebiturResponse nasabah,
    WilayahKtp wilayahKtp,
    AgunanResponse agunan,
    LocalDate tanggalSistem,
    Tambahan tambahan) {

  public SuratPkData {
    tambahan = tambahan == null ? Tambahan.KOSONG : tambahan;
  }

  public SuratPkData(
      LoanContractResponse kredit,
      DebiturResponse nasabah,
      WilayahKtp wilayahKtp,
      AgunanResponse agunan,
      LocalDate tanggalSistem) {
    this(kredit, nasabah, wilayahKtp, agunan, tanggalSistem, Tambahan.KOSONG);
  }

  /** Nama wilayah sebuah alamat. */
  public record WilayahKtp(String kelurahan, String kecamatan, String kabKota) {
    public static final WilayahKtp KOSONG = new WilayahKtp(null, null, null);
  }

  /** Data yang hanya dibutuhkan pilihan mapping tertentu. */
  public record Tambahan(
      WilayahKtp wilayahDomisili, String namaCabang, String pengunduh, String penyimpan) {
    public static final Tambahan KOSONG = new Tambahan(null, null, null, null);
  }
}
