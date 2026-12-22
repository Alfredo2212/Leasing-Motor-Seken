package com.motokredit.eod.service;

import com.motokredit.accounting.service.NeracaService;
import com.motokredit.accounting.web.dto.NeracaCheckResponse;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.backup.service.AutoDatabaseBackupService;
import com.motokredit.cabang.service.RakGateService;
import com.motokredit.common.web.ApiException;
import com.motokredit.eod.domain.EodRun;
import com.motokredit.eod.repo.EodRunRepository;
import com.motokredit.eod.web.dto.EodMutationResponse;
import com.motokredit.eod.web.dto.EodStatusResponse;
import com.motokredit.license.service.LicenseService;
import com.motokredit.master.parameter.service.ParameterService;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.UnexpectedRollbackException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Section 4B.1–4B.5 — Engine EOD: (1) AUTO DEBET + (1b) CLOSEOUT lunas alami + (2) AMORTISASI biaya
 * kredit + Inventaris/BDD +
 * (3)(4) TUNGGAK/DENDA/KOL + (5) PPKA + (6) SNAPSHOT angsuran + (6b) SNAPSHOT denominasi Kas
 * Kasanah → cek neraca → D+1.
 *
 * <p>Cascade libur: setelah EOD sukses, jika tanggal sistem berikutnya libur → SOD + EOD otomatis
 * sampai hari kerja (CLOSED). Tiap hari di-commit terpisah (tanpa rollback hari sebelumnya).
 *
 * <p>SOD 1 Jan: penutupan laba/rugi ke Tahun Lalu dijalankan sebelum hari dibuka (manual maupun
 * cascade).
 *
 * <p>Auto SQL backup (lisensi UNLOCKED saja) dijalankan sebelum setiap SOD/EOD; gagal → hari tidak
 * dibuka/ditutup.
 *
 * <p>Trial dual-lock: penghitung Tutup Hari naik per hari sukses. Habisnya trial hanya mengunci;
 * data tidak dihapus di sini.
 */
@Service
public class EodService {

  private final SystemDateService systemDateService;
  private final EodRunRepository eodRunRepository;
  private final AutoDebetService autoDebetService;
  private final EodCloseoutService eodCloseoutService;
  private final AmortisasiBiayaService amortisasiBiayaService;
  private final AmortisasiInventarisBddService amortisasiInventarisBddService;
  private final TunggakDendaKolService tunggakDendaKolService;
  private final PpkaEodService ppkaEodService;
  private final SnapshotAngsuranService snapshotAngsuranService;
  private final KasKasanahDenominasiEodSnapshotService denominasiEodSnapshotService;
  private final EodFailureRecorder failureRecorder;
  private final NeracaService neracaService;
  private final ParameterService parameterService;
  private final LabaRugiPenutupanService labaRugiPenutupanService;
  private final LicenseService licenseService;
  private final AutoDatabaseBackupService autoDatabaseBackupService;
  private final RakGateService rakGateService;
  private final EodCabangGateService eodCabangGateService;
  private final TransactionTemplate requiresNewTx;

  @Autowired
  public EodService(
      SystemDateService systemDateService,
      EodRunRepository eodRunRepository,
      AutoDebetService autoDebetService,
      EodCloseoutService eodCloseoutService,
      AmortisasiBiayaService amortisasiBiayaService,
      AmortisasiInventarisBddService amortisasiInventarisBddService,
      TunggakDendaKolService tunggakDendaKolService,
      PpkaEodService ppkaEodService,
      SnapshotAngsuranService snapshotAngsuranService,
      KasKasanahDenominasiEodSnapshotService denominasiEodSnapshotService,
      EodFailureRecorder failureRecorder,
      NeracaService neracaService,
      ParameterService parameterService,
      LabaRugiPenutupanService labaRugiPenutupanService,
      LicenseService licenseService,
      AutoDatabaseBackupService autoDatabaseBackupService,
      RakGateService rakGateService,
      EodCabangGateService eodCabangGateService,
      PlatformTransactionManager transactionManager) {
    this.systemDateService = systemDateService;
    this.eodRunRepository = eodRunRepository;
    this.autoDebetService = autoDebetService;
    this.eodCloseoutService = eodCloseoutService;
    this.amortisasiBiayaService = amortisasiBiayaService;
    this.amortisasiInventarisBddService = amortisasiInventarisBddService;
    this.tunggakDendaKolService = tunggakDendaKolService;
    this.ppkaEodService = ppkaEodService;
    this.snapshotAngsuranService = snapshotAngsuranService;
    this.denominasiEodSnapshotService = denominasiEodSnapshotService;
    this.failureRecorder = failureRecorder;
    this.neracaService = neracaService;
    this.parameterService = parameterService;
    this.labaRugiPenutupanService = labaRugiPenutupanService;
    this.licenseService = licenseService;
    this.autoDatabaseBackupService = autoDatabaseBackupService;
    this.rakGateService = rakGateService;
    this.eodCabangGateService = eodCabangGateService;
    this.requiresNewTx = new TransactionTemplate(transactionManager);
    this.requiresNewTx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
  }

