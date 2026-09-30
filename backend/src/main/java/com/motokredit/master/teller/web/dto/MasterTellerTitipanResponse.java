package com.motokredit.master.teller.web.dto;

import java.time.Instant;

public record MasterTellerTitipanResponse(
    Long titipanNasabahCoaId,
    String titipanNasabahCoaLabel,
    boolean lengkap,
    Instant updatedAt) {}
