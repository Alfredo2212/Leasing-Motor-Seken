package com.motokredit.eod.web.dto;

import com.motokredit.accounting.web.dto.NeracaCheckResponse;
import java.time.Instant;
import java.time.LocalDate;

public record EodStatusResponse(
    LocalDate tanggalSistem,
    String dayStatus,
    EodRunSummary lastRun,
    NeracaCheckResponse neraca) {

  public record EodRunSummary(
      Long id,
      LocalDate businessDate,
      String status,
      Instant startedAt,
      Instant finishedAt,
      String errorMessage) {}
}
