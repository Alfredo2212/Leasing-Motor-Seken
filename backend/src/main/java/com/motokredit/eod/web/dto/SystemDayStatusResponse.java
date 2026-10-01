package com.motokredit.eod.web.dto;

import java.time.LocalDate;

/** Status hari operasional — tersedia untuk semua user terautentikasi (banner / gate UI). */
public record SystemDayStatusResponse(LocalDate tanggalSistem, String dayStatus) {}
