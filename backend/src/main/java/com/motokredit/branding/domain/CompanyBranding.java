package com.motokredit.branding.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "company_branding")
public class CompanyBranding {

  public static final short SINGLETON_ID = 1;

  @Id
  private Short id = SINGLETON_ID;

  @Column(name = "nama_sistem", length = 100)
  private String namaSistem;

  @Column(name = "nama_pdf", length = 100)
  private String namaPdf;

  @Column(name = "tagline", length = 80)
  private String tagline;

  @Column(name = "logo_path", length = 512)
  private String logoPath;

  @Column(name = "login_bg_path", length = 512)
  private String loginBgPath;

  @Column(name = "color_primary", length = 7)
  private String colorPrimary;

  @Column(name = "color_sidebar", length = 7)
  private String colorSidebar;

  @Column(name = "alamat", length = 300)
  private String alamat;

  @Column(name = "telepon", length = 100)
  private String telepon;

  @Column(name = "email_perusahaan", length = 100)
  private String emailPerusahaan;

  @Column(name = "email_it", length = 100)
  private String emailIt;

  @Column(name = "kop_surat_aktif", nullable = false)
  private boolean kopSuratAktif = true;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  public Short getId() {
    return id;
  }

  public String getNamaSistem() {
    return namaSistem;
  }

  public void setNamaSistem(String namaSistem) {
    this.namaSistem = namaSistem;
  }

  public String getNamaPdf() {
    return namaPdf;
  }

  public void setNamaPdf(String namaPdf) {
    this.namaPdf = namaPdf;
  }

  public String getTagline() {
    return tagline;
  }

  public void setTagline(String tagline) {
    this.tagline = tagline;
  }

  public String getLogoPath() {
    return logoPath;
  }

  public void setLogoPath(String logoPath) {
    this.logoPath = logoPath;
  }

  public String getLoginBgPath() {
    return loginBgPath;
  }

  public void setLoginBgPath(String loginBgPath) {
    this.loginBgPath = loginBgPath;
  }

  public String getColorPrimary() {
    return colorPrimary;
  }

  public void setColorPrimary(String colorPrimary) {
    this.colorPrimary = colorPrimary;
  }

  public String getColorSidebar() {
    return colorSidebar;
  }

  public void setColorSidebar(String colorSidebar) {
    this.colorSidebar = colorSidebar;
  }

  public String getAlamat() {
    return alamat;
  }

  public void setAlamat(String alamat) {
    this.alamat = alamat;
  }

  public String getTelepon() {
    return telepon;
  }

  public void setTelepon(String telepon) {
    this.telepon = telepon;
  }

  public String getEmailPerusahaan() {
    return emailPerusahaan;
  }

  public void setEmailPerusahaan(String emailPerusahaan) {
    this.emailPerusahaan = emailPerusahaan;
  }

  public String getEmailIt() {
    return emailIt;
  }

  public void setEmailIt(String emailIt) {
    this.emailIt = emailIt;
  }

  public boolean isKopSuratAktif() {
    return kopSuratAktif;
  }

  public void setKopSuratAktif(boolean kopSuratAktif) {
    this.kopSuratAktif = kopSuratAktif;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public void touchUpdatedAt() {
    this.updatedAt = Instant.now();
  }
}
