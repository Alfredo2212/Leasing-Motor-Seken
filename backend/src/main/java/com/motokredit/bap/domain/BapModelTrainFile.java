package com.motokredit.bap.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "bap_model_train_file")
public class BapModelTrainFile {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "folder_id", nullable = false)
  private Long folderId;

  @Column(name = "original_name", nullable = false, length = 255)
  private String originalName;

  @Column(nullable = false, length = 64)
  private String sha256;

  @Column(name = "size_bytes", nullable = false)
  private long sizeBytes;

  @Column(name = "relative_path", nullable = false, length = 512)
  private String relativePath;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  protected BapModelTrainFile() {}

  public BapModelTrainFile(
      Long folderId, String originalName, String sha256, long sizeBytes, String relativePath) {
    this.folderId = folderId;
    this.originalName = originalName;
    this.sha256 = sha256;
    this.sizeBytes = sizeBytes;
    this.relativePath = relativePath;
  }

  public Long getId() {
    return id;
  }

  public Long getFolderId() {
    return folderId;
  }

  public String getOriginalName() {
    return originalName;
  }

  public String getRelativePath() {
    return relativePath;
  }
}
