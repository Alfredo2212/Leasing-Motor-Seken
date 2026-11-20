package com.xentrix.edge.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "edge_face_embeddings")
public class EdgeFaceEmbedding {

  @Id
  @Column(name = "core_user_id")
  private Long coreUserId;

  @Column(name = "descriptor_json", nullable = false, columnDefinition = "TEXT")
  private String descriptorJson;

  @Column(name = "face_reset_token", nullable = false)
  private long faceResetToken = 0L;

  @Column(name = "enrolled_at", nullable = false)
  private Instant enrolledAt = Instant.now();

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  public Long getCoreUserId() {
    return coreUserId;
  }

  public void setCoreUserId(Long coreUserId) {
    this.coreUserId = coreUserId;
  }

  public String getDescriptorJson() {
    return descriptorJson;
  }

  public void setDescriptorJson(String descriptorJson) {
    this.descriptorJson = descriptorJson;
  }

  public long getFaceResetToken() {
    return faceResetToken;
  }

  public void setFaceResetToken(long faceResetToken) {
    this.faceResetToken = faceResetToken;
  }

  public Instant getEnrolledAt() {
    return enrolledAt;
  }

  public void setEnrolledAt(Instant enrolledAt) {
    this.enrolledAt = enrolledAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public void setUpdatedAt(Instant updatedAt) {
    this.updatedAt = updatedAt;
  }
}
