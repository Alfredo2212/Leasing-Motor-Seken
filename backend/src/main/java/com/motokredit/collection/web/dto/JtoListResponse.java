package com.motokredit.collection.web.dto;

import java.time.LocalDate;
import java.util.List;

public record JtoListResponse(LocalDate tanggalSistem, List<JtoListItemResponse> items) {}
