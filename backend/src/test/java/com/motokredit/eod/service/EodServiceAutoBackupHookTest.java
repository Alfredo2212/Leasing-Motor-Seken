package com.motokredit.eod.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.motokredit.accounting.service.NeracaService;
import com.motokredit.accounting.web.dto.NeracaCheckResponse;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.backup.service.AutoDatabaseBackupService;
import com.motokredit.common.web.ApiException;
import com.motokredit.eod.domain.EodRun;
import com.motokredit.eod.repo.EodRunRepository;
import com.motokredit.eod.web.dto.EodMutationResponse;
import com.motokredit.license.service.LicenseService;
import com.motokredit.master.parameter.service.ParameterService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.SimpleTransactionStatus;

/**
 * Hook auto-backup SOD/EOD: gagal backup → mutasi hari tidak dijalankan; skip lisensi diuji di
 * {@link com.motokredit.backup.service.AutoDatabaseBackupServiceImplTest}.
 */
class EodServiceAutoBackupHookTest {

  @Mock SystemDateService systemDateService;
  @Mock EodRunRepository eodRunRepository;
  @Mock AutoDebetService autoDebetService;
  @Mock EodCloseoutService eodCloseoutService;
  @Mock AmortisasiBiayaService amortisasiBiayaService;
  @Mock AmortisasiInventarisBddService amortisasiInventarisBddService;
  @Mock TunggakDendaKolService tunggakDendaKolService;
  @Mock PpkaEodService ppkaEodService;
  @Mock SnapshotAngsuranService snapshotAngsuranService;
  @Mock KasKasanahDenominasiEodSnapshotService denominasiEodSnapshotService;
  @Mock EodFailureRecorder failureRecorder;
  @Mock NeracaService neracaService;
  @Mock ParameterService parameterService;
  @Mock LabaRugiPenutupanService labaRugiPenutupanService;
  @Mock LicenseService licenseService;
  @Mock AutoDatabaseBackupService autoDatabaseBackupService;
  @Mock PlatformTransactionManager transactionManager;

  private EodService eodService;
  private UserAccount user;

  @BeforeEach
  void setUp() {
    MockitoAnnotations.openMocks(this);
    when(transactionManager.getTransaction(any(TransactionDefinition.class)))
        .thenReturn(new SimpleTransactionStatus());
    eodService =
        new EodService(
            systemDateService,
            eodRunRepository,
            autoDebetService,
            eodCloseoutService,
            amortisasiBiayaService,
            amortisasiInventarisBddService,
            tunggakDendaKolService,
            ppkaEodService,
            snapshotAngsuranService,
            denominasiEodSnapshotService,
            failureRecorder,
            neracaService,
            parameterService,
            labaRugiPenutupanService,
            licenseService,
            autoDatabaseBackupService,
            transactionManager);
    user = new UserAccount();
  }

