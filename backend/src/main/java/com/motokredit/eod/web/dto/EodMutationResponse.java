package com.motokredit.eod.web.dto;

import java.time.LocalDate;

public record EodMutationResponse(
    String message,
    String status,
    LocalDate businessDateClosed,
    LocalDate tanggalSistem,
    Long eodRunId,
    String errorMessage) {}
