package com.motokredit.eod.web.dto;

/** Body opsional untuk uji smoke: simulateFailure=true → EOD gagal, tanggal tetap. */
public record RunEodRequest(Boolean simulateFailure) {}
