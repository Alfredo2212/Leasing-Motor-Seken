package com.motokredit.suratpk.service;

import com.motokredit.common.web.ApiException;
import com.motokredit.suratpk.model.SuratPkAturanRumus;
import com.motokredit.suratpk.model.SuratPkField;
import com.motokredit.suratpk.model.SuratPkIsian;
import com.motokredit.suratpk.model.SuratPkTersimpan.Nilai;
import com.motokredit.suratpk.web.dto.SuratPkDtos.Field;
import java.util.Map;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Menggabungkan nilai asli dengan nilai tersimpan: tersimpan dulu, lalu asli, lalu kosong. */
final class SuratPkSusunan {

  private static final Logger log = LoggerFactory.getLogger(SuratPkSusunan.class);

  private final SuratPkMapper.Hasil hasil;
  private final Map<SuratPkField, Nilai> tersimpan;
  private final boolean kendaraanTerkunci;
  private final SuratPkIsian isian;

  SuratPkSusunan(
      SuratPkMapper.Hasil hasil, Map<SuratPkField, Nilai> tersimpan, boolean kendaraanTerkunci) {
    this.hasil = hasil;
    this.tersimpan = tersimpan;
    this.kendaraanTerkunci = kendaraanTerkunci;
    this.isian = hasil.isian().salinan();
    tersimpan.forEach(
        (f, n) -> {
          try {
            isian.isi(f, SuratPkIsian.validasi(f, n.nilai()));
          } catch (ApiException ex) {
            log.warn("Nilai tersimpan Surat PK dilewati: {}", ex.getMessage());
          }
        });
    if (hasil.ikutTanggal() && !tersimpan.containsKey(SuratPkField.HARI_TANGGAL)) {
      isian.isi(SuratPkField.HARI_TANGGAL, nilaiAsli(SuratPkField.HARI_TANGGAL));
    }
  }

  SuratPkIsian isian() {
    return isian;
  }

  boolean manual(SuratPkField f) {
    return hasil.manual().contains(f);
  }

  boolean terkunci(SuratPkField f) {
    return kendaraanTerkunci && f.kendaraan();
  }

  private boolean asliRumus(SuratPkField f) {
    return f.aturanRumus() == SuratPkAturanRumus.TIMPA_JIKA_DIISI && !hasil.isian().ada(f);
  }

  private boolean ikutTanggal(SuratPkField f) {
    return f == SuratPkField.HARI_TANGGAL && hasil.ikutTanggal();
  }

  /** Nilai yang berlaku bila field ini tidak dioverwrite. */
  String nilaiAsli(SuratPkField f) {
    if (asliRumus(f)) {
      // Satu-satunya rumus jenis ini adalah J18 = J16.
      return isian.bentukBaku(SuratPkField.ALAMAT_KTP);
    }
    if (ikutTanggal(f)) {
      return SuratPkFormatter.hariTanggal(isian.tanggal(SuratPkField.TANGGAL));
    }
    return hasil.isian().bentukBaku(f);
  }

  /** Pembanding perubahan data sumber, tidak terpengaruh overwrite field lain. */
  String nilaiSumber(SuratPkField f) {
    return hasil.isian().bentukBaku(asliRumus(f) ? SuratPkField.ALAMAT_KTP : f);
  }

  /** @param penyimpanBerikut nama user yang akan tersimpan bila form disimpan, atau null */
  Field field(SuratPkField f, String penyimpanBerikut) {
    Nilai n = tersimpan.get(f);
    boolean rumus = asliRumus(f) && !isian.ada(f);
    String asli = nilaiAsli(f);
    boolean berubah =
        n != null
            && !f.ikutHari()
            && !hasil.ikutUser().contains(f)
            && !Objects.equals(n.nilaiAsli(), nilaiSumber(f));
    return new Field(
        f.kode(),
        f.label(),
        f.sel(),
        f.tipe().name(),
        f.jenis().name(),
        rumus ? asli : isian.bentukBaku(f),
        hasil.sumber().get(f),
        rumus,
        asli,
        asliRumus(f),
        ikutTanggal(f),
        n != null,
        manual(f),
        f.wajib(),
        f.kendaraan(),
        terkunci(f),
        berubah,
        berubah ? n.nilaiAsli() : null,
        f.opsional(hasil.kawin()),
        hasil.asal().get(f),
        hasil.ikutSimpan().contains(f) && !Objects.equals(penyimpanBerikut, asli)
            ? penyimpanBerikut
            : null);
  }
}