  /** Tes tanpa gate RAK / Gate A–C. */
  public EodService(
      SystemDateService systemDateService,
      EodRunRepository eodRunRepository,
      AutoDebetService autoDebetService,
      EodCloseoutService eodCloseoutService,
      AmortisasiBiayaService amortisasiBiayaService,
      AmortisasiInventarisBddService amortisasiInventarisBddService,
      TunggakDendaKolService tunggakDendaKolService,
      PpkaEodService ppkaEodService,
      SnapshotAngsuranService snapshotAngsuranService,
      KasKasanahDenominasiEodSnapshotService denominasiEodSnapshotService,
      EodFailureRecorder failureRecorder,
      NeracaService neracaService,
      ParameterService parameterService,
      LabaRugiPenutupanService labaRugiPenutupanService,
      LicenseService licenseService,
      AutoDatabaseBackupService autoDatabaseBackupService,
      PlatformTransactionManager transactionManager) {
    this(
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
        null,
        null,
        transactionManager);
  }

  @Transactional(readOnly = true)
  public EodStatusResponse status() {
    SystemDateService.DaySnapshot day = systemDateService.snapshot();
    EodStatusResponse.EodRunSummary last =
        eodRunRepository
            .findFirstByOrderByStartedAtDesc()
            .map(
                r ->
                    new EodStatusResponse.EodRunSummary(
                        r.getId(),
                        r.getBusinessDate(),
                        r.getStatus(),
                        r.getStartedAt(),
                        r.getFinishedAt(),
                        r.getErrorMessage()))
            .orElse(null);
    NeracaCheckResponse neraca = neracaService.check();
    return new EodStatusResponse(day.tanggalSistem(), day.dayStatus(), last, neraca);
  }

  /** Start of Day — auto-backup lalu penutupan laba/rugi (jika 1 Jan) lalu buka hari. */
  @Transactional
  public EodMutationResponse startOfDay(UserAccount user) {
    LocalDate before = systemDateService.current();
    if (systemDateService.isOpen()) {
      throw new ApiException(
          HttpStatus.CONFLICT, "Hari sudah dibuka. Start of Day tidak perlu diulang.");
    }
    // Hard fail: backup gagal → hari tetap CLOSED (belum ada mutasi).
    autoDatabaseBackupService.backupBeforeStartOfDay(LocalDateTime.now());
    Long userId = user != null ? user.getId() : null;
    labaRugiPenutupanService.runIfJanuaryFirst(before, userId);
    LocalDate opened = systemDateService.openDay();
    return new EodMutationResponse(
        "Start of Day sukses. Hari operasional "
            + opened
            + " dibuka. Transaksi dan jurnal kembali tersedia.",
        "SOD_SUCCESS",
        before,
        opened,
        null,
        null,
        neracaService.check());
  }

  /**
   * End of Day + cascade libur. Satu request: EOD hari OPEN saat ini, lalu otomatis SOD+EOD untuk
   * setiap tanggal libur berikutnya, berhenti pada hari kerja CLOSED.
   */
  public EodMutationResponse run(UserAccount user) {
    if (!systemDateService.tryBeginEodBusy()) {
      throw new ApiException(HttpStatus.CONFLICT, SystemDateService.MSG_EOD_BUSY);
    }
    try {
      return runCascade(user);
    } finally {
      systemDateService.endEodBusy();
    }
  }

  private EodMutationResponse runCascade(UserAccount user) {
    LocalDate d = systemDateService.current();
    Long userId = user != null ? user.getId() : null;

    if (!systemDateService.isOpen()) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Hari masih tertutup. Lakukan Start of Day terlebih dahulu sebelum End of Day.");
    }

