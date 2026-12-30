package com.motokredit.suratpk.model;

import static com.motokredit.suratpk.model.SuratPkAturanRumus.TIMPA;
import static com.motokredit.suratpk.model.SuratPkAturanRumus.TIMPA_JIKA_DIISI;
import static com.motokredit.suratpk.model.SuratPkAturanRumus.TOLAK;
import static com.motokredit.suratpk.model.SuratPkBagian.DATA_KENDARAAN;
import static com.motokredit.suratpk.model.SuratPkBagian.DATA_PENDUKUNG;
import static com.motokredit.suratpk.model.SuratPkBagian.DATA_PENYEWA;
import static com.motokredit.suratpk.model.SuratPkBagian.HEADER;
import static com.motokredit.suratpk.model.SuratPkJenis.AMBIGU;
import static com.motokredit.suratpk.model.SuratPkJenis.JELAS;
import static com.motokredit.suratpk.model.SuratPkJenis.MANUAL;
import static com.motokredit.suratpk.model.SuratPkTipe.ANGKA;
import static com.motokredit.suratpk.model.SuratPkTipe.TEKS;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Katalog sel isian sheet Inputan. Nama konstanta adalah kode tetap yang dipakai untuk menyimpan
 * data, jadi jangan diganti.
 */
public enum SuratPkField {
  BERTEMPAT(HEADER, "Bertempat", "J7", TEKS, AMBIGU),
  TANGGAL(HEADER, "Tanggal", "J8", SuratPkTipe.TANGGAL, JELAS, TIMPA),
  HARI_TANGGAL(HEADER, "Hari dan tanggal", "J9", TEKS, AMBIGU),
  JATUH_TEMPO_HARI(HEADER, "Hari jatuh tempo", "AD8", ANGKA, AMBIGU),
  JATUH_TEMPO_BULAN(HEADER, "Bulan jatuh tempo", "AF8", TEKS, AMBIGU),
  JATUH_TEMPO_TAHUN(HEADER, "Tahun jatuh tempo", "AJ8", TEKS, AMBIGU),
  ID_COS(HEADER, "ID_COS", "J10", TEKS, AMBIGU),

  NAMA(DATA_PENYEWA, "Nama", "J11", TEKS, JELAS),
  NIK(DATA_PENYEWA, "No. KTP/SIM/PASPOR", "J12", TEKS, JELAS),
  TTL(DATA_PENYEWA, "Tempat, Tgl Lahir", "J13", TEKS, JELAS),
  TELEPON(DATA_PENYEWA, "No. Telp & HP", "J14", TEKS, AMBIGU),
  ALAMAT_KTP(DATA_PENYEWA, "Alamat KTP", "J16", TEKS, JELAS),
  ALAMAT_SEKARANG(DATA_PENYEWA, "Alamat Sekarang", "J18", TEKS, AMBIGU, TIMPA_JIKA_DIISI),
  PEKERJAAN(DATA_PENYEWA, "Pekerjaan / Usaha", "J20", TEKS, AMBIGU),
  JABATAN(DATA_PENYEWA, "Jabatan", "J21", TEKS, JELAS),
  NAMA_PERUSAHAAN(DATA_PENYEWA, "Nama Perusahaan", "J22", TEKS, JELAS),
  ALAMAT_PERUSAHAAN(DATA_PENYEWA, "Alamat Perusahaan", "J23", TEKS, JELAS),
  TELEPON_PERUSAHAAN(DATA_PENYEWA, "No. Telp Perusahaan", "J25", TEKS, JELAS),
  PENGHASILAN(DATA_PENYEWA, "Jumlah Penghasilan", "K26", ANGKA, AMBIGU),
  JUMLAH_TANGGUNGAN(DATA_PENYEWA, "Jumlah Tanggungan", "J27", TEKS, MANUAL),
  NAMA_IBU(DATA_PENYEWA, "Nama Ibu Kandung", "J28", TEKS, JELAS),
  PASANGAN_NAMA(DATA_PENYEWA, "Nama istri/suami", "AD11", TEKS, MANUAL),
  PASANGAN_NIK(DATA_PENYEWA, "KTP istri/suami", "AD12", TEKS, MANUAL),
  PASANGAN_TTL(DATA_PENYEWA, "TTL istri/suami", "AD13", TEKS, MANUAL),
  PASANGAN_TELEPON(DATA_PENYEWA, "HP istri/suami", "AD14", TEKS, MANUAL),
  PASANGAN_PEKERJAAN(DATA_PENYEWA, "Pekerjaan istri/suami", "AD20", TEKS, MANUAL),

