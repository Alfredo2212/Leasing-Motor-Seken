package com.motokredit.loan.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "loan_contracts")
public class LoanContract {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "no_referensi_internal", nullable = false, unique = true, length = 32)
  private String noReferensiInternal;

  @Column(name = "debtor_id", nullable = false)
  private Long debtorId;

  @Column(name = "product_id")
  private Long productId;

  @Column(nullable = false, length = 40)
  private String status = LoanContractStatus.DRAFT_INPUT;

  @Column(name = "metode_bunga", nullable = false, length = 16)
  private String metodeBunga = "FLAT";

  @Column(name = "tujuan_penggunaan", length = 255)
  private String tujuanPenggunaan;

  @Column(name = "harga_kendaraan", precision = 18, scale = 2)
  private BigDecimal hargaKendaraan;

  @Column(name = "uang_muka", precision = 18, scale = 2)
  private BigDecimal uangMuka;

  @Column(precision = 18, scale = 2)
  private BigDecimal plafon;

  @Column(name = "tenor_bulan")
  private Integer tenorBulan;

  @Column(name = "suku_bunga_flat", precision = 8, scale = 4)
  private BigDecimal sukuBungaFlat;

  @Column(name = "tanggal_pengajuan")
  private LocalDate tanggalPengajuan;

  @Column(name = "target_pencairan")
  private LocalDate targetPencairan;

  @Column(name = "tanggal_mulai")
  private LocalDate tanggalMulai;

  @Column(length = 500)
  private String keterangan;

  /** Format UI: "{Nama} {Aksi} {teks}" — putusan terakhir (Revisi/Tolak). */
  @Column(name = "last_otor_keterangan", length = 1000)
  private String lastOtorKeterangan;

  @Column(name = "nomor_kontrak", unique = true, length = 64)
  private String nomorKontrak;

  @Column(name = "nomor_rekening_kredit", unique = true, length = 64)
  private String nomorRekeningKredit;

  /** Cabang kontrak = home pengaju saat Setuju (Cabang §13.8 / PHASE 12.2). */
  @Column(name = "kode_cabang", length = 3)
  private String kodeCabang;

  /** KOL kontrak — di-set 1 saat Setuju; update di EOD (Module 4B). */
  @Column(name = "kol_saat_ini")
  private Short kolSaatIni;

  /**
   * KOL CIF — MAX(kol_saat_ini) antar kontrak ACTIVE dengan debtor_id yang sama.
   * Di-update tiap EOD setelah KOL rekening; dipakai keputusan operasional/laporan.
   */
  @Column(name = "kol_cif")
  private Short kolCif;

  /** Saldo pencadangan yang sudah dibukukan — update tiap jurnal PPKA. */
  @Column(name = "saldo_ppka_tercatat", precision = 18, scale = 2)
  private BigDecimal saldoPpkaTercatat;

  /** Home pembuat draft (Cabang §19.9). */
  @Column(name = "created_by_user_id")
  private Long createdByUserId;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  public Long getId() {
    return id;
  }

  public String getNoReferensiInternal() {
    return noReferensiInternal;
  }

  public void setNoReferensiInternal(String noReferensiInternal) {
    this.noReferensiInternal = noReferensiInternal;
  }

  public Long getDebtorId() {
    return debtorId;
  }

  public void setDebtorId(Long debtorId) {
    this.debtorId = debtorId;
  }

  public Long getProductId() {
    return productId;
  }

  public void setProductId(Long productId) {
    this.productId = productId;
  }

  public String getStatus() {
    return status;
  }

  public void setStatus(String status) {
    this.status = status;
  }

  public String getMetodeBunga() {
    return metodeBunga;
  }

  public void setMetodeBunga(String metodeBunga) {
    this.metodeBunga = metodeBunga;
  }

  public String getTujuanPenggunaan() {
    return tujuanPenggunaan;
  }

  public void setTujuanPenggunaan(String tujuanPenggunaan) {
    this.tujuanPenggunaan = tujuanPenggunaan;
  }

  public BigDecimal getHargaKendaraan() {
    return hargaKendaraan;
  }

  public void setHargaKendaraan(BigDecimal hargaKendaraan) {
    this.hargaKendaraan = hargaKendaraan;
  }

  public BigDecimal getUangMuka() {
    return uangMuka;
  }

  public void setUangMuka(BigDecimal uangMuka) {
    this.uangMuka = uangMuka;
  }

  public BigDecimal getPlafon() {
    return plafon;
  }

  public void setPlafon(BigDecimal plafon) {
    this.plafon = plafon;
  }

  public Integer getTenorBulan() {
    return tenorBulan;
  }

  public void setTenorBulan(Integer tenorBulan) {
    this.tenorBulan = tenorBulan;
  }

  public BigDecimal getSukuBungaFlat() {
    return sukuBungaFlat;
  }

  public void setSukuBungaFlat(BigDecimal sukuBungaFlat) {
    this.sukuBungaFlat = sukuBungaFlat;
  }

  public LocalDate getTanggalPengajuan() {
    return tanggalPengajuan;
  }

  public void setTanggalPengajuan(LocalDate tanggalPengajuan) {
    this.tanggalPengajuan = tanggalPengajuan;
  }

  public LocalDate getTargetPencairan() {
    return targetPencairan;
  }

  public void setTargetPencairan(LocalDate targetPencairan) {
    this.targetPencairan = targetPencairan;
  }

  public LocalDate getTanggalMulai() {
    return tanggalMulai;
  }

  public void setTanggalMulai(LocalDate tanggalMulai) {
    this.tanggalMulai = tanggalMulai;
  }

  public String getKeterangan() {
    return keterangan;
  }

  public void setKeterangan(String keterangan) {
    this.keterangan = keterangan;
  }

  public String getLastOtorKeterangan() {
    return lastOtorKeterangan;
  }

  public void setLastOtorKeterangan(String lastOtorKeterangan) {
    this.lastOtorKeterangan = lastOtorKeterangan;
  }

  public String getNomorKontrak() {
    return nomorKontrak;
  }

  public void setNomorKontrak(String nomorKontrak) {
    this.nomorKontrak = nomorKontrak;
  }

  public String getNomorRekeningKredit() {
    return nomorRekeningKredit;
  }

  public void setNomorRekeningKredit(String nomorRekeningKredit) {
    this.nomorRekeningKredit = nomorRekeningKredit;
  }

  public String getKodeCabang() {
    return kodeCabang;
  }

  public void setKodeCabang(String kodeCabang) {
    this.kodeCabang = kodeCabang;
  }

  public Short getKolSaatIni() {
    return kolSaatIni;
  }

  public void setKolSaatIni(Short kolSaatIni) {
    this.kolSaatIni = kolSaatIni;
  }

  public Short getKolCif() {
    return kolCif;
  }

  public void setKolCif(Short kolCif) {
    this.kolCif = kolCif;
  }

  public BigDecimal getSaldoPpkaTercatat() {
    return saldoPpkaTercatat;
  }

  public void setSaldoPpkaTercatat(BigDecimal saldoPpkaTercatat) {
    this.saldoPpkaTercatat = saldoPpkaTercatat;
  }

  public Long getCreatedByUserId() {
    return createdByUserId;
  }

  public void setCreatedByUserId(Long createdByUserId) {
    this.createdByUserId = createdByUserId;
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
}
