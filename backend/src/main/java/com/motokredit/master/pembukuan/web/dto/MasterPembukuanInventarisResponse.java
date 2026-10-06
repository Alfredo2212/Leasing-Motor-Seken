package com.motokredit.master.pembukuan.web.dto;

import java.time.Instant;

public record MasterPembukuanInventarisResponse(
    Long berwujudCoaId,
    String berwujudCoaLabel,
    Long tidakBerwujudCoaId,
    String tidakBerwujudCoaLabel,
    boolean berwujudLengkap,
    boolean tidakBerwujudLengkap,
    Instant updatedAt) {}
