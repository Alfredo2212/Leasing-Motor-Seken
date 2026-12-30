package com.motokredit.suratpk.service;

import static com.motokredit.suratpk.model.SuratPkField.*;

import com.motokredit.agunan.web.dto.AgunanResponse;
import com.motokredit.common.web.ApiException;
import com.motokredit.debitur.web.dto.DebiturResponse;
import com.motokredit.loan.web.dto.LoanContractResponse;
import com.motokredit.suratpk.model.SuratPkData;
import com.motokredit.suratpk.model.SuratPkData.WilayahKtp;
import com.motokredit.suratpk.model.SuratPkField;
import com.motokredit.suratpk.model.SuratPkIsian;
import com.motokredit.suratpk.model.SuratPkMapping;
import com.motokredit.suratpk.model.SuratPkMapping.Pilihan;
import com.motokredit.suratpk.model.SuratPkMappingKey;
import com.motokredit.suratpk.model.SuratPkSumber;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Satu-satunya tempat yang menghitung nilai asli Surat PK dari data aplikasi dan mapping. */
@Component
public class SuratPkMapper {

  private static final Logger log = LoggerFactory.getLogger(SuratPkMapper.class);

  /**
   * Nilai asli beserta label sumber tiap field.
   *
   * @param manual field yang diisi staff, termasuk field ambigu yang dipetakan ke Isi manual
   * @param ikutTanggal true bila J9 diturunkan dari tanggal surat
   * @param ikutUser field yang nilainya bergantung pada user pengunduh atau penyimpan
   * @param asal data master asal nilai otomatis
   * @param ikutSimpan field yang nilainya adalah nama user penyimpan
   * @param kawin true bila nasabah tercatat kawin
   */
  public record Hasil(
      SuratPkIsian isian,
      Map<SuratPkField, String> sumber,
      Set<SuratPkField> manual,
      boolean ikutTanggal,
      Set<SuratPkField> ikutUser,
      Map<SuratPkField, String> asal,
      Set<SuratPkField> ikutSimpan,
      boolean kawin) {}

  public Hasil hitung(SuratPkData data, SuratPkMapping mapping) {
    Pengisi isi = new Pengisi();
    isiFieldJelas(isi, data);
    Map<SuratPkField, String> asal = new EnumMap<>(isi.sumber);
    asal.remove(TANGGAL);
    Set<SuratPkField> manual = EnumSet.noneOf(SuratPkField.class);
    Set<SuratPkField> ikutUser = EnumSet.noneOf(SuratPkField.class);
    Set<SuratPkField> ikutSimpan = EnumSet.noneOf(SuratPkField.class);
    for (SuratPkMappingKey key : SuratPkMappingKey.values()) {
      Pilihan pilihan = mapping.untuk(key);
      for (SuratPkField field : key.fields()) {
        isi.sumber.put(field, pilihan.sumber().label());
        if (pilihan.sumber() == SuratPkSumber.ISI_MANUAL) {
          manual.add(field);
        }
        if (pilihan.sumber().ikutUser()) {
          ikutUser.add(field);
        }
        if (pilihan.sumber() == SuratPkSumber.USER_PENYIMPAN) {
          ikutSimpan.add(field);
        }
        if (pilihan.sumber().asal() != null) {
          asal.put(field, pilihan.sumber().asal());
        }
        isiFieldAmbigu(isi, field, pilihan, data);
      }
    }
    for (SuratPkField field : SuratPkField.values()) {
      if (isi.sumber.putIfAbsent(field, SuratPkSumber.ISI_MANUAL.label()) == null) {
        manual.add(field);
      }
    }
    boolean ikutTanggal =
        mapping.untuk(SuratPkMappingKey.HARI_TANGGAL).sumber() == SuratPkSumber.TANGGAL_SISTEM;
    String kawin = data.nasabah().statusPerkawinan();
    return new Hasil(
        isi.isian,
        isi.sumber,
        manual,
        ikutTanggal,
        ikutUser,
        asal,
        ikutSimpan,
        kawin != null && "KAWIN".equalsIgnoreCase(kawin.strip()));
  }

