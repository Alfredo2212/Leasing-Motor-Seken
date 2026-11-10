package com.motokredit.license;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.motokredit.eod.domain.SystemBusinessDate;
import com.motokredit.license.domain.LicenseState;
import com.motokredit.license.repo.LicenseStateRepository;
import com.motokredit.license.service.FactoryWipeService;
import com.motokredit.license.service.LicenseService;
import jakarta.persistence.EntityManager;
import java.sql.Date;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.stubbing.Answer;
import org.springframework.jdbc.core.JdbcTemplate;

@ExtendWith(MockitoExtension.class)
class FactoryWipeServiceTest {

  private static final LocalDate SERVER_TODAY = LocalDate.of(2026, 11, 15);
  private static final LocalDate OLD_BIZ = LocalDate.of(2026, 11, 20);
  private static final Instant FIRST_LOGIN =
      LocalDate.of(2026, 11, 5).atStartOfDay(LicenseService.ZONE).toInstant();

  @Mock private JdbcTemplate jdbc;
  @Mock private LicenseStateRepository licenseStateRepository;
  @Mock private EntityManager entityManager;

  private LicenseState license;
  private FactoryWipeService service;

  private final AtomicInteger userCount = new AtomicInteger(3);
  private final AtomicBoolean saPresent = new AtomicBoolean(false);
  private final AtomicReference<LocalDate> businessDate = new AtomicReference<>(OLD_BIZ);
  private final AtomicReference<String> dayStatus =
      new AtomicReference<>(SystemBusinessDate.DAY_CLOSED);
  private final AtomicBoolean truncated = new AtomicBoolean(false);
  private final AtomicBoolean saInserted = new AtomicBoolean(false);

  @BeforeEach
  void setUp() {
    license = new LicenseState();
    license.setFirstLoginAt(FIRST_LOGIN);
    license.setFirstLoginBusinessDate(LocalDate.of(2026, 11, 5));
    license.setSuccessfulEodCount(7);

    lenient()
        .when(licenseStateRepository.findById(LicenseState.SINGLETON_ID))
        .thenReturn(Optional.of(license));

    Answer<Integer> updateAnswer =
        invocation -> {
          String sql = invocation.getArgument(0);
          String upper = sql.toUpperCase(Locale.ROOT);
          if (upper.contains("UPDATE SYSTEM_BUSINESS_DATE")) {
            Object[] bind = bindArgs(invocation.getArguments());
            if (bind.length >= 2) {
              if (bind[0] instanceof Date date) {
                businessDate.set(date.toLocalDate());
              }
              dayStatus.set(String.valueOf(bind[1]));
            }
          }
          return 1;
        };

    lenient().doAnswer(updateAnswer).when(jdbc).update(anyString());
    lenient().doAnswer(updateAnswer).when(jdbc).update(anyString(), any(Object[].class));

    lenient()
        .doAnswer(
            invocation -> {
              String sql = invocation.getArgument(0);
              if (sql.toUpperCase(Locale.ROOT).startsWith("TRUNCATE")) {
                truncated.set(true);
                userCount.set(0);
                saPresent.set(false);
              }
              return null;
            })
        .when(jdbc)
        .execute(anyString());

    Answer<Object> queryAnswer =
        invocation -> {
          String sql = invocation.getArgument(0);
          Class<?> type = invocation.getArgument(1);
          String upper = sql.toUpperCase(Locale.ROOT);
          if (upper.contains("INSERT INTO USERS") && upper.contains("RETURNING")) {
            saInserted.set(true);
            userCount.set(1);
            saPresent.set(true);
            return 42L;
          }
          if (upper.contains("LICENSE_STATE")) {
            return 1L;
          }
          if (upper.contains("FROM USERS WHERE USERNAME")) {
            return saPresent.get() ? 1L : 0L;
          }
          if (upper.contains("FROM USERS")) {
            return (long) userCount.get();
          }
          if (upper.contains("SELECT DAY_STATUS")) {
            return type.cast(dayStatus.get());
          }
          if (upper.contains("SELECT BUSINESS_DATE")) {
            return type.cast(businessDate.get());
          }
          throw new UnsupportedOperationException("Unexpected SQL: " + sql);
        };

    lenient().when(jdbc.queryForObject(anyString(), any(Class.class))).thenAnswer(queryAnswer);
    lenient()
        .when(jdbc.queryForObject(anyString(), any(Class.class), any(Object[].class)))
        .thenAnswer(queryAnswer);

    Clock clock =
        Clock.fixed(
            SERVER_TODAY.atStartOfDay(LicenseService.ZONE).plusHours(10).toInstant(),
            LicenseService.ZONE);
    service = new FactoryWipeService(jdbc, licenseStateRepository, entityManager, clock);
  }

