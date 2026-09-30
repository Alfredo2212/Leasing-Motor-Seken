package com.motokredit.master.transaksi.web.dto;

import java.time.Instant;

public record MasterTransaksiTitipanResponse(
    Long titipanNasabahCoaId,
    String titipanNasabahCoaLabel,
    boolean lengkap,
    Instant updatedAt) {}
