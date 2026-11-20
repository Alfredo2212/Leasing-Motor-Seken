package com.motokredit.bap.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
    name = "bap_record_files",
    uniqueConstraints =
        @UniqueConstraint(
            name = "uq_bap_record_files_edge",
            columnNames = {"bap_id", "edge_file_id"}))
public class BapRecordFile {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "bap_id", nullable = false)
  private BapRecord bap;

  @Column(name = "edge_file_id", nullable = false)
  private Long edgeFileId;

  @Column(name = "original_name", nullable = false, length = 255)
  private String originalName;

  @Column(nullable = false, length = 64)
  private String sha256;

  @Column(name = "size_bytes", nullable = false)
  private long sizeBytes;

  @Column(name = "relative_path", nullable = false, length = 512)
  private String relativePath;

  protected BapRecordFile() {}

  public BapRecordFile(
      BapRecord bap,
      Long edgeFileId,
      String originalName,
      String sha256,
      long sizeBytes,
      String relativePath) {
    this.bap = bap;
    this.edgeFileId = edgeFileId;
    this.originalName = originalName;
    this.sha256 = sha256;
    this.sizeBytes = sizeBytes;
    this.relativePath = relativePath;
  }

  public Long getEdgeFileId() {
    return edgeFileId;
  }

  public String getOriginalName() {
    return originalName;
  }

  public long getSizeBytes() {
    return sizeBytes;
  }

  public String getSha256() {
    return sha256;
  }

  public String getRelativePath() {
    return relativePath;
  }
}
