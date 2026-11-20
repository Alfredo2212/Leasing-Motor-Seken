package com.motokredit.auth.password;

import com.motokredit.auth.audit.SecurityAuditEventTypes;
import com.motokredit.auth.audit.SecurityAuditService;
import com.motokredit.auth.domain.AccountStatus;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.edge.sync.EdgeUserPushNotifier;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Central helpers for temp-password issuance and self-service password change.
 * Fail-counter / lock package: {@link PasswordAuthGuard}.
 */
@Service
public class PasswordCredentialService {

  public static final int PASSWORD_EXPIRY_DAYS = 30;

  private final PasswordEncoder passwordEncoder;
  private final UserAccountRepository userAccountRepository;
  private final SecurityAuditService securityAuditService;
  private final EdgeUserPushNotifier edgeUserPushTrigger;

  public PasswordCredentialService(
      PasswordEncoder passwordEncoder,
      UserAccountRepository userAccountRepository,
      SecurityAuditService securityAuditService,
      EdgeUserPushNotifier edgeUserPushTrigger) {
    this.passwordEncoder = passwordEncoder;
    this.userAccountRepository = userAccountRepository;
    this.securityAuditService = securityAuditService;
    this.edgeUserPushTrigger = edgeUserPushTrigger;
  }

  /**
   * Sets password hash = encode(username), must_change_password=true,
   * password_changed_at=now. Does not change account status.
   */
  public void applyTemporaryUsernamePassword(UserAccount user) {
    String username = user.getUsername();
    user.setPasswordHash(passwordEncoder.encode(username));
    user.setMustChangePassword(true);
    user.setPasswordChangedAt(Instant.now());
    user.touchUpdatedAt();
  }

  public boolean isPasswordExpired(UserAccount user) {
    Instant changedAt = user.getPasswordChangedAt();
    if (changedAt == null) {
      return true;
    }
    return changedAt.isBefore(Instant.now().minus(PASSWORD_EXPIRY_DAYS, ChronoUnit.DAYS));
  }

  public boolean requiresPasswordChange(UserAccount user) {
    return user.isMustChangePassword() || isPasswordExpired(user);
  }

  /**
   * Calendar days remaining until password expiry (wall-clock Instant).
   * Returns 0 when already expired or {@code password_changed_at} is null.
   */
  public int passwordDaysLeft(UserAccount user) {
    Instant changedAt = user.getPasswordChangedAt();
    if (changedAt == null) {
      return 0;
    }
    long daysUsed = ChronoUnit.DAYS.between(changedAt, Instant.now());
    long left = PASSWORD_EXPIRY_DAYS - daysUsed;
    return (int) Math.max(0, left);
  }

  /**
   * Self-service password change. Enforces policy (so plain username fails unless it
   * already meets complexity). Temp username-password is only set via
   * {@link #applyTemporaryUsernamePassword} (create / reset / unlock / auto-lock).
   */
  @Transactional
  public UserAccount changeOwnPassword(UserAccount actor, String oldPassword, String newPassword) {
    UserAccount user = userAccountRepository.findById(actor.getId())
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User tidak ditemukan"));

    if (oldPassword == null || oldPassword.isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Password lama wajib diisi");
    }
    if (newPassword == null || newPassword.isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Password baru wajib diisi");
    }
    String trimmedNew = newPassword.trim();
    if (trimmedNew.isEmpty()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Password baru wajib diisi");
    }
    if (!passwordEncoder.matches(oldPassword, user.getPasswordHash())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Password lama tidak sesuai");
    }
    if (passwordEncoder.matches(trimmedNew, user.getPasswordHash())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Password baru tidak boleh sama dengan password saat ini");
    }
    // Rejects username-as-password when username fails complexity (typical case).
    PasswordPolicy.requireValid(trimmedNew);

    user.setPasswordHash(passwordEncoder.encode(trimmedNew));
    user.setMustChangePassword(false);
    user.setPasswordChangedAt(Instant.now());
    user.setFailedPasswordCount(0);
    user.touchUpdatedAt();

    UserAccount saved = userAccountRepository.save(user);
    securityAuditService.record(
        SecurityAuditEventTypes.CHANGE_PASSWORD, saved, saved, "Ganti password mandiri");
    edgeUserPushTrigger.requestPushSoon();
    return saved;
  }

  @Transactional
  public UserAccount resetToTemporaryPassword(UserAccount subject, UserAccount actor) {
    boolean unlocked = false;
    if (subject.getAccountStatus() == AccountStatus.LOCKED) {
      // Reset password pada akun terkunci ikut membuka kunci (sama efek status dengan Buka Kunci).
      subject.setAccountStatus(AccountStatus.ACTIVE);
      subject.setFailedPasswordCount(0);
      unlocked = true;
    }
    applyTemporaryUsernamePassword(subject);
    UserAccount saved = userAccountRepository.save(subject);
    securityAuditService.record(
        SecurityAuditEventTypes.RESET_PASSWORD,
        saved,
        actor,
        unlocked
            ? "Reset password + buka kunci (status ACTIVE, password sementara = username)"
            : "Reset password ke password sementara (= username)");
    return saved;
  }

  @Transactional
  public UserAccount unlockWithTemporaryPassword(UserAccount subject, UserAccount actor) {
    if (subject.isSa()) {
      throw new ApiException(HttpStatus.BAD_REQUEST,
          "User Security Administrator tidak dapat dikunci / dibuka kunci");
    }
    subject.setAccountStatus(AccountStatus.ACTIVE);
    subject.setFailedPasswordCount(0);
    applyTemporaryUsernamePassword(subject);
    UserAccount saved = userAccountRepository.save(subject);
    securityAuditService.record(
        SecurityAuditEventTypes.UNLOCK,
        saved,
        actor,
        "Buka kunci akun + password sementara (= username)");
    return saved;
  }
}
