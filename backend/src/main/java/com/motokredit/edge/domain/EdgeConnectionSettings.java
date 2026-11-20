package com.motokredit.edge.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "edge_connection_settings")
public class EdgeConnectionSettings {

  public static final short SINGLETON_ID = 1;

  @Id
  private Short id = SINGLETON_ID;

  @Column(name = "base_url", length = 512)
  private String baseUrl;

  @Column(name = "api_key", length = 512)
  private String apiKey;

  @Column(name = "interval_minutes", nullable = false)
  private int intervalMinutes = 5;

  @Column(name = "last_run_at")
  private Instant lastRunAt;

  @Column(name = "last_status", length = 64)
  private String lastStatus;

  @Column(name = "last_message", length = 512)
  private String lastMessage;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  public Short getId() {
    return id;
  }

  public String getBaseUrl() {
    return baseUrl;
  }

  public void setBaseUrl(String baseUrl) {
    this.baseUrl = baseUrl;
  }

  public String getApiKey() {
    return apiKey;
  }

  public void setApiKey(String apiKey) {
    this.apiKey = apiKey;
  }

  public int getIntervalMinutes() {
    return intervalMinutes;
  }

  public void setIntervalMinutes(int intervalMinutes) {
    this.intervalMinutes = intervalMinutes;
  }

  public Instant getLastRunAt() {
    return lastRunAt;
  }

  public void setLastRunAt(Instant lastRunAt) {
    this.lastRunAt = lastRunAt;
  }

  public String getLastStatus() {
    return lastStatus;
  }

  public void setLastStatus(String lastStatus) {
    this.lastStatus = lastStatus;
  }

  public String getLastMessage() {
    return lastMessage;
  }

  public void setLastMessage(String lastMessage) {
    this.lastMessage = lastMessage;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public void setUpdatedAt(Instant updatedAt) {
    this.updatedAt = updatedAt;
  }
}
