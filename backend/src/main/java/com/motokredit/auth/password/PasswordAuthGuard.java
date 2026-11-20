package com.motokredit.auth.password;

import com.motokredit.auth.audit.SecurityAuditEventTypes;
import com.motokredit.auth.audit.SecurityAuditService;
import com.motokredit.auth.domain.AccountStatus;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.auth.session.UserSessionTracker;
import com.motokredit.common.web.ApiException;
import com.motokredit.edge.sync.EdgeUserPushNotifier;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Shared password verify + fail-counter + lock package for login and otorisasi/MEJA.
 */
@Service
public class PasswordAuthGuard {

  public static final int MAX_FAILED_ATTEMPTS = 5;
  public static final String MSG_ACCOUNT_LOCKED =
      "Akun terkunci. Hubungi SA untuk buka kunci.";

  private final PasswordEncoder passwordEncoder;
  private final UserAccountRepository userAccountRepository;
  private final PasswordCredentialService passwordCredentialService;
  private final UserSessionTracker userSessionTracker;
  private final SecurityAuditService securityAuditService;
  private final EdgeUserPushNotifier edgeUserPushTrigger;

  public PasswordAuthGuard(
      PasswordEncoder passwordEncoder,
      UserAccountRepository userAccountRepository,
      PasswordCredentialService passwordCredentialService,
      UserSessionTracker userSessionTracker,
      SecurityAuditService securityAuditService,
      EdgeUserPushNotifier edgeUserPushTrigger) {
    this.passwordEncoder = passwordEncoder;
    this.userAccountRepository = userAccountRepository;
    this.passwordCredentialService = passwordCredentialService;
    this.userSessionTracker = userSessionTracker;
    this.securityAuditService = securityAuditService;
    this.edgeUserPushTrigger = edgeUserPushTrigger;
  }

  /**
   * Verify password for otorisasi / MEJA assignee (or own password for inbox putusan).
   * Counts fails against the password owner; success resets counter.
   */
  @Transactional
  public void requirePassword(
      UserAccount owner,
      String rawPassword,
      String blankMessage,
      String wrongMessage) {
    if (rawPassword == null || rawPassword.isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, blankMessage);
    }
    UserAccount user = userAccountRepository.findById(owner.getId())
        .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "User tidak ditemukan"));

    if (user.getAccountStatus() == AccountStatus.LOCKED) {
      throw new ApiException(HttpStatus.UNAUTHORIZED, MSG_ACCOUNT_LOCKED);
    }

    if (passwordEncoder.matches(rawPassword, user.getPasswordHash())) {
      recordSuccess(user);
      return;
    }

    boolean lockedNow = recordFailure(
        user,
        SecurityAuditEventTypes.PASSWORD_VERIFY_FAIL,
        "Verifikasi password gagal");
    if (lockedNow) {
      throw new ApiException(HttpStatus.UNAUTHORIZED, MSG_ACCOUNT_LOCKED);
    }
    throw new ApiException(HttpStatus.UNAUTHORIZED, wrongMessage);
  }

  @Transactional
  public void recordSuccess(UserAccount subject) {
    UserAccount user = userAccountRepository.findById(subject.getId())
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User tidak ditemukan"));
    if (user.getFailedPasswordCount() == 0) {
      return;
    }
    user.setFailedPasswordCount(0);
    user.touchUpdatedAt();
    userAccountRepository.save(user);
  }

  /**
   * Increment shared fail counter (login path). At 5 fails, lock non-SA accounts.
   *
   * @return true if account was locked by this call
   */
  @Transactional
  public boolean recordFailure(UserAccount subject, String detail) {
    return recordFailure(subject, SecurityAuditEventTypes.LOGIN_FAIL, detail);
  }

  /**
   * Increment shared fail counter. At 5 fails, lock non-SA accounts (full lock package).
   * SA accounts never receive LOCKED status (counter may still rise).
   *
   * @return true if account was locked by this call
   */
  @Transactional
  public boolean recordFailure(UserAccount subject, String eventType, String detail) {
    UserAccount user = userAccountRepository.findById(subject.getId())
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User tidak ditemukan"));

    user.setFailedPasswordCount(user.getFailedPasswordCount() + 1);
    user.touchUpdatedAt();
    userAccountRepository.save(user);

    securityAuditService.record(
        eventType == null || eventType.isBlank()
            ? SecurityAuditEventTypes.LOGIN_FAIL
            : eventType,
        user,
        null,
        detail == null ? "Password salah" : detail);

    if (user.getFailedPasswordCount() >= MAX_FAILED_ATTEMPTS && !user.isSa()) {
      applyLockPackage(user);
      return true;
    }
    return false;
  }

  /**
   * LOCKED + password=username + must_change + invalidate all sessions + audit LOCK.
   * SA accounts must never reach here.
   */
  @Transactional
  public void applyLockPackage(UserAccount subject) {
    UserAccount user = userAccountRepository.findById(subject.getId())
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User tidak ditemukan"));
    if (user.isSa()) {
      return;
    }
    if (user.getAccountStatus() == AccountStatus.LOCKED) {
      // Still kick sessions if somehow still alive.
      userSessionTracker.invalidateAllForUser(user.getId());
      return;
    }

    user.setAccountStatus(AccountStatus.LOCKED);
    passwordCredentialService.applyTemporaryUsernamePassword(user);
    userAccountRepository.save(user);

    securityAuditService.record(
        SecurityAuditEventTypes.LOCK,
        user,
        null,
        "Akun dikunci setelah " + MAX_FAILED_ATTEMPTS + " kali gagal password");

    userSessionTracker.invalidateAllForUser(user.getId());
    edgeUserPushTrigger.requestPushSoon();
  }
}
