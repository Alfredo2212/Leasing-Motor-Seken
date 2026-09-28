package com.motokredit.loan.service;

/**
 * Dipanggil setelah putusan DISETUJUI dropping.
 * Section 3.3: ACTIVE + nomor kontrak + rekening + jadwal + PPKA awal + Pair 1 stub.
 */
public interface DroppingAktivasiHook {

  void onDroppingDisetujui(Long loanContractId, Long otorisasiRequestId);
}
