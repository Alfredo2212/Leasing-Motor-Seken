package com.motokredit.eod.web.dto;

import com.motokredit.accounting.web.dto.NeracaCheckResponse;
import java.time.LocalDate;

public record EodMutationResponse(
    String message,
    String status,
    LocalDate businessDateClosed,
    LocalDate tanggalSistem,
    Long eodRunId,
    String errorMessage,
    NeracaCheckResponse neraca) {}
