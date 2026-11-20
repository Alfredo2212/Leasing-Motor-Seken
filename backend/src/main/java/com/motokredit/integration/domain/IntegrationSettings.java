package com.motokredit.integration.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "integration_settings")
public class IntegrationSettings {

  public static final short SINGLETON_ID = 1;

  @Id
  private Short id = SINGLETON_ID;

  @Column(name = "smtp_host", length = 255)
  private String smtpHost;

  @Column(name = "smtp_port")
  private Integer smtpPort;

  @Column(name = "smtp_username", length = 255)
  private String smtpUsername;

  @Column(name = "smtp_password", length = 512)
  private String smtpPassword;

  @Column(name = "smtp_from_email", length = 255)
  private String smtpFromEmail;

  @Column(name = "smtp_from_name", length = 128)
  private String smtpFromName;

  @Column(name = "smtp_use_tls", nullable = false)
  private boolean smtpUseTls = true;

  @Column(name = "google_api_key", length = 512)
  private String googleApiKey;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  public Short getId() {
    return id;
  }

  public String getSmtpHost() {
    return smtpHost;
  }

  public void setSmtpHost(String smtpHost) {
    this.smtpHost = smtpHost;
  }

  public Integer getSmtpPort() {
    return smtpPort;
  }

  public void setSmtpPort(Integer smtpPort) {
    this.smtpPort = smtpPort;
  }

  public String getSmtpUsername() {
    return smtpUsername;
  }

  public void setSmtpUsername(String smtpUsername) {
    this.smtpUsername = smtpUsername;
  }

  public String getSmtpPassword() {
    return smtpPassword;
  }

  public void setSmtpPassword(String smtpPassword) {
    this.smtpPassword = smtpPassword;
  }

  public String getSmtpFromEmail() {
    return smtpFromEmail;
  }

  public void setSmtpFromEmail(String smtpFromEmail) {
    this.smtpFromEmail = smtpFromEmail;
  }

  public String getSmtpFromName() {
    return smtpFromName;
  }

  public void setSmtpFromName(String smtpFromName) {
    this.smtpFromName = smtpFromName;
  }

  public boolean isSmtpUseTls() {
    return smtpUseTls;
  }

  public void setSmtpUseTls(boolean smtpUseTls) {
    this.smtpUseTls = smtpUseTls;
  }

  public String getGoogleApiKey() {
    return googleApiKey;
  }

  public void setGoogleApiKey(String googleApiKey) {
    this.googleApiKey = googleApiKey;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public void setUpdatedAt(Instant updatedAt) {
    this.updatedAt = updatedAt;
  }
}
