package com.motokredit.license;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.motokredit.common.web.ApiException;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.license.domain.LicenseState;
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
import java.util.Base64;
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
  private static final Instant NOT_BEFORE = Instant.parse("2026-11-05T01:00:00Z");
  private static final Instant EXPIRES = NOT_BEFORE.plus(Duration.ofHours(1));
  private static final LicenseRequestCode REQUEST_CODE = new LicenseRequestCode("unit-test-machine");
  private static final String FOREIGN_CODE = new LicenseRequestCode("foreign-pc").canonical();

  private static KeyPair keys;

  private LicenseState row;
  private LocalDate businessDate;
  private Instant wallClock;
  private LicenseService service;
  private FactoryWipeService factoryWipeService;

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
    factoryWipeService = mock(FactoryWipeService.class);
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
    service =
        new LicenseService(
            repository,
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
    verifyNoInteractions(factoryWipeService);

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
    verify(factoryWipeService, times(1)).wipeForLicenseExpired();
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
    verify(factoryWipeService, never()).wipeForLicenseExpired();

    setCalendar(LOCK_DAY);
    assertEquals(LicensePhase.LOCKED, service.status().state());
    verify(factoryWipeService, times(1)).wipeForLicenseExpired();
  }

  @Test
  void sixSuccessfulEodStayTrialSeventhLocksAndExpireWipes() {
    stampTrialAtAnchor();
    assertEquals(0, row.getSuccessfulEodCount());

    for (int i = 1; i <= 6; i++) {
      service.recordSuccessfulEod();
      assertEquals(i, row.getSuccessfulEodCount());
      assertTrial(service.status());
    }
    verify(factoryWipeService, never()).wipeForLicenseExpired();

    // Increment saja — wipe ditunda (EOD/cascade harus commit dulu).
    service.recordSuccessfulEod();
    assertEquals(7, row.getSuccessfulEodCount());
    verify(factoryWipeService, never()).wipeForLicenseExpired();

    service.expireTrialIfNeeded();
    verify(factoryWipeService, times(1)).wipeForLicenseExpired();

    LicenseStatusResponse locked = service.status();
    assertEquals(LicensePhase.LOCKED, locked.state());
    assertTrue(locked.loginBlocked());
    // expireTrialIfNeeded + status (idempotent wipe).
    verify(factoryWipeService, times(2)).wipeForLicenseExpired();
    verify(factoryWipeService, never()).wipeForLicenseUnlocked();
  }

  @Test
  void eitherLockerAloneLocks() {
    stampTrialAtAnchor();

    setCalendar(DAY_2);
    row.setSuccessfulEodCount(7);
    assertEquals(LicensePhase.LOCKED, service.status().state());
    verify(factoryWipeService, times(1)).wipeForLicenseExpired();

    row.setSuccessfulEodCount(0);
    assertTrial(service.status());

    setCalendar(LOCK_DAY);
    assertEquals(LicensePhase.LOCKED, service.status().state());
    verify(factoryWipeService, times(2)).wipeForLicenseExpired();
  }

  @Test
  void unlockFromLockedWipesAndWinsOverBothLockers() throws Exception {
    stampTrialAtAnchor();
    row.setSuccessfulEodCount(7);
    setCalendar(LOCK_DAY);
    assertEquals(LicensePhase.LOCKED, service.status().state());
    verify(factoryWipeService, times(1)).wipeForLicenseExpired();

    LicenseStatusResponse unlocked = service.unlock(sign(NONCE));
    assertEquals(LicensePhase.UNLOCKED, unlocked.state());
    assertEquals(false, unlocked.trialDisplay());
    assertEquals(false, unlocked.loginBlocked());
    assertRequestCode(unlocked);
    Instant unlockedAt = row.getUnlockedAt();
    assertNotNull(unlockedAt);
    assertEquals(NONCE, row.getRedeemedNonce());
    assertEquals(REQUEST_CODE.canonical(), row.getBoundMachineCode());
    verify(factoryWipeService, times(1)).wipeForLicenseUnlocked();

    setCalendar(LOCK_DAY.plusYears(2));
    row.setSuccessfulEodCount(99);
    LicenseStatusResponse later = service.status();
    assertEquals(LicensePhase.UNLOCKED, later.state());
    assertEquals(false, later.trialDisplay());
    assertEquals(false, later.loginBlocked());
    verify(factoryWipeService, times(1)).wipeForLicenseExpired();

    LicenseStatusResponse again = service.unlock(sign(OTHER_NONCE));
    assertEquals(LicensePhase.UNLOCKED, again.state());
    assertEquals(unlockedAt, row.getUnlockedAt());
    assertEquals(NONCE, row.getRedeemedNonce());
    assertEquals(REQUEST_CODE.canonical(), row.getBoundMachineCode());
    verify(factoryWipeService, times(1)).wipeForLicenseUnlocked();
  }

  @Test
  void unlockWhileStillTrialWipesAndBecomesUnlocked() throws Exception {
    stampTrialAtAnchor();
    assertTrial(service.status());
    verify(factoryWipeService, never()).wipeForLicenseExpired();

    LicenseStatusResponse unlocked = service.unlock(sign(NONCE));
    assertEquals(LicensePhase.UNLOCKED, unlocked.state());
    assertEquals(false, unlocked.loginBlocked());
    assertNotNull(row.getUnlockedAt());
    verify(factoryWipeService, times(1)).wipeForLicenseUnlocked();
    verify(factoryWipeService, never()).wipeForLicenseExpired();
  }

  @Test
  void recordSuccessfulEodSkippedWhenAlreadyUnlocked() throws Exception {
    stampTrialAtAnchor();
    service.unlock(sign(NONCE));
    assertEquals(0, row.getSuccessfulEodCount());
    verify(factoryWipeService, times(1)).wipeForLicenseUnlocked();

    service.recordSuccessfulEod();
    assertEquals(0, row.getSuccessfulEodCount());
    assertEquals(LicensePhase.UNLOCKED, service.status().state());
    verify(factoryWipeService, never()).wipeForLicenseExpired();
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
    verify(factoryWipeService, never()).wipeForLicenseExpired();
    verify(factoryWipeService, never()).wipeForLicenseUnlocked();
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
    verify(factoryWipeService, never()).wipeForLicenseExpired();

    setCalendar(LOCK_DAY.plusDays(3));
    businessDate = LOCK_DAY.plusDays(3);
    service.stampFirstLogin();
    assertEquals(stampedAt, row.getFirstLoginAt());
    assertEquals(ANCHOR, row.getFirstLoginBusinessDate());
    assertEquals(LicensePhase.LOCKED, service.status().state());
    verify(factoryWipeService, times(1)).wipeForLicenseExpired();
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
    verify(factoryWipeService, never()).wipeForLicenseUnlocked();
    verify(factoryWipeService, times(2)).wipeForLicenseExpired();

    service.unlock(sign(NONCE));
    Instant unlockedAt = row.getUnlockedAt();
    verify(factoryWipeService, times(1)).wipeForLicenseUnlocked();
    ApiException afterUnlock =
        assertThrows(ApiException.class, () -> service.unlock(sign(OTHER_NONCE, FOREIGN_CODE)));
    assertEquals("Token lisensi tidak untuk komputer ini.", afterUnlock.getMessage());
    assertEquals(unlockedAt, row.getUnlockedAt());
    assertEquals(NONCE, row.getRedeemedNonce());
    assertEquals(REQUEST_CODE.canonical(), row.getBoundMachineCode());
    assertEquals(LicensePhase.UNLOCKED, service.status().state());
    verify(factoryWipeService, times(1)).wipeForLicenseUnlocked();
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
    verify(factoryWipeService, never()).wipeForLicenseExpired();

    ApiException reused = assertThrows(ApiException.class, () -> service.unlock(sign(NONCE)));
    assertEquals(HttpStatus.BAD_REQUEST, reused.getStatus());
    assertEquals("Token lisensi sudah pernah digunakan.", reused.getMessage());
    assertEquals(copiedAt, row.getUnlockedAt());
    assertEquals(NONCE, row.getRedeemedNonce());
    assertEquals(FOREIGN_CODE, row.getBoundMachineCode());
    assertEquals(LicensePhase.LOCKED, service.status().state());
    verify(factoryWipeService, never()).wipeForLicenseUnlocked();

    LicenseStatusResponse unlocked = service.unlock(sign(OTHER_NONCE));
    assertEquals(LicensePhase.UNLOCKED, unlocked.state());
    assertEquals(false, unlocked.loginBlocked());
    assertRequestCode(unlocked);
    assertEquals(REQUEST_CODE.canonical(), row.getBoundMachineCode());
    assertEquals(OTHER_NONCE, row.getRedeemedNonce());
    assertNotEquals(copiedAt, row.getUnlockedAt());
    verify(factoryWipeService, times(1)).wipeForLicenseUnlocked();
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
    verify(factoryWipeService, never()).wipeForLicenseUnlocked();
    verify(factoryWipeService, times(1)).wipeForLicenseExpired();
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
    verify(factoryWipeService, never()).wipeForLicenseUnlocked();
    verify(factoryWipeService, times(1)).wipeForLicenseExpired();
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
    String json =
        "{\"v\":2,\"nbf\":\""
            + formatJakarta(NOT_BEFORE)
            + "\",\"exp\":\""
            + formatJakarta(EXPIRES)
            + "\",\"nonce\":\""
            + nonce
            + "\",\"mid\":\""
            + mid
            + "\"}";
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
}
