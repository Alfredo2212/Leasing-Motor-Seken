package com.motokredit.otorisasi.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "otorisasi_snapshots")
public class OtorisasiSnapshot {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "otorisasi_request_id", nullable = false)
  private Long otorisasiRequestId;

  @Column(nullable = false, length = 16)
  private String keputusan;

  @Column(name = "user_pengaju_id", nullable = false)
  private Long userPengajuId;

  @Column(name = "user_otor_id", nullable = false)
  private Long userOtorId;

  @Column(length = 1000)
  private String catatan;

  @Column(name = "payload_json", nullable = false, columnDefinition = "TEXT")
  private String payloadJson;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  public Long getId() {
    return id;
  }

  public Long getOtorisasiRequestId() {
    return otorisasiRequestId;
  }

  public void setOtorisasiRequestId(Long otorisasiRequestId) {
    this.otorisasiRequestId = otorisasiRequestId;
  }

  public String getKeputusan() {
    return keputusan;
  }

  public void setKeputusan(String keputusan) {
    this.keputusan = keputusan;
  }

  public Long getUserPengajuId() {
    return userPengajuId;
  }

  public void setUserPengajuId(Long userPengajuId) {
    this.userPengajuId = userPengajuId;
  }

  public Long getUserOtorId() {
    return userOtorId;
  }

  public void setUserOtorId(Long userOtorId) {
    this.userOtorId = userOtorId;
  }

  public String getCatatan() {
    return catatan;
  }

  public void setCatatan(String catatan) {
    this.catatan = catatan;
  }

  public String getPayloadJson() {
    return payloadJson;
  }

  public void setPayloadJson(String payloadJson) {
    this.payloadJson = payloadJson;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}
