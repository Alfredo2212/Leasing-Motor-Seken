package com.motokredit.otorisasi.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "otorisasi_email_log")
@IdClass(OtorisasiEmailLog.Pk.class)
public class OtorisasiEmailLog {

  public static final String REQUEST_CORE = "REQUEST_CORE";
  public static final String REQUEST_EDGE = "REQUEST_EDGE";
  public static final String STATUS_CORE = "STATUS_CORE";
  public static final String STATUS_EDGE = "STATUS_EDGE";

  @Id
  @Column(name = "request_id")
  private Long requestId;

  @Id
  @Column(length = 32)
  private String kind;

  @Column(name = "sent_at", nullable = false)
  private Instant sentAt = Instant.now();

  public Long getRequestId() {
    return requestId;
  }

  public void setRequestId(Long requestId) {
    this.requestId = requestId;
  }

  public String getKind() {
    return kind;
  }

  public void setKind(String kind) {
    this.kind = kind;
  }

  public Instant getSentAt() {
    return sentAt;
  }

  public void setSentAt(Instant sentAt) {
    this.sentAt = sentAt;
  }

  public static class Pk implements Serializable {
    private Long requestId;
    private String kind;

    public Pk() {}

    public Pk(Long requestId, String kind) {
      this.requestId = requestId;
      this.kind = kind;
    }

    @Override
    public boolean equals(Object o) {
      if (this == o) return true;
      if (!(o instanceof Pk pk)) return false;
      return Objects.equals(requestId, pk.requestId) && Objects.equals(kind, pk.kind);
    }

    @Override
    public int hashCode() {
      return Objects.hash(requestId, kind);
    }
  }
}
