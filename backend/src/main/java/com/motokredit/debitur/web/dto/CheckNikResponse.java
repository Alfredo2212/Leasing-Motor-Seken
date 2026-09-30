package com.motokredit.debitur.web.dto;

/** Hasil cek NIK unik (real-time di form nasabah). */
public record CheckNikResponse(
    boolean available,
    String message,
    Long conflictId,
    String conflictCif) {
}
