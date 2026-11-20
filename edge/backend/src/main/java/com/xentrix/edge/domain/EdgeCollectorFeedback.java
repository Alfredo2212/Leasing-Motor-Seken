package com.xentrix.edge.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "edge_collector_feedback")
public class EdgeCollectorFeedback {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, length = 16)
  private String cif;

  @Column(nullable = false, length = 16)
  private String jenis;

  @Column(nullable = false, length = 500)
  private String keterangan;

  @Column
  private byte[] foto;

  @Column(name = "submitted_at", nullable = false)
  private Instant submittedAt = Instant.now();

  @Column(name = "submitter_user_id", nullable = false)
  private long submitterUserId;

  @Column(name = "submitter_name", nullable = false, length = 160)
  private String submitterName;

  @Column(nullable = false)
  private boolean synced;

  public Long getId() {
    return id;
  }

  public String getCif() {
    return cif;
  }

  public void setCif(String cif) {
    this.cif = cif;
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

  public byte[] getFoto() {
    return foto;
  }

  public void setFoto(byte[] foto) {
    this.foto = foto;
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

  public boolean isSynced() {
    return synced;
  }

  public void setSynced(boolean synced) {
    this.synced = synced;
  }
}
