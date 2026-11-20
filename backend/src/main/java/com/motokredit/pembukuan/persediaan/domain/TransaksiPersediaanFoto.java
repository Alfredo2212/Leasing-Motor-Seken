package com.motokredit.pembukuan.persediaan.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "transaksi_persediaan_foto")
public class TransaksiPersediaanFoto {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "persediaan_id", nullable = false)
  private Long persediaanId;

  @Column(name = "file_path", nullable = false, length = 512)
  private String filePath;

  @Column(name = "original_filename")
  private String originalFilename;

  @Column(name = "urutan", nullable = false)
  private int urutan;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  public Long getId() {
    return id;
  }

  public Long getPersediaanId() {
    return persediaanId;
  }

  public void setPersediaanId(Long persediaanId) {
    this.persediaanId = persediaanId;
  }

  public String getFilePath() {
    return filePath;
  }

  public void setFilePath(String filePath) {
    this.filePath = filePath;
  }

  public String getOriginalFilename() {
    return originalFilename;
  }

  public void setOriginalFilename(String originalFilename) {
    this.originalFilename = originalFilename;
  }

  public int getUrutan() {
    return urutan;
  }

  public void setUrutan(int urutan) {
    this.urutan = urutan;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}
