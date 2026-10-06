package com.motokredit.master.pembukuan.web.dto;

import java.time.Instant;

public record MasterPembukuanBddResponse(
    Long bddCoaId, String bddCoaLabel, boolean lengkap, Instant updatedAt) {}
