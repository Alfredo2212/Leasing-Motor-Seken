package com.motokredit.collector.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "collector_feedback")
public class CollectorFeedback {

  public static final String TELEPON = "TELEPON";
  public static final String KUNJUNGAN = "KUNJUNGAN";
  public static final String SP = "SP";

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "edge_feedback_id", nullable = false, unique = true)
  private long edgeFeedbackId;

  @Column(nullable = false, length = 16)
  private String cif;

  @Column(name = "debitur_id")
  private Long debiturId;

  @Column(name = "debtor_nama", nullable = false, length = 255)
  private String debtorNama;

  @Column(nullable = false, length = 16)
  private String jenis;

  @Column(nullable = false, length = 500)
  private String keterangan;

  @Column(name = "foto_path", length = 512)
  private String fotoPath;

  @Column(name = "submitted_at", nullable = false)
  private Instant submittedAt;

  @Column(name = "submitter_user_id", nullable = false)
  private long submitterUserId;

  @Column(name = "submitter_name", nullable = false, length = 160)
  private String submitterName;

  @Column(name = "pulled_at", nullable = false)
  private Instant pulledAt = Instant.now();

  public Long getId() {
    return id;
  }

  public long getEdgeFeedbackId() {
    return edgeFeedbackId;
  }

  public void setEdgeFeedbackId(long edgeFeedbackId) {
    this.edgeFeedbackId = edgeFeedbackId;
  }

  public String getCif() {
    return cif;
  }

  public void setCif(String cif) {
    this.cif = cif;
  }

  public Long getDebiturId() {
    return debiturId;
  }

  public void setDebiturId(Long debiturId) {
    this.debiturId = debiturId;
  }

  public String getDebtorNama() {
    return debtorNama;
  }

  public void setDebtorNama(String debtorNama) {
    this.debtorNama = debtorNama;
  }

  public String getJenis() {
    return jenis;
  }

  public void setJenis(String jenis) {
    this.jenis = jenis;
  }

  public String getKeterangan() {
    return keterangan;
  }

  public void setKeterangan(String keterangan) {
    this.keterangan = keterangan;
  }

  public String getFotoPath() {
    return fotoPath;
  }

  public void setFotoPath(String fotoPath) {
    this.fotoPath = fotoPath;
  }

  public Instant getSubmittedAt() {
    return submittedAt;
  }

  public void setSubmittedAt(Instant submittedAt) {
    this.submittedAt = submittedAt;
  }

  public long getSubmitterUserId() {
    return submitterUserId;
  }

  public void setSubmitterUserId(long submitterUserId) {
    this.submitterUserId = submitterUserId;
  }

  public String getSubmitterName() {
    return submitterName;
  }

  public void setSubmitterName(String submitterName) {
    this.submitterName = submitterName;
  }

  public Instant getPulledAt() {
    return pulledAt;
  }

  public void setPulledAt(Instant pulledAt) {
    this.pulledAt = pulledAt;
  }
}
