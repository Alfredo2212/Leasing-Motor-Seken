package com.motokredit.master.transaksi.web.dto;

import java.time.Instant;
import java.util.List;

public record MasterTransaksiMappingResponse(
    Long userId,
    String username,
    String fullName,
    List<MasterTransaksiMappingItemResponse> mappings,
    Instant updatedAt) {}
