package com.motokredit.collector.web.dto;

import java.time.Instant;

public record LaporanCollectorDetailItem(
    long id,
    String jenis,
    String keterangan,
    Instant submittedAt,
    String submitterName,
    boolean hasFoto) {}
