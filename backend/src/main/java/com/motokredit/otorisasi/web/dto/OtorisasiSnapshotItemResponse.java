package com.motokredit.otorisasi.web.dto;

import java.time.Instant;

public record OtorisasiSnapshotItemResponse(
    Long id, String keputusan, String catatan, Long userOtorId, Instant createdAt) {}
