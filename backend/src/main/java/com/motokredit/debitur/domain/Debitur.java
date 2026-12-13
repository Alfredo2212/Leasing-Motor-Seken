package com.motokredit.debitur.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Entity kanonik Nasabah (label UI). Module 3 FK: {@code loan_contracts.debtor_id → debitur.id}.
 * Jangan buat tabel {@code nasabah} paralel.
 */
@Entity
@Table(name = "debitur")
public class Debitur {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, unique = true, length = 5)
  private String cif;

  @Column(name = "jenis_nasabah", nullable = false, length = 16)
  private String jenisNasabah = "PERORANGAN";

  @Column(nullable = false, unique = true, length = 16)
  private String nik;

  @Column(name = "nomor_kk", length = 16)
  private String nomorKk;

  @Column(name = "nama_lengkap", nullable = false, length = 255)
  private String namaLengkap;

  @Column(name = "nama_panggilan", length = 128)
  private String namaPanggilan;

  @Column(name = "tempat_lahir", length = 128)
  private String tempatLahir;

  @Column(name = "tanggal_lahir")
  private LocalDate tanggalLahir;

  @Column(name = "jenis_kelamin", length = 16)
  private String jenisKelamin;

  @Column(name = "status_perkawinan", length = 32)
  private String statusPerkawinan;

  @Column(length = 8)
  private String kewarganegaraan;

  @Column(name = "nama_gadis_ibu_kandung", length = 255)
  private String namaGadisIbuKandung;

  @Column(length = 32)
  private String agama;

  @Column(name = "pendidikan_terakhir", length = 64)
  private String pendidikanTerakhir;

  @Column(name = "npwp_pribadi", length = 20)
  private String npwpPribadi;

  @Column(length = 255)
  private String email;

  @Column(name = "nomor_handphone", length = 32)
  private String nomorHandphone;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "ktp_provinsi_id")
  private Wilayah ktpProvinsi;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "ktp_kabkota_id")
  private Wilayah ktpKabkota;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "ktp_kecamatan_id")
  private Wilayah ktpKecamatan;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "ktp_kelurahan_id")
  private Wilayah ktpKelurahan;

  @Column(name = "ktp_kode_pos", length = 10)
  private String ktpKodePos;

  @Column(name = "ktp_rt", length = 4)
  private String ktpRt;

  @Column(name = "ktp_rw", length = 4)
  private String ktpRw;

  @Column(name = "ktp_alamat_lengkap")
  private String ktpAlamatLengkap;

  @Column(name = "domisili_berbeda_ktp", nullable = false)
  private boolean domisiliBerbedaKtp;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "dom_provinsi_id")
  private Wilayah domProvinsi;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "dom_kabkota_id")
  private Wilayah domKabkota;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "dom_kecamatan_id")
  private Wilayah domKecamatan;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "dom_kelurahan_id")
  private Wilayah domKelurahan;

  @Column(name = "dom_kode_pos", length = 10)
  private String domKodePos;

  @Column(name = "dom_rt", length = 4)
  private String domRt;

  @Column(name = "dom_rw", length = 4)
  private String domRw;

  @Column(name = "dom_alamat_lengkap")
  private String domAlamatLengkap;

  @Column(name = "status_kepemilikan_rumah", length = 64)
  private String statusKepemilikanRumah;

  @Column(name = "lama_tinggal_tahun")
  private Integer lamaTinggalTahun;

  @Column(name = "lama_tinggal_bulan")
  private Integer lamaTinggalBulan;

  @Column(name = "telepon_rumah", length = 32)
  private String teleponRumah;

  @Column(name = "status_pekerjaan", length = 64)
  private String statusPekerjaan;

  @Column(name = "nama_perusahaan", length = 255)
  private String namaPerusahaan;

  @Column(name = "bidang_usaha", length = 128)
  private String bidangUsaha;

  @Column(length = 64)
  private String jabatan;

  @Column(name = "tanggal_masuk_kerja")
  private LocalDate tanggalMasukKerja;

  @Column(name = "status_kepegawaian", length = 32)
  private String statusKepegawaian;

  @Column(name = "telepon_kantor", length = 32)
  private String teleponKantor;

  @Column(name = "npwp_perusahaan", length = 20)
  private String npwpPerusahaan;

  @Column(name = "alamat_kantor")
  private String alamatKantor;

  @Column(name = "penghasilan_pokok", precision = 18, scale = 2)
  private BigDecimal penghasilanPokok;

  @Column(name = "tunjangan_tetap", precision = 18, scale = 2)
  private BigDecimal tunjanganTetap;

  @Column(name = "tunjangan_tidak_tetap", precision = 18, scale = 2)
  private BigDecimal tunjanganTidakTetap;

  @Column(name = "penghasilan_lainnya", precision = 18, scale = 2)
  private BigDecimal penghasilanLainnya;

  @Column(name = "biaya_rumah_tangga", precision = 18, scale = 2)
  private BigDecimal biayaRumahTangga;

  @Column(name = "cicilan_kredit_lain", precision = 18, scale = 2)
  private BigDecimal cicilanKreditLain;

  @Column(name = "biaya_pendidikan", precision = 18, scale = 2)
  private BigDecimal biayaPendidikan;

  @Column(name = "biaya_lainnya", precision = 18, scale = 2)
  private BigDecimal biayaLainnya;

  @Column(name = "foto_nasabah_path", length = 512)
  private String fotoNasabahPath;

  @Column(name = "foto_ktp_path", length = 512)
  private String fotoKtpPath;

  @Column(name = "foto_npwp_path", length = 512)
  private String fotoNpwpPath;

  @Column(name = "ktp_lat")
  private Double ktpLat;

  @Column(name = "ktp_lng")
  private Double ktpLng;

  @Column(name = "dom_lat")
  private Double domLat;

  @Column(name = "dom_lng")
  private Double domLng;

  @Column(name = "kantor_lat")
  private Double kantorLat;

  @Column(name = "kantor_lng")
  private Double kantorLng;

  @Column(name = "foto_lokasi_ktp_path", length = 512)
  private String fotoLokasiKtpPath;

  @Column(name = "foto_lokasi_dom_path", length = 512)
  private String fotoLokasiDomPath;

  @Column(name = "foto_lokasi_kantor_path", length = 512)
  private String fotoLokasiKantorPath;

  @Column(nullable = false)
  private boolean aktif = true;

  /** DRAFT = simpan partial wizard; COMPLETE = final. */
  @Column(nullable = false, length = 16)
  private String status = "COMPLETE";

  /** Cabang pembuat CIF = home user saat create. Tidak berubah saat edit. */
  @Column(name = "kode_cabang", nullable = false, length = 3)
  private String kodeCabang = "001";

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  @OneToMany(mappedBy = "debitur", cascade = CascadeType.ALL, orphanRemoval = true)
  @OrderBy("urutan ASC")
  private List<DebiturKontakDarurat> kontakDarurat = new ArrayList<>();

  public Long getId() {
    return id;
  }

  public String getCif() {
    return cif;
  }

  public void setCif(String cif) {
    this.cif = cif;
  }

  public String getJenisNasabah() {
    return jenisNasabah;
  }

  public String getNik() {
    return nik;
  }

  public void setNik(String nik) {
    this.nik = nik;
  }

  public String getNomorKk() {
    return nomorKk;
  }

  public void setNomorKk(String nomorKk) {
    this.nomorKk = nomorKk;
  }

  public String getNamaLengkap() {
    return namaLengkap;
  }

  public void setNamaLengkap(String namaLengkap) {
    this.namaLengkap = namaLengkap;
  }

  public String getNamaPanggilan() {
    return namaPanggilan;
  }

  public void setNamaPanggilan(String namaPanggilan) {
    this.namaPanggilan = namaPanggilan;
  }

  public String getTempatLahir() {
    return tempatLahir;
  }

  public void setTempatLahir(String tempatLahir) {
    this.tempatLahir = tempatLahir;
  }

  public LocalDate getTanggalLahir() {
    return tanggalLahir;
  }

  public void setTanggalLahir(LocalDate tanggalLahir) {
    this.tanggalLahir = tanggalLahir;
  }

  public String getJenisKelamin() {
    return jenisKelamin;
  }

  public void setJenisKelamin(String jenisKelamin) {
    this.jenisKelamin = jenisKelamin;
  }

  public String getStatusPerkawinan() {
    return statusPerkawinan;
  }

  public void setStatusPerkawinan(String statusPerkawinan) {
    this.statusPerkawinan = statusPerkawinan;
  }

  public String getKewarganegaraan() {
    return kewarganegaraan;
  }

  public void setKewarganegaraan(String kewarganegaraan) {
    this.kewarganegaraan = kewarganegaraan;
  }

  public String getNamaGadisIbuKandung() {
    return namaGadisIbuKandung;
  }

  public void setNamaGadisIbuKandung(String namaGadisIbuKandung) {
    this.namaGadisIbuKandung = namaGadisIbuKandung;
  }

  public String getAgama() {
    return agama;
  }

  public void setAgama(String agama) {
    this.agama = agama;
  }

  public String getPendidikanTerakhir() {
    return pendidikanTerakhir;
  }

  public void setPendidikanTerakhir(String pendidikanTerakhir) {
    this.pendidikanTerakhir = pendidikanTerakhir;
  }

  public String getNpwpPribadi() {
    return npwpPribadi;
  }

  public void setNpwpPribadi(String npwpPribadi) {
    this.npwpPribadi = npwpPribadi;
  }

  public String getEmail() {
    return email;
  }

  public void setEmail(String email) {
    this.email = email;
  }

  public String getNomorHandphone() {
    return nomorHandphone;
  }

  public void setNomorHandphone(String nomorHandphone) {
    this.nomorHandphone = nomorHandphone;
  }

  public Wilayah getKtpProvinsi() {
    return ktpProvinsi;
  }

  public void setKtpProvinsi(Wilayah ktpProvinsi) {
    this.ktpProvinsi = ktpProvinsi;
  }

  public Wilayah getKtpKabkota() {
    return ktpKabkota;
  }

  public void setKtpKabkota(Wilayah ktpKabkota) {
    this.ktpKabkota = ktpKabkota;
  }

  public Wilayah getKtpKecamatan() {
    return ktpKecamatan;
  }

  public void setKtpKecamatan(Wilayah ktpKecamatan) {
    this.ktpKecamatan = ktpKecamatan;
  }

  public Wilayah getKtpKelurahan() {
    return ktpKelurahan;
  }

  public void setKtpKelurahan(Wilayah ktpKelurahan) {
    this.ktpKelurahan = ktpKelurahan;
  }

  public String getKtpKodePos() {
    return ktpKodePos;
  }

  public void setKtpKodePos(String ktpKodePos) {
    this.ktpKodePos = ktpKodePos;
  }

  public String getKtpRt() {
    return ktpRt;
  }

  public void setKtpRt(String ktpRt) {
    this.ktpRt = ktpRt;
  }

  public String getKtpRw() {
    return ktpRw;
  }

  public void setKtpRw(String ktpRw) {
    this.ktpRw = ktpRw;
  }

  public String getKtpAlamatLengkap() {
    return ktpAlamatLengkap;
  }

  public void setKtpAlamatLengkap(String ktpAlamatLengkap) {
    this.ktpAlamatLengkap = ktpAlamatLengkap;
  }

  public boolean isDomisiliBerbedaKtp() {
    return domisiliBerbedaKtp;
  }

  public void setDomisiliBerbedaKtp(boolean domisiliBerbedaKtp) {
    this.domisiliBerbedaKtp = domisiliBerbedaKtp;
  }

  public Wilayah getDomProvinsi() {
    return domProvinsi;
  }

  public void setDomProvinsi(Wilayah domProvinsi) {
    this.domProvinsi = domProvinsi;
  }

  public Wilayah getDomKabkota() {
    return domKabkota;
  }

  public void setDomKabkota(Wilayah domKabkota) {
    this.domKabkota = domKabkota;
  }

  public Wilayah getDomKecamatan() {
    return domKecamatan;
  }

  public void setDomKecamatan(Wilayah domKecamatan) {
    this.domKecamatan = domKecamatan;
  }

  public Wilayah getDomKelurahan() {
    return domKelurahan;
  }

  public void setDomKelurahan(Wilayah domKelurahan) {
    this.domKelurahan = domKelurahan;
  }

  public String getDomKodePos() {
    return domKodePos;
  }

  public void setDomKodePos(String domKodePos) {
    this.domKodePos = domKodePos;
  }

  public String getDomRt() {
    return domRt;
  }

  public void setDomRt(String domRt) {
    this.domRt = domRt;
  }

  public String getDomRw() {
    return domRw;
  }

  public void setDomRw(String domRw) {
    this.domRw = domRw;
  }

  public String getDomAlamatLengkap() {
    return domAlamatLengkap;
  }

  public void setDomAlamatLengkap(String domAlamatLengkap) {
    this.domAlamatLengkap = domAlamatLengkap;
  }

  public String getStatusKepemilikanRumah() {
    return statusKepemilikanRumah;
  }

  public void setStatusKepemilikanRumah(String statusKepemilikanRumah) {
    this.statusKepemilikanRumah = statusKepemilikanRumah;
  }

  public Integer getLamaTinggalTahun() {
    return lamaTinggalTahun;
  }

  public void setLamaTinggalTahun(Integer lamaTinggalTahun) {
    this.lamaTinggalTahun = lamaTinggalTahun;
  }

  public Integer getLamaTinggalBulan() {
    return lamaTinggalBulan;
  }

  public void setLamaTinggalBulan(Integer lamaTinggalBulan) {
    this.lamaTinggalBulan = lamaTinggalBulan;
  }

  public String getTeleponRumah() {
    return teleponRumah;
  }

  public void setTeleponRumah(String teleponRumah) {
    this.teleponRumah = teleponRumah;
  }

  public String getStatusPekerjaan() {
    return statusPekerjaan;
  }

  public void setStatusPekerjaan(String statusPekerjaan) {
    this.statusPekerjaan = statusPekerjaan;
  }

  public String getNamaPerusahaan() {
    return namaPerusahaan;
  }

  public void setNamaPerusahaan(String namaPerusahaan) {
    this.namaPerusahaan = namaPerusahaan;
  }

  public String getBidangUsaha() {
    return bidangUsaha;
  }

  public void setBidangUsaha(String bidangUsaha) {
    this.bidangUsaha = bidangUsaha;
  }

  public String getJabatan() {
    return jabatan;
  }

  public void setJabatan(String jabatan) {
    this.jabatan = jabatan;
  }

  public LocalDate getTanggalMasukKerja() {
    return tanggalMasukKerja;
  }

  public void setTanggalMasukKerja(LocalDate tanggalMasukKerja) {
    this.tanggalMasukKerja = tanggalMasukKerja;
  }

  public String getStatusKepegawaian() {
    return statusKepegawaian;
  }

  public void setStatusKepegawaian(String statusKepegawaian) {
    this.statusKepegawaian = statusKepegawaian;
  }

  public String getTeleponKantor() {
    return teleponKantor;
  }

  public void setTeleponKantor(String teleponKantor) {
    this.teleponKantor = teleponKantor;
  }

  public String getNpwpPerusahaan() {
    return npwpPerusahaan;
  }

  public void setNpwpPerusahaan(String npwpPerusahaan) {
    this.npwpPerusahaan = npwpPerusahaan;
  }

  public String getAlamatKantor() {
    return alamatKantor;
  }

  public void setAlamatKantor(String alamatKantor) {
    this.alamatKantor = alamatKantor;
  }

  public BigDecimal getPenghasilanPokok() {
    return penghasilanPokok;
  }

  public void setPenghasilanPokok(BigDecimal penghasilanPokok) {
    this.penghasilanPokok = penghasilanPokok;
  }

  public BigDecimal getTunjanganTetap() {
    return tunjanganTetap;
  }

  public void setTunjanganTetap(BigDecimal tunjanganTetap) {
    this.tunjanganTetap = tunjanganTetap;
  }

  public BigDecimal getTunjanganTidakTetap() {
    return tunjanganTidakTetap;
  }

  public void setTunjanganTidakTetap(BigDecimal tunjanganTidakTetap) {
    this.tunjanganTidakTetap = tunjanganTidakTetap;
  }

  public BigDecimal getPenghasilanLainnya() {
    return penghasilanLainnya;
  }

  public void setPenghasilanLainnya(BigDecimal penghasilanLainnya) {
    this.penghasilanLainnya = penghasilanLainnya;
  }

  public BigDecimal getBiayaRumahTangga() {
    return biayaRumahTangga;
  }

  public void setBiayaRumahTangga(BigDecimal biayaRumahTangga) {
    this.biayaRumahTangga = biayaRumahTangga;
  }

  public BigDecimal getCicilanKreditLain() {
    return cicilanKreditLain;
  }

  public void setCicilanKreditLain(BigDecimal cicilanKreditLain) {
    this.cicilanKreditLain = cicilanKreditLain;
  }

  public BigDecimal getBiayaPendidikan() {
    return biayaPendidikan;
  }

  public void setBiayaPendidikan(BigDecimal biayaPendidikan) {
    this.biayaPendidikan = biayaPendidikan;
  }

  public BigDecimal getBiayaLainnya() {
    return biayaLainnya;
  }

  public void setBiayaLainnya(BigDecimal biayaLainnya) {
    this.biayaLainnya = biayaLainnya;
  }

  public String getFotoNasabahPath() {
    return fotoNasabahPath;
  }

  public void setFotoNasabahPath(String fotoNasabahPath) {
    this.fotoNasabahPath = fotoNasabahPath;
  }

  public String getFotoKtpPath() {
    return fotoKtpPath;
  }

  public void setFotoKtpPath(String fotoKtpPath) {
    this.fotoKtpPath = fotoKtpPath;
  }

  public String getFotoNpwpPath() {
    return fotoNpwpPath;
  }

  public void setFotoNpwpPath(String fotoNpwpPath) {
    this.fotoNpwpPath = fotoNpwpPath;
  }

  public Double getKtpLat() {
    return ktpLat;
  }

  public void setKtpLat(Double ktpLat) {
    this.ktpLat = ktpLat;
  }

  public Double getKtpLng() {
    return ktpLng;
  }

  public void setKtpLng(Double ktpLng) {
    this.ktpLng = ktpLng;
  }

  public Double getDomLat() {
    return domLat;
  }

  public void setDomLat(Double domLat) {
    this.domLat = domLat;
  }

  public Double getDomLng() {
    return domLng;
  }

  public void setDomLng(Double domLng) {
    this.domLng = domLng;
  }

  public Double getKantorLat() {
    return kantorLat;
  }

  public void setKantorLat(Double kantorLat) {
    this.kantorLat = kantorLat;
  }

  public Double getKantorLng() {
    return kantorLng;
  }

  public void setKantorLng(Double kantorLng) {
    this.kantorLng = kantorLng;
  }

  public String getFotoLokasiKtpPath() {
    return fotoLokasiKtpPath;
  }

  public void setFotoLokasiKtpPath(String fotoLokasiKtpPath) {
    this.fotoLokasiKtpPath = fotoLokasiKtpPath;
  }

  public String getFotoLokasiDomPath() {
    return fotoLokasiDomPath;
  }

  public void setFotoLokasiDomPath(String fotoLokasiDomPath) {
    this.fotoLokasiDomPath = fotoLokasiDomPath;
  }

  public String getFotoLokasiKantorPath() {
    return fotoLokasiKantorPath;
  }

  public void setFotoLokasiKantorPath(String fotoLokasiKantorPath) {
    this.fotoLokasiKantorPath = fotoLokasiKantorPath;
  }

  public boolean isAktif() {
    return aktif;
  }

  public void setAktif(boolean aktif) {
    this.aktif = aktif;
  }

  public String getStatus() {
    return status;
  }

  public void setStatus(String status) {
    this.status = status;
  }

  public String getKodeCabang() {
    return kodeCabang;
  }

  public void setKodeCabang(String kodeCabang) {
    this.kodeCabang = kodeCabang;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public void touchUpdatedAt() {
    this.updatedAt = Instant.now();
  }

  public List<DebiturKontakDarurat> getKontakDarurat() {
    return kontakDarurat;
  }
}
