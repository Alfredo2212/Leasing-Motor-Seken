package com.motokredit.collection.web.dto;

import java.time.LocalDate;
import java.util.List;

public record KolekListResponse(LocalDate tanggalSistem, List<KolekListItemResponse> items) {}
