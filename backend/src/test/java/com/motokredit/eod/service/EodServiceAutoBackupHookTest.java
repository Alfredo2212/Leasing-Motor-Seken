package com.motokredit.eod.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.motokredit.accounting.service.NeracaService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.backup.service.AutoDatabaseBackupService;
import com.motokredit.common.web.ApiException;
import com.motokredit.eod.repo.EodRunRepository;
import com.motokredit.eod.web.dto.EodMutationResponse;
import com.motokredit.license.service.LicenseService;
import com.motokredit.master.parameter.service.ParameterService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.http.HttpStatus;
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
  @Mock AmortisasiBiayaService amortisasiBiayaService;
  @Mock AmortisasiInventarisBddService amortisasiInventarisBddService;
  @Mock TunggakDendaKolService tunggakDendaKolService;
  @Mock PpkaEodService ppkaEodService;
  @Mock SnapshotAngsuranService snapshotAngsuranService;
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
            amortisasiBiayaService,
            amortisasiInventarisBddService,
            tunggakDendaKolService,
            ppkaEodService,
            snapshotAngsuranService,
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
    verify(systemDateService).endEodBusy();
  }
}
