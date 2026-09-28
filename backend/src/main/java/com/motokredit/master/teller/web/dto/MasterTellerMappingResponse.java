package com.motokredit.master.teller.web.dto;

import java.time.Instant;
import java.util.List;

public record MasterTellerMappingResponse(
    Long userId,
    String username,
    String fullName,
    List<MasterTellerMappingItemResponse> mappings,
    Instant updatedAt) {}
