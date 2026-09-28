package com.motokredit.loan.service;

/**
 * Hook aktivasi setelah dropping DISETUJUI.
 * Section 3.2: no-op (kredit tetap MENUNGGU_OTORISASI_DROPPING).
 * Section 3.3: isi ACTIVE + nomor kontrak + rekening + jadwal + PPKA awal + Pair 1.
 */
public interface DroppingAktivasiHook {

  void onDroppingDisetujui(Long loanContractId, Long otorisasiRequestId);
}
