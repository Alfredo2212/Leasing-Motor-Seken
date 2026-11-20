package com.motokredit.kehadiran.web.dto;

import java.time.LocalDate;

public record LaporanKehadiranRowResponse(
    LocalDate tanggal,
    long userId,
    String username,
    String fullName,
    String jamDisplay,
    String kodeCabangMasuk,
    String kodeCabangPulang,
    String keteranganKind,
    String keteranganText) {}
