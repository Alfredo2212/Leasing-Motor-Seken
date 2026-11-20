package com.xentrix.edge.web.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record EdgeDenahPushItem(
    String ref,
    @JsonProperty("debitur_id") Long debiturId,
    String cif,
    String label,
    Double lat,
    Double lng,
    @JsonProperty("foto_base64") String fotoBase64) {}
