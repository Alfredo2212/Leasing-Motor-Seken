package com.motokredit.auth.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.LaporanScopeService;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.agunan.domain.AgunanStatus;
import com.motokredit.auth.audit.SecurityAuditService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.password.PasswordCredentialService;
import com.motokredit.auth.repo.SecurityAuditEventRepository;
import com.motokredit.auth.web.dto.MeNotificationItemResponse;
import com.motokredit.auth.web.dto.MeNotificationsResponse;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.loan.domain.LoanContractStatus;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.pembukuan.rincianaba.domain.RincianAbaJenis;
import com.motokredit.pembukuan.rincianaba.domain.RincianAbaStatus;
import com.motokredit.pembukuan.rincianaba.repo.RincianAbaRepository;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.NoOpPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

class MeNotificationsServiceTest {

  private static final LocalDate SYSTEM_DATE = LocalDate.of(2026, 10, 7);

  private UserAccount user;
  private Map<String, Boolean> menuByCode;
  private long abaDueCount;
  private long loansWithoutCompleteAgunan;
  private PasswordCredentialService passwordCredentialService;
  private MeNotificationsService service;

  @BeforeEach
  void setUp() {
    user = new UserAccount();
    ReflectionTestUtils.setField(user, "id", 1L);
    user.setUsername("teller1");
    user.setPasswordHash("x");
    user.setMustChangePassword(false);
    user.setPasswordChangedAt(Instant.now());

    menuByCode = new ConcurrentHashMap<>();
    abaDueCount = 0L;
    loansWithoutCompleteAgunan = 0L;

    SecurityAuditService securityAuditService =
        new SecurityAuditService(
            proxy(
                SecurityAuditEventRepository.class,
                (m, a) -> {
                  if ("save".equals(m.getName())) {
                    return a[0];
                  }
                  throw unsupported(m.getName());
                }));

    passwordCredentialService =
        new PasswordCredentialService(
            NoOpPasswordEncoder.getInstance(),
            proxy(
                com.motokredit.auth.repo.UserAccountRepository.class,
                (m, a) -> {
                  throw unsupported(m.getName());
                }),
            securityAuditService,
            proxy(
                com.motokredit.edge.sync.EdgeUserPushNotifier.class,
                (m, a) -> {
                  if ("requestPushSoon".equals(m.getName())) {
                    return null;
                  }
                  throw unsupported(m.getName());
                }));

    com.motokredit.edge.EdgeLicenseCheck edgeLicenseCheck =
        proxy(
            com.motokredit.edge.EdgeLicenseCheck.class,
            (m, a) -> {
              if ("isEdgeLicensed".equals(m.getName())) {
                return true;
              }
              throw unsupported(m.getName());
            });

    MenuAccessService menuAccessService =
        new MenuAccessService(
            proxy(
                com.motokredit.access.repo.UserMenuRepository.class,
                (m, a) -> {
                  if ("existsByUserIdAndMenuCode".equals(m.getName())) {
                    Long userId = (Long) a[0];
                    String code = (String) a[1];
                    if (!Long.valueOf(1L).equals(userId)) {
                      return false;
                    }
                    return Boolean.TRUE.equals(menuByCode.get(code));
                  }
                  throw unsupported(m.getName());
                }),
            edgeLicenseCheck);

    SystemDateService systemDateService = new StubSystemDate(SYSTEM_DATE);

    RincianAbaRepository rincianAbaRepository =
        proxy(
            RincianAbaRepository.class,
            (m, a) -> {
              if ("countDepositoPerpanjanganDueInScope".equals(m.getName())) {
                assertEquals(RincianAbaJenis.DEPOSITO, a[0]);
                assertEquals(RincianAbaStatus.AKTIF, a[1]);
                assertEquals(SYSTEM_DATE, a[2]);
                return abaDueCount;
              }
              throw unsupported(m.getName());
            });

    LaporanScopeService laporanScopeService = new LaporanScopeService(null, null, null) {
          @Override
          public List<String> resolveScope(UserAccount user) {
            return List.of("001");
          }
        };

    LoanContractRepository loanContractRepository =
        proxy(
            LoanContractRepository.class,
            (m, a) -> {
              if ("countActiveWithoutCompleteAgunan".equals(m.getName())) {
                assertEquals(LoanContractStatus.ACTIVE, a[0]);
                assertEquals(AgunanStatus.COMPLETE, a[1]);
                return loansWithoutCompleteAgunan;
              }
              throw unsupported(m.getName());
            });

    service =
        new MeNotificationsService(
            passwordCredentialService,
            menuAccessService,
            systemDateService,
            rincianAbaRepository,
            loanContractRepository,
            laporanScopeService);
  }