  private void isiFieldJelas(Pengisi isi, SuratPkData data) {
    LoanContractResponse k = data.kredit();
    DebiturResponse n = data.nasabah();
    WilayahKtp w = data.wilayahKtp() == null ? WilayahKtp.KOSONG : data.wilayahKtp();
    AgunanResponse a = data.agunan();

    isi.sumber("Tanggal sistem").tanggal(TANGGAL, data.tanggalSistem());

    isi.sumber("Nasabah");
    isi.teks(NAMA, n.namaLengkap());
    isi.teks(NIK, n.nik());
    isi.teks(TTL, SuratPkFormatter.tempatTanggalLahir(n.tempatLahir(), n.tanggalLahir()));
    isi.teks(
        ALAMAT_KTP,
        SuratPkFormatter.alamat(
            n.ktpAlamatLengkap(), n.ktpRt(), n.ktpRw(), w.kelurahan(), w.kecamatan(), w.kabKota()));
    isi.teks(JABATAN, n.jabatan());
    isi.teks(NAMA_PERUSAHAAN, n.namaPerusahaan());
    isi.teks(ALAMAT_PERUSAHAAN, n.alamatKantor());
    isi.teks(TELEPON_PERUSAHAAN, n.teleponKantor());
    isi.teks(NAMA_IBU, n.namaGadisIbuKandung());

    isi.sumber("Agunan");
    isi.teks(BPKB_NOMOR, a == null ? null : a.bpkbNomor());
    isi.tanggal(BPKB_TANGGAL, a == null ? null : a.bpkbTanggalDikeluarkan());
    isi.teks(MERK_TIPE, a == null ? null : SuratPkFormatter.merkTipe(a.merk(), a.tipe()));
    isi.teks(WARNA, a == null ? null : a.warna());
    isi.teks(NOMOR_POLISI, a == null ? null : a.nomorPolisi());
    isi.angka(TAHUN, a == null ? null : a.tahunPembuatan());
    isi.teks(NOMOR_MESIN, a == null ? null : a.nomorMesin());
    isi.teks(NOMOR_RANGKA, a == null ? null : a.nomorRangka());

    isi.sumber("Kredit");
    isi.angka(HARGA_OTR, k.hargaKendaraan());
    isi.angka(UANG_MUKA, k.uangMuka());
    isi.angka(JANGKA_WAKTU, k.tenorBulan());
  }

