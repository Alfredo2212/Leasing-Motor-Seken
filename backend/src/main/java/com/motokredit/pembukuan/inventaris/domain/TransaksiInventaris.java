package com.motokredit.pembukuan.inventaris.domain;

import com.motokredit.pembukuan.amor.TransaksiAmorStatuses;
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
@Table(name = "transaksi_inventaris")
public class TransaksiInventaris {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  /** Diisi setelah otorisasi + Pair 1 jurnal sukses (INV00001…). */
  @Column(name = "nomor_inventaris", length = 16)
  private String nomorInventaris;

  @Column(nullable = false, length = 24)
  private String jenis;

  @Column(name = "user_transaksi_id", nullable = false)
  private Long userTransaksiId;

  @Column(nullable = false, length = 1000)
  private String keterangan;

  @Column(nullable = false, precision = 18, scale = 2)
  private BigDecimal nominal;

  @Column(name = "jangka_waktu_bulan", nullable = false)
  private int jangkaWaktuBulan;

  @Column(name = "amor_mulai", nullable = false, length = 32)
  private String amorMulai;

  @Column(name = "tanggal_set", nullable = false)
  private LocalDate tanggalSet;

  @Column(nullable = false, length = 24)
  private String status = TransaksiAmorStatuses.MENUNGGU_OTOR;

  @Column(name = "coa_pair1_debet_id", nullable = false)
  private Long coaPair1DebetId;

  @Column(name = "coa_pair1_kredit_id", nullable = false)
  private Long coaPair1KreditId;

  @Column(name = "coa_pair2_debet_id", nullable = false)
  private Long coaPair2DebetId;

  /** Pair 2 Kredit — leaf bebas (tidak wajib = Pair 1 Debet). */
  @Column(name = "coa_pair2_kredit_id", nullable = false)
  private Long coaPair2KreditId;

  /** Induk Master Pembukuan saat transaksi dibuat (snapshot). */
  @Column(name = "master_parent_coa_id", nullable = false)
  private Long masterParentCoaId;

  @Column(name = "otorisasi_request_id")
  private Long otorisasiRequestId;

  @Column(name = "pair1_journal_entry_id")
  private Long pair1JournalEntryId;

  /** Alasan penyelesaian (jurnal settle); create keterangan tetap di {@link #keterangan}. */
  @Column(name = "keterangan_penyelesaian", length = 1000)
  private String keteranganPenyelesaian;

  @Column(name = "tanggal_penyelesaian")
  private LocalDate tanggalPenyelesaian;

  @Column(name = "settle_pair2_journal_entry_id")
  private Long settlePair2JournalEntryId;

  @Column(name = "settle_special_journal_entry_id")
  private Long settleSpecialJournalEntryId;

  /** User yang menyelesaikan; null pada data lama sebelum jejak reverse. */
  @Column(name = "user_penyelesaian_id")
  private Long userPenyelesaianId;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  public Long getId() {
    return id;
  }

  public String getNomorInventaris() {
    return nomorInventaris;
  }

  public void setNomorInventaris(String nomorInventaris) {
    this.nomorInventaris = nomorInventaris;
  }

  public String getJenis() {
    return jenis;
  }

  public void setJenis(String jenis) {
    this.jenis = jenis;
  }

  public Long getUserTransaksiId() {
    return userTransaksiId;
  }

  public void setUserTransaksiId(Long userTransaksiId) {
    this.userTransaksiId = userTransaksiId;
  }

  public String getKeterangan() {
    return keterangan;
  }

  public void setKeterangan(String keterangan) {
    this.keterangan = keterangan;
  }

  public BigDecimal getNominal() {
    return nominal;
  }

  public void setNominal(BigDecimal nominal) {
    this.nominal = nominal;
  }

  public int getJangkaWaktuBulan() {
    return jangkaWaktuBulan;
  }

  public void setJangkaWaktuBulan(int jangkaWaktuBulan) {
    this.jangkaWaktuBulan = jangkaWaktuBulan;
  }

  public String getAmorMulai() {
    return amorMulai;
  }

  public void setAmorMulai(String amorMulai) {
    this.amorMulai = amorMulai;
  }

  public LocalDate getTanggalSet() {
    return tanggalSet;
  }

  public void setTanggalSet(LocalDate tanggalSet) {
    this.tanggalSet = tanggalSet;
  }

  public String getStatus() {
    return status;
  }

  public void setStatus(String status) {
    this.status = status;
  }

  public Long getCoaPair1DebetId() {
    return coaPair1DebetId;
  }

  public void setCoaPair1DebetId(Long coaPair1DebetId) {
    this.coaPair1DebetId = coaPair1DebetId;
  }

  public Long getCoaPair1KreditId() {
    return coaPair1KreditId;
  }

  public void setCoaPair1KreditId(Long coaPair1KreditId) {
    this.coaPair1KreditId = coaPair1KreditId;
  }

  public Long getCoaPair2DebetId() {
    return coaPair2DebetId;
  }

  public void setCoaPair2DebetId(Long coaPair2DebetId) {
    this.coaPair2DebetId = coaPair2DebetId;
  }

  public Long getCoaPair2KreditId() {
    return coaPair2KreditId;
  }

  public void setCoaPair2KreditId(Long coaPair2KreditId) {
    this.coaPair2KreditId = coaPair2KreditId;
  }

  public Long getMasterParentCoaId() {
    return masterParentCoaId;
  }

  public void setMasterParentCoaId(Long masterParentCoaId) {
    this.masterParentCoaId = masterParentCoaId;
  }

  public Long getOtorisasiRequestId() {
    return otorisasiRequestId;
  }

  public void setOtorisasiRequestId(Long otorisasiRequestId) {
    this.otorisasiRequestId = otorisasiRequestId;
  }

  public Long getPair1JournalEntryId() {
    return pair1JournalEntryId;
  }

  public void setPair1JournalEntryId(Long pair1JournalEntryId) {
    this.pair1JournalEntryId = pair1JournalEntryId;
  }

  public String getKeteranganPenyelesaian() {
    return keteranganPenyelesaian;
  }

  public void setKeteranganPenyelesaian(String keteranganPenyelesaian) {
    this.keteranganPenyelesaian = keteranganPenyelesaian;
  }

  public LocalDate getTanggalPenyelesaian() {
    return tanggalPenyelesaian;
  }

  public void setTanggalPenyelesaian(LocalDate tanggalPenyelesaian) {
    this.tanggalPenyelesaian = tanggalPenyelesaian;
  }

  public Long getSettlePair2JournalEntryId() {
    return settlePair2JournalEntryId;
  }

  public void setSettlePair2JournalEntryId(Long settlePair2JournalEntryId) {
    this.settlePair2JournalEntryId = settlePair2JournalEntryId;
  }

  public Long getSettleSpecialJournalEntryId() {
    return settleSpecialJournalEntryId;
  }

  public void setSettleSpecialJournalEntryId(Long settleSpecialJournalEntryId) {
    this.settleSpecialJournalEntryId = settleSpecialJournalEntryId;
  }

  public Long getUserPenyelesaianId() {
    return userPenyelesaianId;
  }

  public void setUserPenyelesaianId(Long userPenyelesaianId) {
    this.userPenyelesaianId = userPenyelesaianId;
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