  @Test
  void userWithoutMenus_onlyPasswordWhenSoftWarning() {
    user.setPasswordChangedAt(Instant.now().minus(22, ChronoUnit.DAYS));

    MeNotificationsResponse response = service.listForUser(user);

    assertEquals(1, response.items().size());
    MeNotificationItemResponse item = response.items().get(0);
    assertEquals(MeNotificationCodes.PASSWORD, item.code());
    assertEquals("Password akan kedaluwarsa dalam 8 hari.", item.message());
    assertEquals("warning", item.severity());
    assertEquals(Integer.valueOf(8), item.count());
  }

  @Test
  void userWithoutMenus_noAbaOrAgunanWhenCountsWouldApply() {
    menuByCode.clear();
    abaDueCount = 5L;
    loansWithoutCompleteAgunan = 3L;

    MeNotificationsResponse response = service.listForUser(user);

    assertTrue(response.items().isEmpty());
  }

  @Test
  void abaMenu_includesDepositoPerpanjanganSummary() {
    menuByCode.put(MenuCodes.PEMBUKUAN_RINCIAN_ABA, true);
    abaDueCount = 4L;

    MeNotificationsResponse response = service.listForUser(user);

    assertEquals(1, response.items().size());
    MeNotificationItemResponse item = response.items().get(0);
    assertEquals(MeNotificationCodes.ABA_DEPOSITO_PERPANJANG, item.code());
    assertEquals("Terdapat 4 Deposito perlu diperpanjang", item.message());
    assertEquals(Integer.valueOf(4), item.count());
    assertEquals("/pembukuan/rincian-aba?tab=deposito", item.ctaPath());
  }

  @Test
  void agunanMenu_countsActiveLoanWithOnlyDraftAgunan() {
    menuByCode.put(MenuCodes.AGUNAN, true);
    loansWithoutCompleteAgunan = 2L;

    MeNotificationsResponse response = service.listForUser(user);

    assertEquals(1, response.items().size());
    assertEquals(
        MeNotificationCodes.KREDIT_TANPA_AGUNAN, response.items().get(0).code());
    assertEquals("Terdapat 2 Kredit tanpa agunan", response.items().get(0).message());
    assertEquals("/proses/agunan?action=tambah", response.items().get(0).ctaPath());
  }

  @Test
  void agunanMenu_omitsWhenAllActiveLoansHaveCompleteAgunan() {
    menuByCode.put(MenuCodes.AGUNAN, true);
    loansWithoutCompleteAgunan = 0L;

    MeNotificationsResponse response = service.listForUser(user);

    assertTrue(response.items().isEmpty());
  }

  @Test
  void password_mustChangeMessageWhenFlagSet() {
    user.setMustChangePassword(true);
    user.setPasswordChangedAt(Instant.now());

    MeNotificationItemResponse item = service.listForUser(user).items().get(0);

    assertEquals("Anda wajib mengganti password sebelum melanjutkan.", item.message());
    assertEquals("error", item.severity());
  }

  @Test
  void password_expiredMessageWhenPastExpiry() {
    user.setMustChangePassword(false);
    user.setPasswordChangedAt(
        Instant.now().minus(PasswordCredentialService.PASSWORD_EXPIRY_DAYS + 1L, ChronoUnit.DAYS));

    MeNotificationItemResponse item = service.listForUser(user).items().get(0);

    assertTrue(item.message().contains("30 hari"));
    assertEquals("error", item.severity());
  }

