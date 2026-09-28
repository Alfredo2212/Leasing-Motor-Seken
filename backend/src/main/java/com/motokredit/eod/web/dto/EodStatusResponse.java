package com.motokredit.eod.web.dto;

import java.time.Instant;
import java.time.LocalDate;

public record EodStatusResponse(
    LocalDate tanggalSistem,
    EodRunSummary lastRun) {

  public record EodRunSummary(
      Long id,
      LocalDate businessDate,
      String status,
      Instant startedAt,
      Instant finishedAt,
      String errorMessage) {}
}
