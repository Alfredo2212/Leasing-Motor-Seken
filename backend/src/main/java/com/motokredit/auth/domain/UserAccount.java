package com.motokredit.auth.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "users")
public class UserAccount {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, unique = true, length = 64)
  private String username;

  @Column(name = "password_hash", nullable = false, length = 100)
  private String passwordHash;

  @Column(name = "full_name", nullable = false, length = 128)
  private String fullName;

  @Column(name = "is_active", nullable = false)
  private boolean active = true;

  @Column(name = "is_sa", nullable = false)
  private boolean sa = false;

  @Column(length = 32)
  private String nik;

  @Column(length = 128)
  private String email;

  @Column(length = 32)
  private String phone;

  @Column(length = 128)
  private String jabatan;

  @Column(length = 128)
  private String departemen;

  @Column(name = "role_label", length = 128)
  private String roleLabel;

  @Enumerated(EnumType.STRING)
  @Column(name = "account_status", nullable = false, length = 16)
  private AccountStatus accountStatus = AccountStatus.ACTIVE;

  @Column(name = "access_start_at")
  private LocalDate accessStartAt;

  @Column(name = "access_end_at")
  private LocalDate accessEndAt;

  @Column(name = "last_login_at")
  private Instant lastLoginAt;

  @Column(name = "failed_password_count", nullable = false)
  private int failedPasswordCount = 0;

  @Column(name = "must_change_password", nullable = false)
  private boolean mustChangePassword = false;

  @Column(name = "password_changed_at")
  private Instant passwordChangedAt;

  @Column(columnDefinition = "TEXT")
  private String notes;

  @Column(name = "avatar_path", length = 512)
  private String avatarPath;

  /** Home cabang (kode 3 digit). Wajib; migrasi V128 backfill {@code 001}. */
  @Column(name = "home_branch", nullable = false, length = 3)
  private String homeBranch = "001";

  /** Akses Edge (default ON). OFF = kill-switch login Edge setelah push. */
  @Column(name = "akses_edge", nullable = false)
  private boolean aksesEdge = true;

  /** Naikkan saat SA reset wajah → Edge hapus embedding & wajib enroll ulang. */
  @Column(name = "face_reset_token", nullable = false)
  private long faceResetToken = 0L;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  public Long getId() {
    return id;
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

  public boolean isActive() {
    return active;
  }

  public void setActive(boolean active) {
    this.active = active;
  }

  public boolean isSa() {
    return sa;
  }

  public void setSa(boolean sa) {
    this.sa = sa;
  }

  public String getNik() {
    return nik;
  }

  public void setNik(String nik) {
    this.nik = nik;
  }

  public String getEmail() {
    return email;
  }

  public void setEmail(String email) {
    this.email = email;
  }

  public String getPhone() {
    return phone;
  }

  public void setPhone(String phone) {
    this.phone = phone;
  }

  public String getJabatan() {
    return jabatan;
  }

  public void setJabatan(String jabatan) {
    this.jabatan = jabatan;
  }

  public String getDepartemen() {
    return departemen;
  }

  public void setDepartemen(String departemen) {
    this.departemen = departemen;
  }

  public String getRoleLabel() {
    return roleLabel;
  }

  public void setRoleLabel(String roleLabel) {
    this.roleLabel = roleLabel;
  }

  public AccountStatus getAccountStatus() {
    return accountStatus;
  }

  public void setAccountStatus(AccountStatus accountStatus) {
    this.accountStatus = accountStatus == null ? AccountStatus.ACTIVE : accountStatus;
    this.active = this.accountStatus == AccountStatus.ACTIVE;
  }

  public LocalDate getAccessStartAt() {
    return accessStartAt;
  }

  public void setAccessStartAt(LocalDate accessStartAt) {
    this.accessStartAt = accessStartAt;
  }

  public LocalDate getAccessEndAt() {
    return accessEndAt;
  }

  public void setAccessEndAt(LocalDate accessEndAt) {
    this.accessEndAt = accessEndAt;
  }

  public Instant getLastLoginAt() {
    return lastLoginAt;
  }

  public void setLastLoginAt(Instant lastLoginAt) {
    this.lastLoginAt = lastLoginAt;
  }

  public int getFailedPasswordCount() {
    return failedPasswordCount;
  }

  public void setFailedPasswordCount(int failedPasswordCount) {
    this.failedPasswordCount = Math.max(0, failedPasswordCount);
  }

  public boolean isMustChangePassword() {
    return mustChangePassword;
  }

  public void setMustChangePassword(boolean mustChangePassword) {
    this.mustChangePassword = mustChangePassword;
  }

  public Instant getPasswordChangedAt() {
    return passwordChangedAt;
  }

  public void setPasswordChangedAt(Instant passwordChangedAt) {
    this.passwordChangedAt = passwordChangedAt;
  }

  public String getNotes() {
    return notes;
  }

  public void setNotes(String notes) {
    this.notes = notes;
  }

  public String getAvatarPath() {
    return avatarPath;
  }

  public void setAvatarPath(String avatarPath) {
    this.avatarPath = avatarPath;
  }

  public String getHomeBranch() {
    return homeBranch;
  }

  public void setHomeBranch(String homeBranch) {
    this.homeBranch = homeBranch;
  }

  public boolean isAksesEdge() {
    return aksesEdge;
  }

  public void setAksesEdge(boolean aksesEdge) {
    this.aksesEdge = aksesEdge;
  }

  public long getFaceResetToken() {
    return faceResetToken;
  }

  public void setFaceResetToken(long faceResetToken) {
    this.faceResetToken = Math.max(0L, faceResetToken);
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
