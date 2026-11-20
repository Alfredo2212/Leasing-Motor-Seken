package com.xentrix.edge.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record EdgeOtorisasiDecisionAckRequest(
    @JsonProperty("core_request_ids") List<Long> coreRequestIds) {}
