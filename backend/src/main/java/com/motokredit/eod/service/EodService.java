package com.motokredit.eod.service;

import com.motokredit.accounting.service.NeracaService;
import com.motokredit.accounting.web.dto.NeracaCheckResponse;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.common.web.ApiException;
import com.motokredit.eod.domain.EodRun;
import com.motokredit.eod.repo.EodRunRepository;
import com.motokredit.eod.web.dto.EodMutationResponse;
import com.motokredit.eod.web.dto.EodStatusResponse;
import java.time.Instant;
import java.time.LocalDate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;

/**
 * Section 4B.1–4B.5 — Engine EOD: (1) AUTO DEBET + (2) AMORTISASI + (3)(4) TUNGGAK/DENDA/KOL +
 * (5) PPKA + (6) SNAPSHOT → cek neraca → D+1.
 *
 * <p>Phase 6.3.1 — jurnal AUTO Pair 2 / PPKA di langkah domain; gate neraca A=K+M sebelum maju.
 */
@Service
public class EodService {

  private final SystemDateService systemDateService;
  private final EodRunRepository eodRunRepository;
  private final AutoDebetService autoDebetService;
  private final AmortisasiBiayaService amortisasiBiayaService;
  private final TunggakDendaKolService tunggakDendaKolService;
  private final PpkaEodService ppkaEodService;
  private final SnapshotAngsuranService snapshotAngsuranService;
  private final EodFailureRecorder failureRecorder;
  private final NeracaService neracaService;

  public EodService(
      SystemDateService systemDateService,
      EodRunRepository eodRunRepository,
      AutoDebetService autoDebetService,
      AmortisasiBiayaService amortisasiBiayaService,
      TunggakDendaKolService tunggakDendaKolService,
      PpkaEodService ppkaEodService,
      SnapshotAngsuranService snapshotAngsuranService,
      EodFailureRecorder failureRecorder,
      NeracaService neracaService) {
    this.systemDateService = systemDateService;
    this.eodRunRepository = eodRunRepository;
    this.autoDebetService = autoDebetService;
    this.amortisasiBiayaService = amortisasiBiayaService;
    this.tunggakDendaKolService = tunggakDendaKolService;
    this.ppkaEodService = ppkaEodService;
    this.snapshotAngsuranService = snapshotAngsuranService;
    this.failureRecorder = failureRecorder;
    this.neracaService = neracaService;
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

  /** Start of Day — buka hari operasional (CLOSED → OPEN). */
  @Transactional
  public EodMutationResponse startOfDay(UserAccount user) {
    LocalDate before = systemDateService.current();
    if (systemDateService.isOpen()) {
      throw new ApiException(
          HttpStatus.CONFLICT, "Hari sudah dibuka. Start of Day tidak perlu diulang.");
    }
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

  @Transactional
  public EodMutationResponse run(UserAccount user, boolean simulateFailure) {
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

    if (simulateFailure) {
      EodRun run = new EodRun();
      run.setBusinessDate(d);
      run.setStartedAt(Instant.now());
      run.setTriggeredByUserId(userId);
      run.setStatus(EodRun.STATUS_FAILED);
      run.setErrorMessage("Simulasi gagal EOD (uji smoke). Tanggal sistem tidak maju.");
      run.setFinishedAt(Instant.now());
      run.setStepsSummary("SIMULATE_FAILURE");
      eodRunRepository.save(run);
      return new EodMutationResponse(
          "EOD gagal. Tanggal sistem tetap " + d + ".",
          EodRun.STATUS_FAILED,
          d,
          d,
          run.getId(),
          run.getErrorMessage(),
          neracaService.check());
    }

    try {
      // (1) AUTO DEBET — 4B.2 (jurnal AUTO_DEBIT menyusul)
      AutoDebetService.Result autoDebetResult = autoDebetService.run(d);
      // (2) AMORTISASI BIAYA — 4B.3 + jurnal Pair 2
      AmortisasiBiayaService.Result amorResult = amortisasiBiayaService.run(d);
      // (3)+(4) TUNGGAK / DENDA / KOL — 4B.4
      TunggakDendaKolService.Result tunggakResult = tunggakDendaKolService.run(d);
      // (5) PPKA — 4B.5 + jurnal GL
      PpkaEodService.Result ppkaResult = ppkaEodService.run(d);
      // (6) SNAPSHOT — 4B.5
      SnapshotAngsuranService.Result snapResult = snapshotAngsuranService.run(d);

      // (7) Cek neraca A = K + M (Modal efektif) — gagal → tanggal tidak maju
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
              + amorResult.stepsToken()
              + ";"
              + tunggakResult.stepsToken()
              + ";"
              + ppkaResult.stepsToken()
              + ";"
              + snapResult.stepsToken()
              + ";NERACA=OK;ADVANCE=OK;DAY=CLOSED");
      eodRunRepository.save(run);
      autoDebetService.persistAllocations(run.getId(), autoDebetResult);
      amortisasiBiayaService.persistSteps(run.getId(), amorResult);
      ppkaEodService.persistJournals(run.getId(), ppkaResult);
      snapshotAngsuranService.persist(run.getId(), snapResult);

      return new EodMutationResponse(
          "EOD sukses. Tanggal sistem maju "
              + d
              + " → "
              + next
              + " (hari ditutup). Lakukan Start of Day sebelum transaksi. Auto debet: "
              + autoDebetResult.allocations()
              + " alokasi. Amortisasi: "
              + amorResult.jtoSteps()
              + " step JTO. Tunggak/denda: "
              + tunggakResult.rowsAccrued()
              + " baris accrue, KOL berubah: "
              + tunggakResult.kolUpdated()
              + ". PPKA: "
              + ppkaResult.journalsWritten()
              + " jurnal. Snapshot: "
              + snapResult.rows()
              + " baris. Neraca klop.",
          EodRun.STATUS_SUCCESS,
          d,
          next,
          run.getId(),
          null,
          neraca);
    } catch (ApiException ex) {
      TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
      EodRun failed = failureRecorder.recordFailed(d, userId, ex.getMessage());
      return new EodMutationResponse(
          "EOD gagal. Tanggal sistem tetap " + d + ". " + ex.getMessage(),
          EodRun.STATUS_FAILED,
          d,
          d,
          failed.getId(),
          ex.getMessage(),
          null);
    }
  }
}