  @Test
  void expireWipePreservesLicenseAnchorsClearsUsersResetsBusinessDate() {
    service.wipeForLicenseExpired();

    assertEquals(FIRST_LOGIN, license.getFirstLoginAt());
    assertEquals(LocalDate.of(2026, 11, 5), license.getFirstLoginBusinessDate());
    assertEquals(7, license.getSuccessfulEodCount());
    assertNull(license.getUnlockedAt());
    assertEquals(0, userCount.get());
    assertFalse(saPresent.get());
    assertEquals(SERVER_TODAY, businessDate.get());
    assertEquals(SystemBusinessDate.DAY_OPEN, dayStatus.get());
    assertTrue(truncated.get());
    assertFalse(saInserted.get());
    verify(entityManager).clear();
    verify(jdbc, never())
        .queryForObject(contains("INSERT INTO users"), eq(Long.class), any(), any(), any());
  }

  @Test
  void expireWipeIsNoOpWhenUsersAlreadyEmpty() {
    userCount.set(0);

    service.wipeForLicenseExpired();

    assertFalse(truncated.get());
    assertEquals(OLD_BIZ, businessDate.get());
    assertEquals(SystemBusinessDate.DAY_CLOSED, dayStatus.get());
    verify(entityManager, never()).clear();
    verify(jdbc, never()).execute(anyString());
  }

  @Test
  void unlockWipePreservesUnlockedAnchorsAndReseedsSa() {
    Instant unlockedAt = Instant.parse("2026-11-15T03:00:00Z");
    license.setUnlockedAt(unlockedAt);
    license.setRedeemedNonce("NONCE123");
    license.setBoundMachineCode("LOCALMACHINECODE00000001");

    service.wipeForLicenseUnlocked();

    assertEquals(FIRST_LOGIN, license.getFirstLoginAt());
    assertEquals(7, license.getSuccessfulEodCount());
    assertEquals(unlockedAt, license.getUnlockedAt());
    assertEquals("NONCE123", license.getRedeemedNonce());
    assertEquals("LOCALMACHINECODE00000001", license.getBoundMachineCode());
    assertEquals(1, userCount.get());
    assertTrue(saPresent.get());
    assertTrue(saInserted.get());
    assertEquals(SERVER_TODAY, businessDate.get());
    assertEquals(SystemBusinessDate.DAY_OPEN, dayStatus.get());
    verify(entityManager).clear();
  }

  private static Object[] bindArgs(Object[] invocationArgs) {
    if (invocationArgs.length >= 2 && invocationArgs[1] instanceof Object[] arr) {
      return arr;
    }
    if (invocationArgs.length <= 1) {
      return new Object[0];
    }
    Object[] bind = new Object[invocationArgs.length - 1];
    System.arraycopy(invocationArgs, 1, bind, 0, bind.length);
    return bind;
  }

  @Test
  void clearTablesDoNotIncludePreservedCatalogsOrLicense() {
    Set<String> clear = new HashSet<>(FactoryWipeService.CLEAR_TABLES);
    assertFalse(clear.contains("license_state"));
    assertFalse(clear.contains("flyway_schema_history"));
    assertFalse(clear.contains("app_meta"));
    assertFalse(clear.contains("chart_of_accounts"));
    assertFalse(clear.contains("wilayah"));
    assertFalse(clear.contains("products"));
    assertFalse(clear.contains("bank_kas"));
    assertFalse(clear.contains("organization_units"));
    assertFalse(clear.contains("master_transaksi_globals"));
    assertFalse(clear.contains("master_pembukuan_globals"));
    assertFalse(clear.contains("master_kredit_jenis_biaya"));
    assertFalse(clear.contains("kolektibilitas"));
    assertFalse(clear.contains("system_business_date"));
    assertTrue(clear.contains("users"));
    assertTrue(clear.contains("journal_entries"));
    assertTrue(clear.contains("loan_contracts"));
    assertTrue(clear.contains("master_transaksi_coa_maps"));
  }
}
