package com.xentrix.edge.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "edge_users")
public class EdgeUser {

  @Id
  @Column(name = "core_user_id")
  private Long coreUserId;

  @Column(nullable = false, unique = true, length = 64)
  private String username;

  @Column(name = "password_hash", nullable = false, length = 100)
  private String passwordHash;

  @Column(name = "full_name", nullable = false, length = 128)
  private String fullName;

  @Column(length = 128)
  private String jabatan;

  @Column(name = "role_label", length = 128)
  private String roleLabel;

  @Column(name = "edge_access", nullable = false)
  private boolean edgeAccess = true;

  @Column(name = "account_active", nullable = false)
  private boolean accountActive = true;

  /** JSON array string, mis. ["EDGE_ABSENSI","EDGE_BAP"]. */
  @Column(name = "edge_menu_codes", nullable = false, columnDefinition = "TEXT")
  private String edgeMenuCodes = "[]";

  @Column(name = "home_branch", length = 32)
  private String homeBranch;

  @Column(name = "face_reset_token", nullable = false)
  private long faceResetToken = 0L;

  @Column(name = "core_updated_at")
  private Instant coreUpdatedAt;

  @Column(name = "pushed_at", nullable = false)
  private Instant pushedAt = Instant.now();

  public Long getCoreUserId() {
    return coreUserId;
  }

  public void setCoreUserId(Long coreUserId) {
    this.coreUserId = coreUserId;
  }

  public String getUsername() {
    return username;
  }

  public void setUsername(String username) {
    this.username = username;
  }

  public String getPasswordHash() {
    return passwordHash;
  }

  public void setPasswordHash(String passwordHash) {
    this.passwordHash = passwordHash;
  }

  public String getFullName() {
    return fullName;
  }

  public void setFullName(String fullName) {
    this.fullName = fullName;
  }

  public String getJabatan() {
    return jabatan;
  }

  public void setJabatan(String jabatan) {
    this.jabatan = jabatan;
  }

  public String getRoleLabel() {
    return roleLabel;
  }

  public void setRoleLabel(String roleLabel) {
    this.roleLabel = roleLabel;
  }

  public boolean isEdgeAccess() {
    return edgeAccess;
  }

  public void setEdgeAccess(boolean edgeAccess) {
    this.edgeAccess = edgeAccess;
  }

  public boolean isAccountActive() {
    return accountActive;
  }

  public void setAccountActive(boolean accountActive) {
    this.accountActive = accountActive;
  }

  public String getEdgeMenuCodes() {
    return edgeMenuCodes;
  }

  public void setEdgeMenuCodes(String edgeMenuCodes) {
    this.edgeMenuCodes = edgeMenuCodes == null || edgeMenuCodes.isBlank() ? "[]" : edgeMenuCodes;
  }

  public String getHomeBranch() {
    return homeBranch;
  }

  public void setHomeBranch(String homeBranch) {
    this.homeBranch = homeBranch;
  }

  public long getFaceResetToken() {
    return faceResetToken;
  }

  public void setFaceResetToken(long faceResetToken) {
    this.faceResetToken = Math.max(0L, faceResetToken);
  }

  public Instant getCoreUpdatedAt() {
    return coreUpdatedAt;
  }

  public void setCoreUpdatedAt(Instant coreUpdatedAt) {
    this.coreUpdatedAt = coreUpdatedAt;
  }

  public Instant getPushedAt() {
    return pushedAt;
  }

  public void setPushedAt(Instant pushedAt) {
    this.pushedAt = pushedAt;
  }
}