    if (eodRunRepository.existsByBusinessDateAndStatus(d, EodRun.STATUS_SUCCESS)) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Tanggal sistem " + d + " sudah ditutup EOD. Tidak dapat dijalankan ulang.");
    }

    // PHASE 12.1 / 12.3 — Gate RAK + Gate A (tag) sebelum backup / pipeline (Cabang §3.1 / §13.12)
    if (rakGateService != null) {
      rakGateService.requireSemuaUnitAktifLengkap();
    }
    if (eodCabangGateService != null) {
      eodCabangGateService.requireGateA();
    }

    try {
      autoDatabaseBackupService.backupBeforeEndOfDay(LocalDateTime.now());
    } catch (ApiException ex) {
      return backupBlockedResponse(d, ex);
    }

    DayOutcome last = runOneDayInNewTx(d, userId);
    if (!last.success()) {
      return failedResponse(last);
    }

    // Cascade: selama tanggal sistem (CLOSED) adalah libur → SOD (incl. pour 1 Jan) lalu EOD.
    while (parameterService.isLibur(systemDateService.current())) {
      LocalDate holiday = systemDateService.current();
      try {
        autoDatabaseBackupService.backupBeforeStartOfDay(LocalDateTime.now());
        requiresNewTx.execute(
            status -> {
              labaRugiPenutupanService.runIfJanuaryFirst(holiday, userId);
              systemDateService.openDay();
              return null;
            });
      } catch (ApiException ex) {
        // Auto-backup / pour / SOD gagal → hari tetap CLOSED; tampilkan sebagai kegagalan cascade.
        return new EodMutationResponse(
            "EOD cascade gagal saat Start of Day " + holiday + ". " + ex.getMessage(),
            EodRun.STATUS_FAILED,
            holiday,
            holiday,
            null,
            ex.getMessage(),
            null);
      }
      try {
        autoDatabaseBackupService.backupBeforeEndOfDay(LocalDateTime.now());
      } catch (ApiException ex) {
        return backupBlockedResponse(holiday, ex);
      }
      last = runOneDayInNewTx(holiday, userId);
      if (!last.success()) {
        return failedResponse(last);
      }
    }

    LocalDate tanggalSistem = systemDateService.current();
    return new EodMutationResponse(
        "EOD sukses. Tanggal sistem maju ke " + tanggalSistem + " (hari ditutup).",
        EodRun.STATUS_SUCCESS,
        last.businessDate(),
        tanggalSistem,
        last.runId(),
        null,
        last.neraca());
  }

  private EodMutationResponse failedResponse(DayOutcome outcome) {
    return new EodMutationResponse(
        "EOD gagal. Tanggal sistem tetap " + outcome.businessDate() + ". " + outcome.errorMessage(),
        EodRun.STATUS_FAILED,
        outcome.businessDate(),
        outcome.businessDate(),
        outcome.runId(),
        outcome.errorMessage(),
        null);
  }

  private EodMutationResponse backupBlockedResponse(LocalDate businessDate, ApiException ex) {
    return new EodMutationResponse(
        "EOD gagal. Tanggal sistem tetap " + businessDate + ". " + ex.getMessage(),
        EodRun.STATUS_FAILED,
        businessDate,
        businessDate,
        null,
        ex.getMessage(),
        null);
  }

  /**
   * Pipeline EOD satu hari dalam transaksi baru. Sukses → commit (termasuk advance+CLOSED). Gagal →
   * rollback pekerjaan hari ini; bukti FAILED tetap tersimpan via {@link EodFailureRecorder}.
   */
  private DayOutcome runOneDayInNewTx(LocalDate d, Long userId) {
    AtomicReference<DayOutcome> captured = new AtomicReference<>();
    try {
      requiresNewTx.execute(
          status -> {
            try {
              // (1) AUTO DEBET — 4B.2
              AutoDebetService.Result autoDebetResult = autoDebetService.run(d);
              // (1b) CLOSEOUT lunas alami — Cabang §13.11
              EodCloseoutService.Result closeoutResult = eodCloseoutService.run(d);
              // (2a) AMORTISASI BIAYA — 4B.3 + jurnal Pair 2
              AmortisasiBiayaService.Result amorResult = amortisasiBiayaService.run(d);
              // (2b) AMORTISASI Inventaris/BDD Pair 2 — JT = D (akhir bulan)
              AmortisasiInventarisBddService.Result amorInvBddResult =
                  amortisasiInventarisBddService.run(d);
              // (3)+(4) TUNGGAK / DENDA / KOL — 4B.4
              TunggakDendaKolService.Result tunggakResult = tunggakDendaKolService.run(d);
              // (5) PPKA — 4B.5 + jurnal GL
              PpkaEodService.Result ppkaResult = ppkaEodService.run(d);
              // (6) SNAPSHOT angsuran/kontrak/agunan — 4B.5
              SnapshotAngsuranService.Result snapResult = snapshotAngsuranService.run(d);
              // (6b) SNAPSHOT denominasi Kas Kasanah — PHASE 5 (beku qty vault per cabang)
              KasKasanahDenominasiEodSnapshotService.Result denomSnapResult =
                  denominasiEodSnapshotService.run(d);

              // (7) Gate B + Gate C (PHASE 12.3) + neraca GL — gagal → tanggal tidak maju
              if (eodCabangGateService != null) {
                eodCabangGateService.requireGateB();
                eodCabangGateService.requireGateC();
              }
              NeracaCheckResponse neraca = neracaService.requireBalanced();

              LocalDate next = systemDateService.advanceOneDayAndClose();
              EodRun run = new EodRun();
              run.setBusinessDate(d);
              run.setStartedAt(Instant.now());
              run.setTriggeredByUserId(userId);
              run.setStatus(EodRun.STATUS_SUCCESS);
              run.setFinishedAt(Instant.now());
              run.setStepsSummary(
                  autoDebetResult.stepsToken()
                      + ";"
                      + closeoutResult.stepsToken()
                      + ";"
                      + amorResult.stepsToken()
                      + ";"
                      + amorInvBddResult.stepsToken()
                      + ";"
                      + tunggakResult.stepsToken()
                      + ";"
                      + ppkaResult.stepsToken()
                      + ";"
                      + snapResult.stepsToken()
                      + ";"
                      + denomSnapResult.stepsToken()
                      + ";GATE_B=OK;GATE_C=OK;NERACA=OK;ADVANCE=OK;DAY=CLOSED");
              eodRunRepository.save(run);
              autoDebetService.persistAllocations(run.getId(), autoDebetResult);
              amortisasiBiayaService.persistSteps(run.getId(), amorResult);
              amortisasiInventarisBddService.persistPosted(run.getId(), amorInvBddResult);
              ppkaEodService.persistJournals(run.getId(), ppkaResult);
              snapshotAngsuranService.persist(run.getId(), snapResult);
              denominasiEodSnapshotService.persist(denomSnapResult);
              licenseService.recordSuccessfulEod();

              DayOutcome ok = DayOutcome.ok(d, next, run.getId(), neraca);
              captured.set(ok);
              return ok;
            } catch (ApiException ex) {
              status.setRollbackOnly();
              EodRun failed = failureRecorder.recordFailed(d, userId, ex.getMessage());
              DayOutcome fail = DayOutcome.fail(d, failed.getId(), ex.getMessage());
              captured.set(fail);
              return fail;
            }
          });
    } catch (UnexpectedRollbackException ex) {
      // Nested @Transactional yang throw ApiException menandai global rollback-only;
      // commit template lalu melempar ini meski callback sudah return DayOutcome.fail.
      DayOutcome fail = captured.get();
      if (fail != null) {
        return fail;
      }
      throw ex;
    }
    DayOutcome result = captured.get();
    if (result == null) {
      throw new IllegalStateException("EOD one-day tidak menghasilkan outcome.");
    }
    return result;
  }

  private record DayOutcome(
      boolean success,
      LocalDate businessDate,
      LocalDate nextDate,
      Long runId,
      String errorMessage,
      NeracaCheckResponse neraca) {

    static DayOutcome ok(
        LocalDate businessDate, LocalDate nextDate, Long runId, NeracaCheckResponse neraca) {
      return new DayOutcome(true, businessDate, nextDate, runId, null, neraca);
    }

    static DayOutcome fail(LocalDate businessDate, Long runId, String errorMessage) {
      return new DayOutcome(false, businessDate, businessDate, runId, errorMessage, null);
    }
  }
}
