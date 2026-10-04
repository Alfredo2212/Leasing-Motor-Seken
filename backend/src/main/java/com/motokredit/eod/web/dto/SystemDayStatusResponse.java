package com.motokredit.eod.web.dto;

import java.time.Instant;
import java.time.LocalDate;

/**
 * Status hari operasional — tersedia untuk semua user terautentikasi (banner / jam sistem top bar).
 *
 * <p>{@code serverNow} = jam wall-clock JVM (UTC Instant) agar UI bisa sync jam sistem server.
 */
public record SystemDayStatusResponse(
    LocalDate tanggalSistem, String dayStatus, Instant serverNow) {}
