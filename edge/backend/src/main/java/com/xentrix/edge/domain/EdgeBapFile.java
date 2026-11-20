package com.xentrix.edge.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "edge_bap_files")
public class EdgeBapFile {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "bap_id", nullable = false)
  private EdgeBap bap;

  @Column(name = "original_name", nullable = false, length = 255)
  private String originalName;

  @Column(nullable = false, length = 64)
  private String sha256;

  @Column(name = "size_bytes", nullable = false)
  private long sizeBytes;

  @Column(name = "relative_path", nullable = false, length = 512)
  private String relativePath;

  protected EdgeBapFile() {}

  public EdgeBapFile(
      EdgeBap bap, String originalName, String sha256, long sizeBytes, String relativePath) {
    this.bap = bap;
    this.originalName = originalName;
    this.sha256 = sha256;
    this.sizeBytes = sizeBytes;
    this.relativePath = relativePath;
  }

  public Long getId() {
    return id;
  }

  public EdgeBap getBap() {
    return bap;
  }

  public String getOriginalName() {
    return originalName;
  }

  public String getSha256() {
    return sha256;
  }

  public long getSizeBytes() {
    return sizeBytes;
  }

  public String getRelativePath() {
    return relativePath;
  }
}
