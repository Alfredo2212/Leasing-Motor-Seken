package com.motokredit.eod.service;

import com.motokredit.eod.domain.EodRun;
import com.motokredit.eod.repo.EodRunRepository;
import java.time.Instant;
import java.time.LocalDate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Persist bukti EOD FAILED di transaksi terpisah agar tetap tersimpan saat pipeline EOD
 * di-rollback (gate PPKA / taksasi / dll).
 */
@Service
public class EodFailureRecorder {

  private final EodRunRepository eodRunRepository;

  public EodFailureRecorder(EodRunRepository eodRunRepository) {
    this.eodRunRepository = eodRunRepository;
  }

  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public EodRun recordFailed(LocalDate businessDate, Long userId, String errorMessage) {
    EodRun run = new EodRun();
    run.setBusinessDate(businessDate);
    run.setStatus(EodRun.STATUS_FAILED);
    run.setStartedAt(Instant.now());
    run.setFinishedAt(Instant.now());
    run.setTriggeredByUserId(userId);
    String msg = errorMessage != null ? errorMessage : "EOD gagal";
    if (msg.length() > 512) {
      msg = msg.substring(0, 512);
    }
    run.setErrorMessage(msg);
    run.setStepsSummary("FAILED");
    return eodRunRepository.save(run);
  }
}
