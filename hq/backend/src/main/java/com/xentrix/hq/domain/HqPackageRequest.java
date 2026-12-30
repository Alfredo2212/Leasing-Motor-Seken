package com.xentrix.hq.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;

@Entity
@Table(name = "hq_package_requests")
public class HqPackageRequest {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "company_id", nullable = false)
  private HqCompany company;

  @Column(nullable = false, length = 16)
  private String kind;

  @Column(name = "version_label", nullable = false, length = 64)
  private String versionLabel;

  /** Versi asal buyer (Update From→To); null untuk Full init/repair tanpa From. */
  @Column(name = "from_version", length = 64)
  private String fromVersion;

  @Column(name = "artifact_name", length = 256)
  private String artifactName;

  @Column(name = "issued_at", nullable = false)
  private OffsetDateTime issuedAt;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "issued_by", nullable = false)
  private HqUser issuedBy;

  @Column(length = 1000)
  private String notes;

  @Column(name = "addon_paket", length = 32)
  private String addonPaket;

  public String getAddonPaket() {
    return addonPaket;
  }

  public void setAddonPaket(String addonPaket) {
    this.addonPaket = addonPaket;
  }

  public Long getId() {
    return id;
  }

  public HqCompany getCompany() {
    return company;
  }

  public void setCompany(HqCompany company) {
    this.company = company;
  }

  public String getKind() {
    return kind;
  }

  public void setKind(String kind) {
    this.kind = kind;
  }

  public String getVersionLabel() {
    return versionLabel;
  }

  public void setVersionLabel(String versionLabel) {
    this.versionLabel = versionLabel;
  }

  public String getFromVersion() {
    return fromVersion;
  }

  public void setFromVersion(String fromVersion) {
    this.fromVersion = fromVersion;
  }

  public String getArtifactName() {
    return artifactName;
  }

  public void setArtifactName(String artifactName) {
    this.artifactName = artifactName;
  }

  public OffsetDateTime getIssuedAt() {
    return issuedAt;
  }

  public void setIssuedAt(OffsetDateTime issuedAt) {
    this.issuedAt = issuedAt;
  }

  public HqUser getIssuedBy() {
    return issuedBy;
  }

  public void setIssuedBy(HqUser issuedBy) {
    this.issuedBy = issuedBy;
  }

  public String getNotes() {
    return notes;
  }

  public void setNotes(String notes) {
    this.notes = notes;
  }
}
