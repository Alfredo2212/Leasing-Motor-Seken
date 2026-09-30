package com.motokredit.otorisasi.web.dto;

import java.time.Instant;

/** Satu langkah timeline generik di detail otorisasi. */
public record OtorisasiTimelineStepResponse(
    String key,
    String label,
    /** DONE | CURRENT | WAITING */
    String state,
    Instant at,
    String actorNama,
    String catatan) {}
