package com.xentrix.edge.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record EdgeOtorisasiConfirmItem(
    @JsonProperty("core_request_id") long coreRequestId,
    boolean ok,
    String message) {}