  @Test
  void startOfDayBlockedWhenAutoBackupFails() {
    LocalDate day = LocalDate.of(2026, 11, 10);
    when(systemDateService.current()).thenReturn(day);
    when(systemDateService.isOpen()).thenReturn(false);
    doThrow(
            new ApiException(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Start of Day dibatalkan: auto-backup database gagal. Perintah pg_dump tidak ditemukan."))
        .when(autoDatabaseBackupService)
        .backupBeforeStartOfDay(any(LocalDateTime.class));

    ApiException ex = assertThrows(ApiException.class, () -> eodService.startOfDay(user));

    assertTrue(ex.getMessage().contains("auto-backup database gagal"));
    verify(systemDateService, never()).openDay();
    verify(labaRugiPenutupanService, never()).runIfJanuaryFirst(any(), any());
  }

  @Test
  void startOfDayRunsBackupBeforeOpen() {
    LocalDate day = LocalDate.of(2026, 11, 10);
    when(systemDateService.current()).thenReturn(day);
    when(systemDateService.isOpen()).thenReturn(false);
    when(systemDateService.openDay()).thenReturn(day);
    when(neracaService.check()).thenReturn(null);
    when(autoDatabaseBackupService.backupBeforeStartOfDay(any(LocalDateTime.class)))
        .thenReturn(null);

    EodMutationResponse resp = eodService.startOfDay(user);

    assertEquals("SOD_SUCCESS", resp.status());
    verify(autoDatabaseBackupService).backupBeforeStartOfDay(any(LocalDateTime.class));
    verify(systemDateService).openDay();
  }

  @Test
  void endOfDayBlockedWhenAutoBackupFails() {
    LocalDate day = LocalDate.of(2026, 11, 10);
    when(systemDateService.tryBeginEodBusy()).thenReturn(true);
    when(systemDateService.current()).thenReturn(day);
    when(systemDateService.isOpen()).thenReturn(true);
    when(eodRunRepository.existsByBusinessDateAndStatus(any(), any())).thenReturn(false);
    doThrow(
            new ApiException(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "End of Day dibatalkan: auto-backup database gagal. Ruang disk tidak cukup."))
        .when(autoDatabaseBackupService)
        .backupBeforeEndOfDay(any(LocalDateTime.class));

    EodMutationResponse resp = eodService.run(user);

    assertEquals("FAILED", resp.status());
    assertTrue(resp.message().contains("auto-backup database gagal"));
    assertTrue(resp.errorMessage().contains("Ruang disk tidak cukup"));
    verify(autoDebetService, never()).run(any());
    verify(denominasiEodSnapshotService, never()).run(any());
    verify(denominasiEodSnapshotService, never()).persist(any());
    verify(licenseService, never()).recordSuccessfulEod();
    verify(systemDateService).endEodBusy();
  }

  @Test
  void cascadeHolidayCreatesMultipleEndOfDayBackups() {
    LocalDate openDay = LocalDate.of(2026, 11, 10);
    LocalDate holiday = LocalDate.of(2026, 11, 11);
    LocalDate nextWorkday = LocalDate.of(2026, 11, 12);
    AtomicReference<LocalDate> current = new AtomicReference<>(openDay);

    when(systemDateService.tryBeginEodBusy()).thenReturn(true);
    when(systemDateService.current()).thenAnswer(inv -> current.get());
    when(systemDateService.isOpen()).thenReturn(true);
    when(eodRunRepository.existsByBusinessDateAndStatus(any(), any())).thenReturn(false);
    when(parameterService.isLibur(holiday)).thenReturn(true);
    when(parameterService.isLibur(nextWorkday)).thenReturn(false);
    when(autoDatabaseBackupService.backupBeforeStartOfDay(any(LocalDateTime.class)))
        .thenReturn(null);
    when(autoDatabaseBackupService.backupBeforeEndOfDay(any(LocalDateTime.class))).thenReturn(null);
    when(systemDateService.openDay())
        .thenAnswer(
            inv -> {
              current.set(holiday);
              return holiday;
            });
    stubSuccessfulEodPipeline(current);

    EodMutationResponse resp = eodService.run(user);

    assertEquals(EodRun.STATUS_SUCCESS, resp.status());
    // Hari OPEN + 1 hari libur cascade → 2× backup-eod + 1× backup-sod di cascade.
    verify(autoDatabaseBackupService, times(2)).backupBeforeEndOfDay(any(LocalDateTime.class));
    verify(autoDatabaseBackupService, times(1)).backupBeforeStartOfDay(any(LocalDateTime.class));
    verify(autoDebetService, times(2)).run(any(LocalDate.class));
    verify(denominasiEodSnapshotService, times(2)).run(any(LocalDate.class));
    verify(denominasiEodSnapshotService, times(2)).persist(any());
    verify(licenseService, times(2)).recordSuccessfulEod();
    verify(systemDateService).endEodBusy();
    assertEquals(nextWorkday, current.get());
  }

  @Test
  void cascadeBlockedWhenHolidayEndOfDayBackupFails() {
    LocalDate openDay = LocalDate.of(2026, 11, 10);
    LocalDate holiday = LocalDate.of(2026, 11, 11);
    AtomicReference<LocalDate> current = new AtomicReference<>(openDay);

    when(systemDateService.tryBeginEodBusy()).thenReturn(true);
    when(systemDateService.current()).thenAnswer(inv -> current.get());
    when(systemDateService.isOpen()).thenReturn(true);
    when(eodRunRepository.existsByBusinessDateAndStatus(any(), any())).thenReturn(false);
    when(parameterService.isLibur(holiday)).thenReturn(true);
    when(autoDatabaseBackupService.backupBeforeStartOfDay(any(LocalDateTime.class)))
        .thenReturn(null);
    when(autoDatabaseBackupService.backupBeforeEndOfDay(any(LocalDateTime.class)))
        .thenReturn(null)
        .thenThrow(
            new ApiException(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "End of Day dibatalkan: auto-backup database gagal. Ruang disk tidak cukup."));
    when(systemDateService.openDay())
        .thenAnswer(
            inv -> {
              current.set(holiday);
              return holiday;
            });
    stubSuccessfulEodPipeline(current);

    EodMutationResponse resp = eodService.run(user);

    assertEquals(EodRun.STATUS_FAILED, resp.status());
    assertTrue(resp.message().contains("auto-backup database gagal"));
    verify(autoDatabaseBackupService, times(2)).backupBeforeEndOfDay(any(LocalDateTime.class));
    verify(autoDebetService, times(1)).run(eq(openDay));
    verify(autoDebetService, never()).run(eq(holiday));
    verify(licenseService).recordSuccessfulEod();
    verify(systemDateService).endEodBusy();
  }

  private void stubSuccessfulEodPipeline(AtomicReference<LocalDate> current) {
    AtomicLong runIds = new AtomicLong(1L);
    NeracaCheckResponse neraca =
        new NeracaCheckResponse(
            BigDecimal.ONE,
            BigDecimal.ONE,
            BigDecimal.ZERO,
            BigDecimal.ZERO,
            BigDecimal.ZERO,
            BigDecimal.ZERO,
            BigDecimal.ZERO,
            true);

    when(autoDebetService.run(any(LocalDate.class)))
        .thenReturn(new AutoDebetService.Result(0, 0, 0, BigDecimal.ZERO, List.of()));
    when(eodCloseoutService.run(any(LocalDate.class)))
        .thenReturn(new EodCloseoutService.Result(0, 0, 0));
    when(amortisasiBiayaService.run(any(LocalDate.class)))
        .thenReturn(new AmortisasiBiayaService.Result(0, 0, 0, BigDecimal.ZERO, List.of()));
    when(amortisasiInventarisBddService.run(any(LocalDate.class)))
        .thenReturn(
            new AmortisasiInventarisBddService.Result(
                0, 0, BigDecimal.ZERO, List.of(), List.of()));
    when(tunggakDendaKolService.run(any(LocalDate.class)))
        .thenReturn(new TunggakDendaKolService.Result(0, 0, 0, 0, 0, BigDecimal.ZERO));
    when(ppkaEodService.run(any(LocalDate.class)))
        .thenReturn(new PpkaEodService.Result(0, 0, BigDecimal.ZERO, List.of()));
    when(snapshotAngsuranService.run(any(LocalDate.class)))
        .thenReturn(new SnapshotAngsuranService.Result(0, 0, List.of(), 0, List.of(), List.of()));
    when(denominasiEodSnapshotService.run(any(LocalDate.class)))
        .thenReturn(new KasKasanahDenominasiEodSnapshotService.Result(0, 0, 0, List.of()));
    when(neracaService.requireBalanced()).thenReturn(neraca);
    when(neracaService.check()).thenReturn(neraca);
    when(systemDateService.advanceOneDayAndClose())
        .thenAnswer(
            inv -> {
              LocalDate next = current.get().plusDays(1);
              current.set(next);
              return next;
            });
    doAnswer(
            inv -> {
              EodRun run = inv.getArgument(0);
              ReflectionTestUtils.setField(run, "id", runIds.getAndIncrement());
              return run;
            })
        .when(eodRunRepository)
        .save(any(EodRun.class));
  }
}
