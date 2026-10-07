package com.motokredit.otorisasi.web.dto;

import java.time.LocalDate;
import java.util.List;

/** Query filter untuk Pending / Inbox / Outbox. */
public record OtorisasiListFilter(
    LocalDate dateFrom,
    LocalDate dateTo,
    List<String> statuses,
    String jenis,
    String jalur,
    String q) {}
