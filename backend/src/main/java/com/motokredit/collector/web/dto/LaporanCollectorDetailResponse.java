package com.motokredit.collector.web.dto;

import java.util.List;

public record LaporanCollectorDetailResponse(
    String cif, String nama, List<LaporanCollectorDetailItem> items) {}
