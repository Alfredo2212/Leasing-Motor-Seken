package com.motokredit.license;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.motokredit.common.web.ApiException;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.license.domain.LicenseState;
import com.motokredit.license.repo.LicenseStateRepository;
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

  private static final LocalDate ANCHOR = LocalDate.of(2026, 11, 5);
  private static final LocalDate DAY_BEFORE_LOCK = LocalDate.of(2026, 12, 4);
  private static final LocalDate LOCK_DAY = LocalDate.of(2026, 12, 5);
  private static final String NONCE = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefg";
  private static final String OTHER_NONCE = "SECONDNONCESECONDNONCESECONDNONCE12";
  private static final Instant NOT_BEFORE = Instant.parse("2026-11-05T01:00:00Z");
  private static final Instant EXPIRES = NOT_BEFORE.plus(Duration.ofHours(1));
  private static final LicenseRequestCode REQUEST_CODE = new LicenseRequestCode("unit-test-machine");
  private static final String FOREIGN_CODE = new LicenseRequestCode("foreign-pc").canonical();

  private static KeyPair keys;

  private LicenseState row;
  private LocalDate businessDate;
  private LicenseService service;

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
    Clock clock = Clock.fixed(NOT_BEFORE.plus(Duration.ofMinutes(30)), LicenseTokenVerifier.JAKARTA);
    service =
        new LicenseService(
            repository,
            new StubSystemDate(),
            new LicenseTokenVerifier(keys.getPublic(), clock),
            REQUEST_CODE);
  }

  @Test
  void anchorStampsOnceAndTrialLocksOnAnniversary() {
    LicenseStatusResponse before = service.status();
    assertEquals(LicensePhase.PRE_TRIAL, before.state());
    assertEquals(false, before.trialDisplay());
    assertEquals(false, before.loginBlocked());
    assertRequestCode(before);

    service.stampFirstLogin();
    Instant stampedAt = row.getFirstLoginAt();
    assertNotNull(stampedAt);
    assertEquals(ANCHOR, row.getFirstLoginBusinessDate());
    assertTrial(service.status());

    businessDate = DAY_BEFORE_LOCK;
    service.stampFirstLogin();
    assertEquals(stampedAt, row.getFirstLoginAt());
    assertEquals(ANCHOR, row.getFirstLoginBusinessDate());
    assertTrial(service.status());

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
  void partialAnchorKeepsExistingBusinessDate() {
    row.setFirstLoginBusinessDate(ANCHOR);
    businessDate = LOCK_DAY;

    service.stampFirstLogin();

    assertNotNull(row.getFirstLoginAt());
    assertEquals(ANCHOR, row.getFirstLoginBusinessDate());
    assertEquals(LicensePhase.LOCKED, service.status().state());

    Instant stampedAt = row.getFirstLoginAt();
    businessDate = LOCK_DAY.plusDays(3);
    service.stampFirstLogin();
    assertEquals(stampedAt, row.getFirstLoginAt());
    assertEquals(ANCHOR, row.getFirstLoginBusinessDate());
  }

  @Test
  void unlockStaysUnlockedAfterTheTrialMonth() throws Exception {
    row.setFirstLoginAt(Instant.parse("2026-11-05T01:00:00Z"));
    row.setFirstLoginBusinessDate(ANCHOR);
    businessDate = LOCK_DAY;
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

    businessDate = LOCK_DAY.plusYears(2);
    LicenseStatusResponse later = service.status();
    assertEquals(LicensePhase.UNLOCKED, later.state());
    assertEquals(false, later.trialDisplay());
    assertEquals(false, later.loginBlocked());

    LicenseStatusResponse again = service.unlock(sign(OTHER_NONCE));
    assertEquals(LicensePhase.UNLOCKED, again.state());
    assertEquals(unlockedAt, row.getUnlockedAt());
    assertEquals(NONCE, row.getRedeemedNonce());
    assertEquals(REQUEST_CODE.canonical(), row.getBoundMachineCode());
  }

  @Test
  void foreignCodeIsRejectedWithoutChangingTheRow() throws Exception {
    row.setFirstLoginAt(Instant.parse("2026-11-05T01:00:00Z"));
    row.setFirstLoginBusinessDate(ANCHOR);
    businessDate = LOCK_DAY;
    assertNotEquals(REQUEST_CODE.canonical(), FOREIGN_CODE);

    ApiException foreign =
        assertThrows(ApiException.class, () -> service.unlock(sign(NONCE, FOREIGN_CODE)));
    assertEquals(HttpStatus.BAD_REQUEST, foreign.getStatus());
    assertEquals("Token lisensi tidak untuk komputer ini.", foreign.getMessage());
    assertNull(row.getUnlockedAt());
    assertNull(row.getBoundMachineCode());
    assertEquals(LicensePhase.LOCKED, service.status().state());
    assertRequestCode(service.status());

    service.unlock(sign(NONCE));
    Instant unlockedAt = row.getUnlockedAt();
    ApiException afterUnlock =
        assertThrows(ApiException.class, () -> service.unlock(sign(OTHER_NONCE, FOREIGN_CODE)));
    assertEquals("Token lisensi tidak untuk komputer ini.", afterUnlock.getMessage());
    assertEquals(unlockedAt, row.getUnlockedAt());
    assertEquals(NONCE, row.getRedeemedNonce());
    assertEquals(REQUEST_CODE.canonical(), row.getBoundMachineCode());
    assertEquals(LicensePhase.UNLOCKED, service.status().state());
  }

  @Test
  void copiedUnlockFromAnotherCodeIsLockedUntilMatchingToken() throws Exception {
    Instant copiedAt = Instant.parse("2026-10-01T00:00:00Z");
    row.setFirstLoginAt(Instant.parse("2026-11-05T01:00:00Z"));
    row.setFirstLoginBusinessDate(ANCHOR);
    row.setUnlockedAt(copiedAt);
    row.setRedeemedNonce(NONCE);
    row.setBoundMachineCode(FOREIGN_CODE);
    businessDate = ANCHOR;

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

    LicenseStatusResponse unlocked = service.unlock(sign(OTHER_NONCE));
    assertEquals(LicensePhase.UNLOCKED, unlocked.state());
    assertEquals(false, unlocked.loginBlocked());
    assertRequestCode(unlocked);
    assertEquals(REQUEST_CODE.canonical(), row.getBoundMachineCode());
    assertEquals(OTHER_NONCE, row.getRedeemedNonce());
    assertNotEquals(copiedAt, row.getUnlockedAt());
  }

  @Test
  void badTokenDoesNotSetUnlockedAt() {
    row.setFirstLoginAt(Instant.parse("2026-11-05T01:00:00Z"));
    row.setFirstLoginBusinessDate(ANCHOR);
    businessDate = LOCK_DAY;

    ApiException ex = assertThrows(ApiException.class, () -> service.unlock("bukan-token"));
    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    assertNull(row.getUnlockedAt());
    assertNull(row.getRedeemedNonce());
    assertEquals(LicensePhase.LOCKED, service.status().state());
  }

  @Test
  void reusedNonceWhileLockedIsRejected() throws Exception {
    row.setFirstLoginAt(Instant.parse("2026-11-05T01:00:00Z"));
    row.setFirstLoginBusinessDate(ANCHOR);
    row.setRedeemedNonce(NONCE);
    businessDate = LOCK_DAY;

    ApiException ex = assertThrows(ApiException.class, () -> service.unlock(sign(NONCE)));
    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    assertEquals("Token lisensi sudah pernah digunakan.", ex.getMessage());
    assertNull(row.getUnlockedAt());
    assertEquals(NONCE, row.getRedeemedNonce());
    assertEquals(LicensePhase.LOCKED, service.status().state());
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
