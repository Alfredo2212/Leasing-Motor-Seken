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
@Table(name = "hq_license_issues")
public class HqLicenseIssue {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "company_id", nullable = false)
  private HqCompany company;

  @Column(nullable = false, length = 16)
  private String kind;

  @Column(nullable = false, length = 25)
  private String mid;

  private Integer seat;

  @Column(nullable = false, length = 64, unique = true)
  private String nonce;

  @Column(nullable = false)
  private OffsetDateTime nbf;

  @Column(nullable = false)
  private OffsetDateTime exp;

  @Column(name = "issued_at", nullable = false)
  private OffsetDateTime issuedAt;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "issued_by", nullable = false)
  private HqUser issuedBy;

  @Column(length = 1000)
  private String notes;

  @Column(name = "token_prefix", nullable = false, length = 16)
  private String tokenPrefix;

  @Column(name = "addon_paket", length = 32)
  private String addonPaket;

  /** Kode fitur dipisah koma. */
  @Column(name = "addon_fitur", length = 700)
  private String addonFitur;

  public String getAddonPaket() {
    return addonPaket;
  }

  public void setAddonPaket(String addonPaket) {
    this.addonPaket = addonPaket;
  }

  public String getAddonFitur() {
    return addonFitur;
  }

  public void setAddonFitur(String addonFitur) {
    this.addonFitur = addonFitur;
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

  public String getMid() {
    return mid;
  }

  public void setMid(String mid) {
    this.mid = mid;
  }

  public Integer getSeat() {
    return seat;
  }

  public void setSeat(Integer seat) {
    this.seat = seat;
  }

  public String getNonce() {
    return nonce;
  }

  public void setNonce(String nonce) {
    this.nonce = nonce;
  }

  public OffsetDateTime getNbf() {
    return nbf;
  }

  public void setNbf(OffsetDateTime nbf) {
    this.nbf = nbf;
  }

  public OffsetDateTime getExp() {
    return exp;
  }

  public void setExp(OffsetDateTime exp) {
    this.exp = exp;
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

  public String getTokenPrefix() {
    return tokenPrefix;
  }

  public void setTokenPrefix(String tokenPrefix) {
    this.tokenPrefix = tokenPrefix;
  }
}
