package com.motokredit.bap.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "bap_foto_file")
public class BapFotoFile {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "bap_id", nullable = false)
  private Long bapId;

  @Column(name = "original_name", nullable = false, length = 255)
  private String originalName;

  @Column(nullable = false, length = 64)
  private String sha256;

  @Column(name = "size_bytes", nullable = false)
  private long sizeBytes;

  @Column(name = "relative_path", nullable = false, length = 512)
  private String relativePath;

  @Column(name = "folder_label", nullable = false, length = 120)
  private String folderLabel = BapFotoAgunan.FOLDER_MENTAH;

  @Column(name = "hard_override", nullable = false)
  private boolean hardOverride = false;

  protected BapFotoFile() {}

  public BapFotoFile(
      Long bapId, String originalName, String sha256, long sizeBytes, String relativePath) {
    this.bapId = bapId;
    this.originalName = originalName;
    this.sha256 = sha256;
    this.sizeBytes = sizeBytes;
    this.relativePath = relativePath;
  }

  public Long getId() {
    return id;
  }

  public Long getBapId() {
    return bapId;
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

  public String getFolderLabel() {
    return folderLabel;
  }

  public void setFolderLabel(String folderLabel) {
    this.folderLabel = folderLabel;
  }

  public boolean isHardOverride() {
    return hardOverride;
  }

  public void setHardOverride(boolean hardOverride) {
    this.hardOverride = hardOverride;
  }
}
