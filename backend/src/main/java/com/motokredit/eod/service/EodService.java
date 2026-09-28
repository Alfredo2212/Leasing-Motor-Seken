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
 * Section 4B.1 — Engine EOD skeleton: tutup 1 tanggal sistem; sukses → D+1; gagal → tanggal tetap.
 * Langkah auto debet / amor / tunggak / PPKA / snapshot = no-op sampai 4B.2–4B.5.
 */
@Service
public class EodService {

  private static final String STEPS_SKELETON =
      "AUTO_DEBET=SKIP;AMORTISASI=SKIP;TUNGGAK_DENDA=SKIP;UPDATE_KOL=SKIP;PPKA=SKIP;SNAPSHOT=SKIP;ADVANCE=OK";

  private final SystemDateService systemDateService;
  private final EodRunRepository eodRunRepository;

  public EodService(SystemDateService systemDateService, EodRunRepository eodRunRepository) {
    this.systemDateService = systemDateService;
    this.eodRunRepository = eodRunRepository;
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
      run.setErrorMessage("Simulasi gagal EOD (uji smoke 4B.1). Tanggal sistem tidak maju.");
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

    // Pipeline skeleton — langkah domain diisi Section 4B.2–4B.5
    runNoOpPipeline();

    LocalDate next = systemDateService.advanceOneDay();
    run.setStatus(EodRun.STATUS_SUCCESS);
    run.setFinishedAt(Instant.now());
    run.setStepsSummary(STEPS_SKELETON);
    eodRunRepository.save(run);

    return new EodMutationResponse(
        "EOD sukses. Tanggal sistem maju " + d + " → " + next + ".",
        EodRun.STATUS_SUCCESS,
        d,
        next,
        run.getId(),
        null);
  }

  private void runNoOpPipeline() {
    // 4B.2 AUTO DEBET — belum
    // 4B.3 AMORTISASI — belum
    // 4B.4 TUNGGAK / DENDA / KOL — belum
    // 4B.5 PPKA + SNAPSHOT — belum
  }
}
