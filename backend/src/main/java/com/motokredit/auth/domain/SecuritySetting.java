package com.motokredit.auth.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "security_settings")
public class SecuritySetting {

  public static final String SESSION_IDLE_MINUTES = "session_idle_minutes";

  @Id
  @Column(name = "setting_key", length = 64)
  private String settingKey;

  @Column(name = "setting_value", nullable = false, length = 255)
  private String settingValue;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  public String getSettingKey() {
    return settingKey;
  }

  public void setSettingKey(String settingKey) {
    this.settingKey = settingKey;
  }

  public String getSettingValue() {
    return settingValue;
  }

  public void setSettingValue(String settingValue) {
    this.settingValue = settingValue;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public void touchUpdatedAt() {
    this.updatedAt = Instant.now();
  }
}