  @Test
  void accessEnd_omittedWhenDateEmpty() {
    user.setAccessEndAt(null);

    MeNotificationsResponse response = service.listForUser(user);

    assertTrue(response.items().isEmpty());
  }

  @Test
  void accessEnd_omittedWhenMoreThanTenDaysLeft() {
    user.setAccessEndAt(LocalDate.now().plusDays(11));

    MeNotificationsResponse response = service.listForUser(user);

    assertTrue(response.items().isEmpty());
  }

  @Test
  void accessEnd_warningTenDaysBeforeIncludingSuperAdmin() {
    user.setSa(true);
    LocalDate end = LocalDate.now().plusDays(10);
    user.setAccessEndAt(end);

    MeNotificationsResponse response = service.listForUser(user);

    assertEquals(1, response.items().size());
    MeNotificationItemResponse item = response.items().get(0);
    assertEquals(MeNotificationCodes.ACCESS_END, item.code());
    assertEquals("Akses berakhir", item.title());
    assertEquals(
        "Akses Anda akan berakhir dalam 10 hari ("
            + end.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
            + "). Hubungi Administrator untuk perpanjangan.",
        item.message());
    assertEquals("warning", item.severity());
    assertEquals(Integer.valueOf(10), item.count());
    assertEquals("Lihat profil", item.ctaLabel());
    assertEquals("/#profil-saya", item.ctaPath());
  }

  @Test
  void accessEnd_warningOnLastDay() {
    LocalDate end = LocalDate.now();
    user.setAccessEndAt(end);

    MeNotificationItemResponse item = service.listForUser(user).items().get(0);

    assertEquals(MeNotificationCodes.ACCESS_END, item.code());
    assertEquals(
        "Akses Anda berakhir hari ini ("
            + end.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
            + "). Hubungi Administrator untuk perpanjangan.",
        item.message());
    assertEquals("warning", item.severity());
    assertEquals(Integer.valueOf(0), item.count());
  }

  @Test
  void accessEnd_errorWhenAlreadyPast() {
    LocalDate end = LocalDate.now().minusDays(1);
    user.setAccessEndAt(end);

    MeNotificationItemResponse item = service.listForUser(user).items().get(0);

    assertEquals(MeNotificationCodes.ACCESS_END, item.code());
    assertEquals(
        "Masa akses Anda telah berakhir ("
            + end.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
            + "). Hubungi Administrator untuk perpanjangan.",
        item.message());
    assertEquals("error", item.severity());
  }

  @Test
  void allThreeCategoriesWhenApplicable() {
    user.setPasswordChangedAt(Instant.now().minus(25, ChronoUnit.DAYS));
    menuByCode.put(MenuCodes.PEMBUKUAN_RINCIAN_ABA, true);
    menuByCode.put(MenuCodes.AGUNAN, true);
    abaDueCount = 1L;
    loansWithoutCompleteAgunan = 1L;

    List<MeNotificationItemResponse> items = service.listForUser(user).items();

    assertEquals(3, items.size());
    assertEquals(
        Set.of(
            MeNotificationCodes.PASSWORD,
            MeNotificationCodes.ABA_DEPOSITO_PERPANJANG,
            MeNotificationCodes.KREDIT_TANPA_AGUNAN),
        Set.copyOf(items.stream().map(MeNotificationItemResponse::code).toList()));
  }

  private static UnsupportedOperationException unsupported(String method) {
    return new UnsupportedOperationException("Unexpected: " + method);
  }

  @SuppressWarnings("unchecked")
  private static <T> T proxy(Class<T> iface, Handler handler) {
    return (T)
        Proxy.newProxyInstance(
            iface.getClassLoader(), new Class<?>[] {iface}, (proxy, method, args) -> handler.invoke(method, args));
  }

  @FunctionalInterface
  private interface Handler {
    Object invoke(Method method, Object[] args) throws Throwable;
  }

  private static final class StubSystemDate extends SystemDateService {
    private final LocalDate biz;

    StubSystemDate(LocalDate biz) {
      super(null);
      this.biz = biz;
    }

    @Override
    public LocalDate current() {
      return biz;
    }
  }
}
