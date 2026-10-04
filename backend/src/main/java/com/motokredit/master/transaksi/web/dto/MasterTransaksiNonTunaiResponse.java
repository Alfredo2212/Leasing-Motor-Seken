package com.motokredit.master.transaksi.web.dto;

import java.time.Instant;

public record MasterTransaksiNonTunaiResponse(
    Long tabunganCoaId,
    String tabunganCoaLabel,
    Long giroCoaId,
    String giroCoaLabel,
    Long depositoCoaId,
    String depositoCoaLabel,
    boolean lengkap,
    Instant updatedAt) {}
