package com.motokredit.agunan.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "agunan_foto")
public class AgunanFoto {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "agunan_id", nullable = false)
  private Long agunanId;

  @Column(name = "file_path", nullable = false, length = 512)
  private String filePath;

  @Column(name = "original_filename", length = 255)
  private String originalFilename;

  @Column(nullable = false)
  private int urutan = 0;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  public Long getId() {
    return id;
  }

  public Long getAgunanId() {
    return agunanId;
  }

  public void setAgunanId(Long agunanId) {
    this.agunanId = agunanId;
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