  private void isiFieldAmbigu(Pengisi isi, SuratPkField field, Pilihan p, SuratPkData data) {
    DebiturResponse n = data.nasabah();
    SuratPkData.Tambahan t = data.tambahan();
    switch (p.sumber()) {
      // J18 yang tidak diisi mempertahankan rumus template, jadi isian manual harus mengosongkannya.
      case ISI_MANUAL -> isi.teks(field, null);
      case RUMUS_SALIN_KTP -> {}
      case DOMISILI_JIKA_BEDA -> {
        if (n.domisiliBerbedaKtp()) {
          WilayahKtp w = t.wilayahDomisili() == null ? WilayahKtp.KOSONG : t.wilayahDomisili();
          isi.teks(
              field,
              SuratPkFormatter.alamat(
                  n.domAlamatLengkap(), n.domRt(), n.domRw(), w.kelurahan(), w.kecamatan(),
                  w.kabKota()));
          if (!isi.isian.ada(field)) {
            isi.isian.kosongkan(field);
          }
        }
      }
      case KONSTANTA -> isi.teks(field, p.konstanta());
      case NAMA_CABANG -> isi.teks(field, t.namaCabang());
      case NO_REFERENSI -> isi.teks(field, data.kredit().noReferensiInternal());
      case NO_KONTRAK -> isi.teks(field, data.kredit().nomorKontrak());
      case NO_REKENING -> isi.teks(field, data.kredit().nomorRekeningKredit());
      case CIF -> isi.teks(field, n.cif());
      case TANGGAL_SISTEM -> isi.teks(field, SuratPkFormatter.hariTanggal(data.tanggalSistem()));
      case TANGGAL_MULAI -> {
        SuratPkFormatter.JatuhTempo jt =
            SuratPkFormatter.jatuhTempo(data.kredit().tanggalMulai());
        if (jt == null) {
          return;
        }
        switch (field) {
          case JATUH_TEMPO_HARI -> isi.angka(field, jt.hari());
          case JATUH_TEMPO_BULAN -> isi.teks(field, jt.bulan());
          case JATUH_TEMPO_TAHUN -> isi.teks(field, jt.tahun());
          default -> throw new IllegalStateException("Field jatuh tempo tidak dikenal: " + field);
        }
      }
      case HP -> isi.teks(field, n.nomorHandphone());
      case TELEPON_RUMAH -> isi.teks(field, n.teleponRumah());
      case HP_LALU_TELEPON_RUMAH -> {
        String hp = n.nomorHandphone();
        isi.teks(field, hp == null || hp.isBlank() ? n.teleponRumah() : hp);
      }
      case STATUS_PEKERJAAN -> isi.teks(field, n.statusPekerjaan());
      case BIDANG_USAHA -> isi.teks(field, n.bidangUsaha());
      case STATUS_DAN_BIDANG ->
          isi.teks(field, SuratPkFormatter.pekerjaan(n.statusPekerjaan(), n.bidangUsaha()));
      case TOTAL_PENGHASILAN -> isi.angka(field, totalPenghasilan(n));
      case PENGHASILAN_POKOK -> isi.angka(field, n.penghasilanPokok());
      case ATAS_NAMA_BPKB ->
          isi.teks(field, data.agunan() == null ? null : data.agunan().bpkbAtasNama());
      case PEMILIK_BPKB ->
          isi.teks(field, data.agunan() == null ? null : data.agunan().bpkbPemilik());
      case USER_PENGUNDUH -> isi.teks(field, t.pengunduh());
      case USER_PENYIMPAN -> isi.teks(field, t.penyimpan());
    }
  }

  /** Layanan nasabah menjumlahkan komponen kosong menjadi 0. Di surat itu berarti tidak ada data. */
  private static BigDecimal totalPenghasilan(DebiturResponse n) {
    boolean kosong =
        n.penghasilanPokok() == null
            && n.tunjanganTetap() == null
            && n.tunjanganTidakTetap() == null
            && n.penghasilanLainnya() == null;
    return kosong ? null : n.totalPenghasilan();
  }

  /** Data sumber yang tidak muat di Excel dilewati supaya unduhan tetap bisa dilakukan. */
  private static final class Pengisi {
    private final SuratPkIsian isian = new SuratPkIsian();
    private final Map<SuratPkField, String> sumber = new EnumMap<>(SuratPkField.class);
    private String labelAktif;

    Pengisi sumber(String label) {
      labelAktif = label;
      return this;
    }

    void teks(SuratPkField field, String nilai) {
      isi(field, () -> isian.isi(field, nilai));
    }

    void angka(SuratPkField field, BigDecimal nilai) {
      isi(field, () -> isian.isi(field, nilai));
    }

    void angka(SuratPkField field, Integer nilai) {
      isi(field, () -> isian.isi(field, nilai));
    }

    void tanggal(SuratPkField field, LocalDate nilai) {
      isi(field, () -> isian.isi(field, nilai));
    }

    private void isi(SuratPkField field, Runnable aksi) {
      if (labelAktif != null) {
        sumber.putIfAbsent(field, labelAktif);
      }
      try {
        aksi.run();
      } catch (ApiException ex) {
        log.warn("Nilai sumber Surat PK dilewati: {}", ex.getMessage());
      }
    }
  }
}
