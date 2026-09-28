package com.motokredit.loan.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Placeholder Section 3.2 — aktivasi penuh di Section 3.3. */
@Component
public class StubDroppingAktivasiHook implements DroppingAktivasiHook {

  private static final Logger log = LoggerFactory.getLogger(StubDroppingAktivasiHook.class);

  @Override
  public void onDroppingDisetujui(Long loanContractId, Long otorisasiRequestId) {
    // TODO Section 3.3: ACTIVE + nomor kontrak + rekening + jadwal + PPKA awal + jurnal Pair 1
    log.info(
        "Dropping DISETUJUI loanId={} requestId={} — aktivasi ditunda ke Section 3.3",
        loanContractId,
        otorisasiRequestId);
  }
}
