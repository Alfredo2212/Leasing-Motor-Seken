package com.motokredit.collection.web.dto;

import java.time.LocalDate;
import java.util.List;

public record KolekListResponse(
    LocalDate tanggalSistem,
    LocalDate asOf,
    String mode,
    List<KolekListItemResponse> items,
    KolekNplSummaryResponse npl) {}
