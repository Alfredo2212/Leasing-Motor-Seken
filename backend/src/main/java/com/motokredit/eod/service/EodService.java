package com.motokredit.eod.service;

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

/**
 * Section 4B.1–4B.4 — Engine EOD: (1) AUTO DEBET + (2) AMORTISASI + (3)(4) TUNGGAK/DENDA/KOL.
 * PPKA / snapshot = no-op sampai 4B.5.
 * Jurnal AUTO_DEBIT / Pair 2 COA = Phase 6 (skip).
 */
@Service
public class EodService {

  private static final String STEPS_TAIL = "PPKA=SKIP;SNAPSHOT=SKIP;ADVANCE=OK";

  private final SystemDateService systemDateService;
  private final EodRunRepository eodRunRepository;
  private final AutoDebetService autoDebetService;
  private final AmortisasiBiayaService amortisasiBiayaService;
  private final TunggakDendaKolService tunggakDendaKolService;

  public EodService(
      SystemDateService systemDateService,
      EodRunRepository eodRunRepository,
      AutoDebetService autoDebetService,
      AmortisasiBiayaService amortisasiBiayaService,
      TunggakDendaKolService tunggakDendaKolService) {
    this.systemDateService = systemDateService;
    this.eodRunRepository = eodRunRepository;
    this.autoDebetService = autoDebetService;
    this.amortisasiBiayaService = amortisasiBiayaService;
    this.tunggakDendaKolService = tunggakDendaKolService;
  }

  @Transactional(readOnly = true)
  public EodStatusResponse status() {
    LocalDate tanggal = systemDateService.current();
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
    return new EodStatusResponse(tanggal, last);
  }

  @Transactional
  public EodMutationResponse run(UserAccount user, boolean simulateFailure) {
    LocalDate d = systemDateService.current();

    if (eodRunRepository.existsByBusinessDateAndStatus(d, EodRun.STATUS_SUCCESS)) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Tanggal sistem " + d + " sudah ditutup EOD. Tidak dapat dijalankan ulang.");
    }

    EodRun run = new EodRun();
    run.setBusinessDate(d);
    run.setStartedAt(Instant.now());
    run.setTriggeredByUserId(user != null ? user.getId() : null);

    if (simulateFailure) {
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
          run.getErrorMessage());
    }

    // (1) AUTO DEBET — 4B.2
    AutoDebetService.Result autoDebetResult = autoDebetService.run(d);
    // (2) AMORTISASI BIAYA — 4B.3 (trigger JTO; jurnal Pair 2 = Phase 6)
    AmortisasiBiayaService.Result amorResult = amortisasiBiayaService.run(d);
    // (3)+(4) TUNGGAK / DENDA / KOL — 4B.4
    TunggakDendaKolService.Result tunggakResult = tunggakDendaKolService.run(d);
    // (5)–(6) no-op sampai 4B.5

    LocalDate next = systemDateService.advanceOneDay();
    run.setStatus(EodRun.STATUS_SUCCESS);
    run.setFinishedAt(Instant.now());
    run.setStepsSummary(
        autoDebetResult.stepsToken()
            + ";"
            + amorResult.stepsToken()
            + ";"
            + tunggakResult.stepsToken()
            + ";"
            + STEPS_TAIL);
    eodRunRepository.save(run);
    autoDebetService.persistAllocations(run.getId(), autoDebetResult);
    amortisasiBiayaService.persistSteps(run.getId(), amorResult);

    return new EodMutationResponse(
        "EOD sukses. Tanggal sistem maju "
            + d
            + " → "
            + next
            + ". Auto debet: "
            + autoDebetResult.allocations()
            + " alokasi. Amortisasi: "
            + amorResult.jtoSteps()
            + " step JTO. Tunggak/denda: "
            + tunggakResult.rowsAccrued()
            + " baris accrue, KOL berubah: "
            + tunggakResult.kolUpdated()
            + ".",
        EodRun.STATUS_SUCCESS,
        d,
        next,
        run.getId(),
        null);
  }
}
