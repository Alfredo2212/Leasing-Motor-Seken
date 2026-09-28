package com.motokredit.loan.web.dto;

import java.util.List;
import com.motokredit.otorisasi.web.dto.OtorisasiKandidatItemResponse;

/** Preflight Ajukan Dropping — gate PPKA + daftar kandidat HAK. */
public record DroppingPreflightResponse(
    Long loanId,
    String noReferensiInternal,
    String status,
    boolean siap,
    String message,
    List<OtorisasiKandidatItemResponse> kandidat) {}
