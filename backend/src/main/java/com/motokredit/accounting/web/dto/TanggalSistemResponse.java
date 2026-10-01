package com.motokredit.accounting.web.dto;

import java.time.LocalDate;

/** Tanggal bisnis sistem — untuk default filter laporan (tanpa butuh menu EOD). */
public record TanggalSistemResponse(LocalDate tanggalSistem, String dayStatus) {}
