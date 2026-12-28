package com.motokredit.scoring.domain;

import com.motokredit.scoring.model.ScoringHasil;
import com.motokredit.scoring.model.ScoringInput;
import com.motokredit.scoring.model.ScoringParameterData;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Satu scoring kredit (input manual, tanpa tautan Debitur/Kontrak/Agunan). Nomor terbit saat draft
 * dibuat; celah nomor dari draft yang dihapus diterima.
 */
@Entity
@Table(name = "scoring_kredit")
public class ScoringKredit {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "nomor_scoring", nullable = false, length = 32)
  private String nomorScoring;

  @Column(name = "nomor_tahun", nullable = false)
  private int nomorTahun;

  @Column(name = "nomor_urut", nullable = false)
  private int nomorUrut;

  @Column(nullable = false, length = 16)
  private String status = ScoringStatus.DRAFT;

  @Column(name = "nama_pemohon", nullable = false, length = 160)
  private String namaPemohon;

  @Column(name = "nominal_permohonan", precision = 18, scale = 2)
  private BigDecimal nominalPermohonan;

  @Column(name = "total_skor", precision = 5, scale = 2)
  private BigDecimal totalSkor;

  @Column(length = 32)
  private String kesimpulan;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "input", nullable = false, columnDefinition = "jsonb")
  private ScoringInput input;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "parameter_snapshot", nullable = false, columnDefinition = "jsonb")
  private ScoringParameterData parameterSnapshot;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "hasil", nullable = false, columnDefinition = "jsonb")
  private ScoringHasil hasil;

  @Column(name = "kode_cabang", length = 3)
  private String kodeCabang;

  @Column(name = "created_by_user_id")
  private Long createdByUserId;

  @Column(name = "finalized_at")
  private Instant finalizedAt;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  protected ScoringKredit() {}

  public ScoringKredit(
      String nomorScoring,
      int nomorTahun,
      int nomorUrut,
      ScoringParameterData parameterSnapshot,
      String kodeCabang,
      Long createdByUserId) {
    this.nomorScoring = nomorScoring;
    this.nomorTahun = nomorTahun;
    this.nomorUrut = nomorUrut;
    this.parameterSnapshot = parameterSnapshot;
    this.kodeCabang = kodeCabang;
    this.createdByUserId = createdByUserId;
  }

  public Long getId() {
    return id;
  }

  public String getNomorScoring() {
    return nomorScoring;
  }

  public int getNomorTahun() {
    return nomorTahun;
  }

  public int getNomorUrut() {
    return nomorUrut;
  }

  public String getStatus() {
    return status;
  }

  public void setStatus(String status) {
    this.status = status;
  }

  public boolean isFinal() {
    return ScoringStatus.FINAL.equals(status);
  }

  public String getNamaPemohon() {
    return namaPemohon;
  }

  public void setNamaPemohon(String namaPemohon) {
    this.namaPemohon = namaPemohon;
  }

  public BigDecimal getNominalPermohonan() {
    return nominalPermohonan;
  }

  public void setNominalPermohonan(BigDecimal nominalPermohonan) {
    this.nominalPermohonan = nominalPermohonan;
  }

  public BigDecimal getTotalSkor() {
    return totalSkor;
  }

  public void setTotalSkor(BigDecimal totalSkor) {
    this.totalSkor = totalSkor;
  }

  public String getKesimpulan() {
    return kesimpulan;
  }

  public void setKesimpulan(String kesimpulan) {
    this.kesimpulan = kesimpulan;
  }

  public ScoringInput getInput() {
    return input;
  }

  public void setInput(ScoringInput input) {
    this.input = input;
  }

  public ScoringParameterData getParameterSnapshot() {
    return parameterSnapshot;
  }

  public ScoringHasil getHasil() {
    return hasil;
  }

  public void setHasil(ScoringHasil hasil) {
    this.hasil = hasil;
  }

  public String getKodeCabang() {
    return kodeCabang;
  }

  public Long getCreatedByUserId() {
    return createdByUserId;
  }

  public Instant getFinalizedAt() {
    return finalizedAt;
  }

  public void setFinalizedAt(Instant finalizedAt) {
    this.finalizedAt = finalizedAt;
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