  BPKB_NAMA(DATA_KENDARAAN, "Nama BPKB", "J32", TEKS, AMBIGU),
  BPKB_ALAMAT(DATA_KENDARAAN, "Alamat BPKB", "J33", TEKS, MANUAL),
  BPKB_NOMOR(DATA_KENDARAAN, "No. BPKB", "J34", TEKS, JELAS),
  BPKB_TANGGAL(DATA_KENDARAAN, "Tanggal BPKB", "J35", SuratPkTipe.TANGGAL, JELAS),
  FAKTUR_NOMOR(DATA_KENDARAAN, "No. Faktur", "J36", TEKS, MANUAL),
  FAKTUR_TANGGAL(DATA_KENDARAAN, "Tanggal Faktur", "J37", SuratPkTipe.TANGGAL, MANUAL),
  MERK_TIPE(DATA_KENDARAAN, "Merek / Type", "J38", TEKS, JELAS),
  WARNA(DATA_KENDARAAN, "Warna", "J39", TEKS, JELAS),
  NOMOR_POLISI(DATA_KENDARAAN, "Nomor polisi", "J40", TEKS, JELAS),
  TAHUN(DATA_KENDARAAN, "Tahun", "J41", ANGKA, JELAS),
  NOMOR_MESIN(DATA_KENDARAAN, "Nomor mesin", "J42", TEKS, JELAS),
  NOMOR_RANGKA(DATA_KENDARAAN, "Nomor rangka", "J43", TEKS, JELAS),
  ISI_SILINDER(DATA_KENDARAAN, "Isi Silinder", "J44", TEKS, MANUAL),
  HARGA_OTR(DATA_KENDARAAN, "OTR/Harga Motor", "K45", ANGKA, JELAS),
  UANG_MUKA(DATA_KENDARAAN, "Uang muka", "K46", ANGKA, JELAS),
  POKOK(DATA_KENDARAAN, "Pokok Piutang Sewa Beli", "K47", ANGKA, AMBIGU),
  BUNGA(DATA_KENDARAAN, "Bunga Piutang Sewa Beli", "K48", ANGKA, AMBIGU),
  ADMINISTRASI(DATA_KENDARAAN, "Administrasi", "K49", ANGKA, AMBIGU),
  JANGKA_WAKTU(DATA_KENDARAAN, "Jangka waktu", "J51", ANGKA, JELAS),
  UANG_SEWA(DATA_KENDARAAN, "Uang sewa / bulan", "K52", ANGKA, AMBIGU),

  PENJAMIN_NAMA(DATA_PENDUKUNG, "Penjamin", "J56", TEKS, MANUAL),
  PENJAMIN_PASANGAN(DATA_PENDUKUNG, "Suami/istri penjamin", "P56", TEKS, MANUAL),
  PENJAMIN_ALAMAT(DATA_PENDUKUNG, "Alamat penjamin", "X56", TEKS, MANUAL),
  PENJAMIN_NIK(DATA_PENDUKUNG, "KTP penjamin", "J57", TEKS, MANUAL),
  PENJAMIN_TTL(DATA_PENDUKUNG, "TTL penjamin", "J58", TEKS, MANUAL),
  PENJAMIN_TELEPON(DATA_PENDUKUNG, "HP penjamin", "X59", TEKS, MANUAL),
  ADM(DATA_PENDUKUNG, "Adm", "J60", TEKS, AMBIGU);

  public static final String SHEET = "Inputan";

  private static final Map<String, SuratPkField> PER_KODE =
      Arrays.stream(values()).collect(Collectors.toUnmodifiableMap(Enum::name, Function.identity()));

  private final SuratPkBagian bagian;
  private final String label;
  private final String sel;
  private final SuratPkTipe tipe;
  private final SuratPkJenis jenis;
  private final SuratPkAturanRumus aturanRumus;

  SuratPkField(
      SuratPkBagian bagian, String label, String sel, SuratPkTipe tipe, SuratPkJenis jenis) {
    this(bagian, label, sel, tipe, jenis, TOLAK);
  }

  SuratPkField(
      SuratPkBagian bagian,
      String label,
      String sel,
      SuratPkTipe tipe,
      SuratPkJenis jenis,
      SuratPkAturanRumus aturanRumus) {
    this.bagian = bagian;
    this.label = label;
    this.sel = sel;
    this.tipe = tipe;
    this.jenis = jenis;
    this.aturanRumus = aturanRumus;
  }

  public static Optional<SuratPkField> dariKode(String kode) {
    return kode == null ? Optional.empty() : Optional.ofNullable(PER_KODE.get(kode));
  }

  public static List<SuratPkField> perBagian(SuratPkBagian bagian) {
    return Arrays.stream(values()).filter(f -> f.bagian == bagian).toList();
  }

  public String kode() {
    return name();
  }

  public SuratPkBagian bagian() {
    return bagian;
  }

  public String label() {
    return label;
  }

  public String sel() {
    return sel;
  }

  public SuratPkTipe tipe() {
    return tipe;
  }

  public SuratPkJenis jenis() {
    return jenis;
  }

  public SuratPkAturanRumus aturanRumus() {
    return aturanRumus;
  }

  /** Field kendaraan (J32–J44) yang nilainya menempel ke agunan terpilih. */
  public boolean kendaraan() {
    return ordinal() >= BPKB_NAMA.ordinal() && ordinal() <= ISI_SILINDER.ordinal();
  }

  public boolean pasangan() {
    return ordinal() >= PASANGAN_NAMA.ordinal() && ordinal() <= PASANGAN_PEKERJAAN.ordinal();
  }

  public boolean penjamin() {
    return ordinal() >= PENJAMIN_NAMA.ordinal() && ordinal() <= PENJAMIN_TELEPON.ordinal();
  }

  /** Field yang boleh disalin dari Surat PK lain milik nasabah yang sama. */
  public boolean bisaDisalin() {
    return pasangan() || this == JUMLAH_TANGGUNGAN;
  }

  /** Field opsional tidak dihitung dalam kelengkapan. */
  public boolean opsional(boolean nasabahKawin) {
    return penjamin() || (pasangan() && !nasabahKawin);
  }

  /** J8 dibaca banyak rumus tanggal, jadi tidak boleh dikosongkan. */
  public boolean wajib() {
    return this == TANGGAL;
  }

  /** Nilai asli mengikuti tanggal sistem, yang bergeser setiap hari. */
  public boolean ikutHari() {
    return this == TANGGAL || this == HARI_TANGGAL;
  }
}
