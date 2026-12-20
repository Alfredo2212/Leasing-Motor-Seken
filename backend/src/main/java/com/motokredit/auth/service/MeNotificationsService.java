package com.motokredit.auth.service;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.LaporanScopeService;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.agunan.domain.AgunanStatus;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.password.PasswordCredentialService;
import com.motokredit.auth.web.dto.MeNotificationItemResponse;
import com.motokredit.auth.web.dto.MeNotificationsResponse;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.loan.domain.LoanContractStatus;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.pembukuan.rincianaba.domain.RincianAbaJenis;
import com.motokredit.pembukuan.rincianaba.domain.RincianAbaStatus;
import com.motokredit.pembukuan.rincianaba.repo.RincianAbaRepository;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MeNotificationsService {

  private static final String SEVERITY_INFO = "info";
  private static final String SEVERITY_WARNING = "warning";
  private static final String SEVERITY_ERROR = "error";
  static final int ACCESS_END_WARNING_DAYS = 10;
  private static final DateTimeFormatter ACCESS_DATE_FORMAT =
      DateTimeFormatter.ofPattern("dd/MM/yyyy");

  private final PasswordCredentialService passwordCredentialService;
  private final MenuAccessService menuAccessService;
  private final SystemDateService systemDateService;
  private final RincianAbaRepository rincianAbaRepository;
  private final LoanContractRepository loanContractRepository;
  private final LaporanScopeService laporanScopeService;

  public MeNotificationsService(
      PasswordCredentialService passwordCredentialService,
      MenuAccessService menuAccessService,
      SystemDateService systemDateService,
      RincianAbaRepository rincianAbaRepository,
      LoanContractRepository loanContractRepository,
      LaporanScopeService laporanScopeService) {
    this.passwordCredentialService = passwordCredentialService;
    this.menuAccessService = menuAccessService;
    this.systemDateService = systemDateService;
    this.rincianAbaRepository = rincianAbaRepository;
    this.loanContractRepository = loanContractRepository;
    this.laporanScopeService = laporanScopeService;
  }

  @Transactional(readOnly = true)
  public MeNotificationsResponse listForUser(UserAccount user) {
    List<MeNotificationItemResponse> items = new ArrayList<>();
    passwordItem(user).ifPresent(items::add);
    accessEndItem(user).ifPresent(items::add);
    if (menuAccessService.hasMenu(user, MenuCodes.PEMBUKUAN_RINCIAN_ABA)) {
      abaDepositoItem(user).ifPresent(items::add);
    }
    if (menuAccessService.hasMenu(user, MenuCodes.AGUNAN)) {
      kreditTanpaAgunanItem().ifPresent(items::add);
    }
    return new MeNotificationsResponse(List.copyOf(items));
  }

  private Optional<MeNotificationItemResponse> passwordItem(UserAccount user) {
    int daysLeft = passwordCredentialService.passwordDaysLeft(user);
    boolean requiresChange = passwordCredentialService.requiresPasswordChange(user);
    if (daysLeft > 10 && !requiresChange) {
      return Optional.empty();
    }

    String message;
    String severity;
    Integer count;
    if (user.isMustChangePassword()) {
      message = "Anda wajib mengganti password sebelum melanjutkan.";
      severity = SEVERITY_ERROR;
      count = null;
    } else if (passwordCredentialService.isPasswordExpired(user)) {
      message =
          "Password Anda sudah berumur lebih dari "
              + PasswordCredentialService.PASSWORD_EXPIRY_DAYS
              + " hari. Ganti password untuk melanjutkan.";
      severity = SEVERITY_ERROR;
      count = null;
    } else {
      message = "Password akan kedaluwarsa dalam " + daysLeft + " hari.";
      severity = SEVERITY_WARNING;
      count = daysLeft;
    }

    return Optional.of(
        new MeNotificationItemResponse(
            MeNotificationCodes.PASSWORD,
            "Password",
            message,
            severity,
            "Ganti password",
            "/ganti-password",
            count));
  }

  private Optional<MeNotificationItemResponse> accessEndItem(UserAccount user) {
    LocalDate accessEndAt = user.getAccessEndAt();
    if (accessEndAt == null) {
      return Optional.empty();
    }

    // Same calendar date as login access-window check (AuthController).
    long daysLeft = ChronoUnit.DAYS.between(LocalDate.now(), accessEndAt);
    if (daysLeft > ACCESS_END_WARNING_DAYS) {
      return Optional.empty();
    }

    String formatted = accessEndAt.format(ACCESS_DATE_FORMAT);
    String message;
    String severity;
    int count;
    if (daysLeft < 0) {
      message =
          "Masa akses Anda telah berakhir ("
              + formatted
              + "). Hubungi Administrator untuk perpanjangan.";
      severity = SEVERITY_ERROR;
      count = 0;
    } else if (daysLeft == 0) {
      message =
          "Akses Anda berakhir hari ini ("
              + formatted
              + "). Hubungi Administrator untuk perpanjangan.";
      severity = SEVERITY_WARNING;
      count = 0;
    } else {
      message =
          "Akses Anda akan berakhir dalam "
              + daysLeft
              + " hari ("
              + formatted
              + "). Hubungi Administrator untuk perpanjangan.";
      severity = SEVERITY_WARNING;
      count = (int) daysLeft;
    }

    return Optional.of(
        new MeNotificationItemResponse(
            MeNotificationCodes.ACCESS_END,
            "Akses berakhir",
            message,
            severity,
            "Lihat profil",
            "/#profil-saya",
            count));
  }

  private Optional<MeNotificationItemResponse> abaDepositoItem(UserAccount user) {
    List<String> scope = laporanScopeService.resolveScope(user);
    if (scope.isEmpty()) {
      return Optional.empty();
    }
    long count =
        rincianAbaRepository.countDepositoPerpanjanganDueInScope(
            RincianAbaJenis.DEPOSITO,
            RincianAbaStatus.AKTIF,
            systemDateService.current(),
            scope);
    if (count <= 0) {
      return Optional.empty();
    }
    return Optional.of(
        new MeNotificationItemResponse(
            MeNotificationCodes.ABA_DEPOSITO_PERPANJANG,
            "Deposito ABA",
            "Terdapat " + count + " Deposito perlu diperpanjang",
            SEVERITY_WARNING,
            "Perpanjang",
            "/pembukuan/rincian-aba?tab=deposito",
            (int) count));
  }

  private Optional<MeNotificationItemResponse> kreditTanpaAgunanItem() {
    long count =
        loanContractRepository.countActiveWithoutCompleteAgunan(
            LoanContractStatus.ACTIVE, AgunanStatus.COMPLETE);
    if (count <= 0) {
      return Optional.empty();
    }
    return Optional.of(
        new MeNotificationItemResponse(
            MeNotificationCodes.KREDIT_TANPA_AGUNAN,
            "Agunan kredit",
            "Terdapat " + count + " Kredit tanpa agunan",
            SEVERITY_INFO,
            "Tambah",
            "/proses/agunan?action=tambah",
            (int) count));
  }
}
