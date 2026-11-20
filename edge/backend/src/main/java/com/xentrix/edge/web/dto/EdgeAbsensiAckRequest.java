package com.xentrix.edge.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record EdgeAbsensiAckRequest(
    @JsonProperty("imported_ids") List<Long> importedIds,
    @JsonProperty("failed_ids") List<Long> failedIds) {}
