package com.motokredit.license;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.motokredit.access.service.HakLimitService;
import com.motokredit.cabang.domain.MasterCabang;
import com.motokredit.cabang.repo.MasterCabangRepository;
import com.motokredit.cabang.service.MasterCabangService;
import com.motokredit.common.web.ApiException;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.license.domain.LicenseBranchRedeem;
import com.motokredit.license.domain.LicenseState;
import com.motokredit.license.repo.LicenseBranchRedeemRepository;
import com.motokredit.license.repo.LicenseStateRepository;
import com.motokredit.license.service.FactoryWipeService;
import com.motokredit.license.service.LicenseService;
import com.motokredit.license.web.dto.LicenseStatusResponse;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class LicenseServiceTest {

  /** Kalender first-login (Asia/Jakarta) = day 0. */
  private static final LocalDate ANCHOR = LocalDate.of(2026, 11, 5);

  /** Day 2 masih TRIAL (maks 3 hari kalender: day 0–2). */
  private static final LocalDate DAY_2 = ANCHOR.plusDays(2);

  /** Day 3 = awal hari ke-4 → LOCKED (anchor + 3). */
  private static final LocalDate LOCK_DAY = ANCHOR.plusDays(3);

  private static final Instant ANCHOR_INSTANT =
      ANCHOR.atStartOfDay(LicenseService.ZONE).toInstant();
  private static final String NONCE = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefg";
  private static final String OTHER_NONCE = "SECONDNONCESECONDNONCESECONDNONCE12";
  private static final String BRANCH_NONCE = "BRANCHNONCEBRANCHNONCEBRANCHNONCE12";
  private static final String BRANCH_NONCE_2 = "BRANCHNONCE2BRANCHNONCE2BRANCHNON12";
  private static final String BRANCH_NONCE_3 = "BRANCHNONCE3BRANCHNONCE3BRANCHNON12";
  private static final Instant NOT_BEFORE = Instant.parse("2026-11-05T01:00:00Z");
  private static final Instant EXPIRES = NOT_BEFORE.plus(Duration.ofHours(1));
  private static final LicenseRequestCode REQUEST_CODE = new LicenseRequestCode("unit-test-machine");
  private static final String FOREIGN_CODE = new LicenseRequestCode("foreign-pc").canonical();

  private static KeyPair keys;

  private LicenseState row;
  private LocalDate businessDate;
  private Instant wallClock;
  private LicenseService service;
  private RecordingFactoryWipe factoryWipeService;
  private final Map<String, MasterCabang> cabangByKode = new HashMap<>();
  private final List<LicenseBranchRedeem> branchRedeems = new ArrayList<>();

  @BeforeAll
  static void generateEphemeralKeyPair() throws Exception {
    KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
    generator.initialize(2048);
    keys = generator.generateKeyPair();
  }

  @BeforeEach
  void setUp() {
    row = new LicenseState();
    businessDate = ANCHOR;
    wallClock = ANCHOR_INSTANT.plus(Duration.ofHours(10));
    factoryWipeService = new RecordingFactoryWipe();
    cabangByKode.clear();
    cabangByKode.put("001", new MasterCabang("001", "Pusat", true));
    branchRedeems.clear();
    LicenseStateRepository repository =
        proxy(
            LicenseStateRepository.class,
            (method, args) -> {
              if ("findById".equals(method.getName())) {
                return Optional.of(row);
              }
              if ("save".equals(method.getName())) {
                return args[0];
              }
              throw new UnsupportedOperationException("Unexpected: " + method.getName());
            });
    MasterCabangRepository cabangRepository =
        proxy(
            MasterCabangRepository.class,
            (method, args) -> {
              String name = method.getName();
              if ("count".equals(name)) {
                return (long) cabangByKode.size();
              }
              if ("findMaxKodeAsInt".equals(name)) {
                return cabangByKode.keySet().stream()
                    .mapToInt(Integer::parseInt)
                    .max()
                    .orElse(1);
              }
              if ("existsById".equals(name)) {
                return cabangByKode.containsKey((String) args[0]);
              }
              if ("save".equals(name)) {
                MasterCabang saved = (MasterCabang) args[0];
                cabangByKode.put(saved.getKodeCabang(), saved);
                return saved;
              }
              if ("findAllByOrderByKodeCabangAsc".equals(name)) {
                return cabangByKode.values().stream()
                    .sorted((a, b) -> a.getKodeCabang().compareTo(b.getKodeCabang()))
                    .toList();
              }
              throw new UnsupportedOperationException("Unexpected cabang: " + name);
            });
    LicenseBranchRedeemRepository branchRedeemRepository =
        proxy(
            LicenseBranchRedeemRepository.class,
            (method, args) -> {
              String name = method.getName();
              if ("existsByNonce".equals(name)) {
                String nonce = (String) args[0];
                return branchRedeems.stream().anyMatch(r -> r.getNonce().equals(nonce));
              }
              if ("existsBySeat".equals(name)) {
                int seat = (Integer) args[0];
                return branchRedeems.stream().anyMatch(r -> r.getSeat() == seat);
              }
              if ("save".equals(name)) {
                LicenseBranchRedeem saved = (LicenseBranchRedeem) args[0];
                branchRedeems.add(saved);
                return saved;
              }
              throw new UnsupportedOperationException("Unexpected branch redeem: " + name);
            });
    Clock clock =
        new Clock() {
          @Override
          public java.time.ZoneId getZone() {
            return LicenseService.ZONE;
          }

          @Override
          public Clock withZone(java.time.ZoneId zone) {
            return Clock.fixed(wallClock, zone);
          }

          @Override
          public Instant instant() {
            return wallClock;
          }
        };
    Clock tokenClock = Clock.fixed(NOT_BEFORE.plus(Duration.ofMinutes(30)), LicenseService.ZONE);
    var emptyUsers =
        proxy(
            com.motokredit.auth.repo.UserAccountRepository.class,
            (method, args) -> {
              if ("findAll".equals(method.getName())) {
                return List.of();
              }
              throw new UnsupportedOperationException("users: " + method.getName());
            });
    HakLimitService hakLimitStub =
        new HakLimitService(
            proxy(
                com.motokredit.access.repo.UserHakOtorisasiRepository.class,
                (method, args) -> {
                  throw new UnsupportedOperationException("hak: " + method.getName());
                }),
            proxy(
                com.motokredit.access.repo.UserLimitsRepository.class,
                (method, args) -> {
                  throw new UnsupportedOperationException("lim: " + method.getName());
                }),
            (assignee, jenis) -> false,
            emptyUsers,
            new MasterCabangService(cabangRepository));
    com.motokredit.access.service.LaporanScopeService laporanScopeStub =
        new com.motokredit.access.service.LaporanScopeService(
            proxy(
                com.motokredit.access.repo.UserLaporanScopeRepository.class,
                (method, args) -> {
                  throw new UnsupportedOperationException("scope: " + method.getName());
                }),
            emptyUsers,
            new MasterCabangService(cabangRepository));
    service =
        new LicenseService(
            repository,
            branchRedeemRepository,
            new MasterCabangService(cabangRepository),
            hakLimitStub,
            laporanScopeStub,
            new StubSystemDate(),
            new LicenseTokenVerifier(keys.getPublic(), tokenClock),
            REQUEST_CODE,
            factoryWipeService,
            clock);
  }

  @Test
  void anchorStampsOnceAndStaysTrialUntilCalendarDay3() {
    LicenseStatusResponse before = service.status();
    assertEquals(LicensePhase.PRE_TRIAL, before.state());
    assertEquals(false, before.trialDisplay());
    assertEquals(false, before.loginBlocked());
    assertRequestCode(before);
    assertEquals(0, factoryWipeService.wipeCount);

    service.stampFirstLogin();
    Instant stampedAt = row.getFirstLoginAt();
    assertNotNull(stampedAt);
    assertEquals(ANCHOR, row.getFirstLoginBusinessDate());
    assertTrial(service.status());

    setCalendar(DAY_2);
    businessDate = DAY_2;
    service.stampFirstLogin();
    assertEquals(stampedAt, row.getFirstLoginAt());
    assertEquals(ANCHOR, row.getFirstLoginBusinessDate());
    assertTrial(service.status());

    setCalendar(LOCK_DAY);
    businessDate = LOCK_DAY;
    service.stampFirstLogin();
    assertEquals(stampedAt, row.getFirstLoginAt());
    assertEquals(ANCHOR, row.getFirstLoginBusinessDate());
    LicenseStatusResponse locked = service.status();
    assertEquals(LicensePhase.LOCKED, locked.state());
    assertTrue(locked.trialDisplay());
    assertTrue(locked.loginBlocked());
    assertRequestCode(locked);
  }

  @Test
  void calendarDaysZeroThroughTwoRemainTrial() {
    stampTrialAtAnchor();

    setCalendar(ANCHOR);
    assertTrial(service.status());
    setCalendar(ANCHOR.plusDays(1));
    assertTrial(service.status());
    setCalendar(DAY_2);
    assertTrial(service.status());
    setCalendar(LOCK_DAY);
    assertEquals(LicensePhase.LOCKED, service.status().state());
  }

  @Test
  void sixSuccessfulEodStayTrialSeventhLocksWithoutWipe() {
    stampTrialAtAnchor();
    assertEquals(0, row.getSuccessfulEodCount());

    for (int i = 1; i <= 6; i++) {
      service.recordSuccessfulEod();
      assertEquals(i, row.getSuccessfulEodCount());
      assertTrial(service.status());
    }
    service.recordSuccessfulEod();
    assertEquals(7, row.getSuccessfulEodCount());

    LicenseStatusResponse locked = service.status();
    assertEquals(LicensePhase.LOCKED, locked.state());
    assertTrue(locked.loginBlocked());
    assertEquals(0, factoryWipeService.wipeCount);
  }

  @Test
  void eitherLockerAloneLocks() {
    stampTrialAtAnchor();

    setCalendar(DAY_2);
    row.setSuccessfulEodCount(7);
    assertEquals(LicensePhase.LOCKED, service.status().state());
    row.setSuccessfulEodCount(0);
    assertTrial(service.status());

    setCalendar(LOCK_DAY);
    assertEquals(LicensePhase.LOCKED, service.status().state());
  }

  @Test
  void unlockFromLockedWipesAndWinsOverBothLockers() throws Exception {
    stampTrialAtAnchor();
    row.setSuccessfulEodCount(7);
    setCalendar(LOCK_DAY);
    assertEquals(LicensePhase.LOCKED, service.status().state());
    LicenseStatusResponse unlocked = service.unlock(sign(NONCE));
    assertEquals(LicensePhase.UNLOCKED, unlocked.state());
    assertEquals(false, unlocked.trialDisplay());
    assertEquals(false, unlocked.loginBlocked());
    assertRequestCode(unlocked);
    Instant unlockedAt = row.getUnlockedAt();
    assertNotNull(unlockedAt);
    assertEquals(NONCE, row.getRedeemedNonce());
    assertEquals(REQUEST_CODE.canonical(), row.getBoundMachineCode());
    assertEquals(1, factoryWipeService.wipeCount);

    setCalendar(LOCK_DAY.plusYears(2));
    row.setSuccessfulEodCount(99);
    LicenseStatusResponse later = service.status();
    assertEquals(LicensePhase.UNLOCKED, later.state());
    assertEquals(false, later.trialDisplay());
    assertEquals(false, later.loginBlocked());
    LicenseStatusResponse again = service.unlock(sign(OTHER_NONCE));
    assertEquals(LicensePhase.UNLOCKED, again.state());
    assertEquals(unlockedAt, row.getUnlockedAt());
    assertEquals(NONCE, row.getRedeemedNonce());
    assertEquals(REQUEST_CODE.canonical(), row.getBoundMachineCode());
    assertEquals(1, factoryWipeService.wipeCount);
  }

  @Test
  void unlockWhileStillTrialWipesAndBecomesUnlocked() throws Exception {
    stampTrialAtAnchor();
    assertTrial(service.status());
    LicenseStatusResponse unlocked = service.unlock(sign(NONCE));
    assertEquals(LicensePhase.UNLOCKED, unlocked.state());
    assertEquals(false, unlocked.loginBlocked());
    assertNotNull(row.getUnlockedAt());
    assertEquals(1, factoryWipeService.wipeCount);
  }

  @Test
  void recordSuccessfulEodSkippedWhenAlreadyUnlocked() throws Exception {
    stampTrialAtAnchor();
    service.unlock(sign(NONCE));
    assertEquals(0, row.getSuccessfulEodCount());
    assertEquals(1, factoryWipeService.wipeCount);

    service.recordSuccessfulEod();
    assertEquals(0, row.getSuccessfulEodCount());
    assertEquals(LicensePhase.UNLOCKED, service.status().state());
  }

  @Test
  void machineMismatchLockedDoesNotExpireWipe() {
    Instant copiedAt = Instant.parse("2026-10-01T00:00:00Z");
    row.setFirstLoginAt(ANCHOR_INSTANT);
    row.setFirstLoginBusinessDate(ANCHOR);
    row.setUnlockedAt(copiedAt);
    row.setRedeemedNonce(NONCE);
    row.setBoundMachineCode(FOREIGN_CODE);
    setCalendar(LOCK_DAY);

    LicenseStatusResponse copied = service.status();
    assertEquals(LicensePhase.LOCKED, copied.state());
    assertTrue(copied.loginBlocked());
    assertEquals(0, factoryWipeService.wipeCount);
  }

  @Test
  void partialAnchorKeepsExistingBusinessDate() {
    row.setFirstLoginBusinessDate(ANCHOR);
    setCalendar(LOCK_DAY);
    businessDate = LOCK_DAY;

    service.stampFirstLogin();

    Instant stampedAt = row.getFirstLoginAt();
    assertNotNull(stampedAt);
    assertEquals(ANCHOR, row.getFirstLoginBusinessDate());
    // Kalender lock memakai firstLoginAt (baru distempel hari ini), bukan business date audit.
    assertTrial(service.status());
    setCalendar(LOCK_DAY.plusDays(3));
    businessDate = LOCK_DAY.plusDays(3);
    service.stampFirstLogin();
    assertEquals(stampedAt, row.getFirstLoginAt());
    assertEquals(ANCHOR, row.getFirstLoginBusinessDate());
    assertEquals(LicensePhase.LOCKED, service.status().state());
  }

  @Test
  void foreignCodeIsRejectedWithoutChangingTheRow() throws Exception {
    stampTrialAtAnchor();
    setCalendar(LOCK_DAY);
    assertNotEquals(REQUEST_CODE.canonical(), FOREIGN_CODE);

    ApiException foreign =
        assertThrows(ApiException.class, () -> service.unlock(sign(NONCE, FOREIGN_CODE)));
    assertEquals(HttpStatus.BAD_REQUEST, foreign.getStatus());
    assertEquals("Token lisensi tidak untuk komputer ini.", foreign.getMessage());
    assertNull(row.getUnlockedAt());
    assertNull(row.getBoundMachineCode());
    assertEquals(LicensePhase.LOCKED, service.status().state());
    assertRequestCode(service.status());
    assertEquals(0, factoryWipeService.wipeCount);
    service.unlock(sign(NONCE));
    Instant unlockedAt = row.getUnlockedAt();
    assertEquals(1, factoryWipeService.wipeCount);
    ApiException afterUnlock =
        assertThrows(ApiException.class, () -> service.unlock(sign(OTHER_NONCE, FOREIGN_CODE)));
    assertEquals("Token lisensi tidak untuk komputer ini.", afterUnlock.getMessage());
    assertEquals(unlockedAt, row.getUnlockedAt());
    assertEquals(NONCE, row.getRedeemedNonce());
    assertEquals(REQUEST_CODE.canonical(), row.getBoundMachineCode());
    assertEquals(LicensePhase.UNLOCKED, service.status().state());
    assertEquals(1, factoryWipeService.wipeCount);
  }

  @Test
  void copiedUnlockFromAnotherCodeIsLockedUntilMatchingToken() throws Exception {
    Instant copiedAt = Instant.parse("2026-10-01T00:00:00Z");
    row.setFirstLoginAt(ANCHOR_INSTANT);
    row.setFirstLoginBusinessDate(ANCHOR);
    row.setUnlockedAt(copiedAt);
    row.setRedeemedNonce(NONCE);
    row.setBoundMachineCode(FOREIGN_CODE);
    setCalendar(ANCHOR);

    LicenseStatusResponse copied = service.status();
    assertEquals(LicensePhase.LOCKED, copied.state());
    assertTrue(copied.loginBlocked());
    assertTrue(copied.trialDisplay());
    assertRequestCode(copied);
    ApiException reused = assertThrows(ApiException.class, () -> service.unlock(sign(NONCE)));
    assertEquals(HttpStatus.BAD_REQUEST, reused.getStatus());
    assertEquals("Token lisensi sudah pernah digunakan.", reused.getMessage());
    assertEquals(copiedAt, row.getUnlockedAt());
    assertEquals(NONCE, row.getRedeemedNonce());
    assertEquals(FOREIGN_CODE, row.getBoundMachineCode());
    assertEquals(LicensePhase.LOCKED, service.status().state());
    assertEquals(0, factoryWipeService.wipeCount);

    LicenseStatusResponse unlocked = service.unlock(sign(OTHER_NONCE));
    assertEquals(LicensePhase.UNLOCKED, unlocked.state());
    assertEquals(false, unlocked.loginBlocked());
    assertRequestCode(unlocked);
    assertEquals(REQUEST_CODE.canonical(), row.getBoundMachineCode());
    assertEquals(OTHER_NONCE, row.getRedeemedNonce());
    assertNotEquals(copiedAt, row.getUnlockedAt());
    assertEquals(1, factoryWipeService.wipeCount);
  }

  @Test
  void badTokenDoesNotSetUnlockedAt() {
    stampTrialAtAnchor();
    setCalendar(LOCK_DAY);

    ApiException ex = assertThrows(ApiException.class, () -> service.unlock("bukan-token"));
    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    assertNull(row.getUnlockedAt());
    assertNull(row.getRedeemedNonce());
    assertEquals(LicensePhase.LOCKED, service.status().state());
    assertEquals(0, factoryWipeService.wipeCount);
  }

  @Test
  void reusedNonceWhileLockedIsRejected() throws Exception {
    stampTrialAtAnchor();
    row.setRedeemedNonce(NONCE);
    setCalendar(LOCK_DAY);

    ApiException ex = assertThrows(ApiException.class, () -> service.unlock(sign(NONCE)));
    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    assertEquals("Token lisensi sudah pernah digunakan.", ex.getMessage());
    assertNull(row.getUnlockedAt());
    assertEquals(NONCE, row.getRedeemedNonce());
    assertEquals(LicensePhase.LOCKED, service.status().state());
    assertEquals(0, factoryWipeService.wipeCount);
  }

  @Test
  void branchRedeemSeat2CreatesInactive002() throws Exception {
    unlockCoreForBranchTests();

    LicenseStatusResponse before = service.status();
    assertEquals(false, before.branchLicensed());
    assertEquals(1, before.branchSlotCount());
    assertEquals(2, before.nextBranchSeat());

    LicenseStatusResponse after = service.unlock(signBranch(BRANCH_NONCE, 2));
    assertEquals(true, after.branchLicensed());
    assertEquals(2, after.branchSlotCount());
    assertEquals(3, after.nextBranchSeat());
    assertEquals(LicensePhase.UNLOCKED, after.state());

    MasterCabang slot002 = cabangByKode.get("002");
    assertNotNull(slot002);
    assertNull(slot002.getNama());
    assertEquals(false, slot002.isAktif());
    assertEquals(1, branchRedeems.size());
    assertEquals(2, branchRedeems.get(0).getSeat());
  }

  @Test
  void branchRedeemSeat2AgainRejectedUntilSeat3() throws Exception {
    unlockCoreForBranchTests();
    service.unlock(signBranch(BRANCH_NONCE, 2));

    ApiException reusedSeat =
        assertThrows(ApiException.class, () -> service.unlock(signBranch(BRANCH_NONCE_2, 2)));
    assertEquals(HttpStatus.BAD_REQUEST, reusedSeat.getStatus());
    assertTrue(reusedSeat.getMessage().contains("002"));
    assertEquals(2, cabangByKode.size());
    assertEquals(3, service.status().nextBranchSeat());

    LicenseStatusResponse seat3 = service.unlock(signBranch(BRANCH_NONCE_3, 3));
    assertEquals(3, seat3.branchSlotCount());
    assertEquals(4, seat3.nextBranchSeat());
    assertNotNull(cabangByKode.get("003"));
    assertEquals(false, cabangByKode.get("003").isAktif());
  }

  @Test
  void branchRedeemRequiresCoreUnlocked() throws Exception {
    stampTrialAtAnchor();
    setCalendar(LOCK_DAY);

    ApiException ex =
        assertThrows(ApiException.class, () -> service.unlock(signBranch(BRANCH_NONCE, 2)));
    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    assertTrue(ex.getMessage().contains("CORE"));
    assertEquals(1, cabangByKode.size());
  }

  @Test
  void branchRedeemWrongSeatRejected() throws Exception {
    unlockCoreForBranchTests();

    ApiException ex =
        assertThrows(ApiException.class, () -> service.unlock(signBranch(BRANCH_NONCE, 3)));
    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    assertTrue(ex.getMessage().contains("002"));
    assertEquals(1, cabangByKode.size());
  }

  private void unlockCoreForBranchTests() throws Exception {
    stampTrialAtAnchor();
    setCalendar(LOCK_DAY);
    service.unlock(sign(NONCE));
    assertEquals(LicensePhase.UNLOCKED, service.status().state());
  }

  private void stampTrialAtAnchor() {
    row.setFirstLoginAt(ANCHOR_INSTANT);
    row.setFirstLoginBusinessDate(ANCHOR);
    setCalendar(ANCHOR);
    businessDate = ANCHOR;
    assertTrial(service.status());
  }

  private void setCalendar(LocalDate day) {
    wallClock = day.atStartOfDay(LicenseService.ZONE).plusHours(10).toInstant();
  }

  private void assertTrial(LicenseStatusResponse status) {
    assertEquals(LicensePhase.TRIAL, status.state());
    assertTrue(status.trialDisplay());
    assertEquals(false, status.loginBlocked());
    assertRequestCode(status);
  }

  private static void assertRequestCode(LicenseStatusResponse status) {
    assertEquals(REQUEST_CODE.display(), status.requestCode());
  }

  private static String sign(String nonce) throws Exception {
    return sign(nonce, REQUEST_CODE.canonical());
  }

  private static String sign(String nonce, String mid) throws Exception {
    return signRaw(
        "{\"v\":2,\"nbf\":\""
            + formatJakarta(NOT_BEFORE)
            + "\",\"exp\":\""
            + formatJakarta(EXPIRES)
            + "\",\"nonce\":\""
            + nonce
            + "\",\"mid\":\""
            + mid
            + "\"}");
  }

  private static String signBranch(String nonce, int seat) throws Exception {
    return signRaw(
        "{\"v\":2,\"nbf\":\""
            + formatJakarta(NOT_BEFORE)
            + "\",\"exp\":\""
            + formatJakarta(EXPIRES)
            + "\",\"nonce\":\""
            + nonce
            + "\",\"mid\":\""
            + REQUEST_CODE.canonical()
            + "\",\"kind\":\"BRANCH\",\"seat\":"
            + seat
            + "}");
  }

  private static String signRaw(String json) throws Exception {
    byte[] payload = json.getBytes(StandardCharsets.UTF_8);
    Signature signature = Signature.getInstance("SHA256withRSA");
    signature.initSign(keys.getPrivate());
    signature.update(payload);
    Base64.Encoder encoder = Base64.getUrlEncoder().withoutPadding();
    return encoder.encodeToString(payload) + "." + encoder.encodeToString(signature.sign());
  }

  private static String formatJakarta(Instant instant) {
    return OffsetDateTime.ofInstant(instant, ZoneOffset.ofHours(7))
        .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
  }

  @SuppressWarnings("unchecked")
  private static <T> T proxy(Class<T> type, Handler handler) {
    return (T)
        Proxy.newProxyInstance(
            type.getClassLoader(),
            new Class<?>[] {type},
            (proxy, method, args) -> handler.invoke(method, args));
  }

  @FunctionalInterface
  private interface Handler {
    Object invoke(Method method, Object[] args) throws Throwable;
  }

  private final class StubSystemDate extends SystemDateService {
    private StubSystemDate() {
      super(null);
    }

    @Override
    public LocalDate current() {
      return businessDate;
    }
  }

  /** Stub tanpa Mockito (JDK 27 / agent attach sering gagal). */
  private static final class RecordingFactoryWipe extends FactoryWipeService {
    private int wipeCount;

    private RecordingFactoryWipe() {
      super(null, null, null);
    }

    @Override
    public void wipeForLicenseUnlocked() {
      wipeCount++;
    }
  }
}
