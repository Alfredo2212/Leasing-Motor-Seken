package com.xentrix.edge.web.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record EdgeCollectorPoolPushItem(
    @JsonProperty("debitur_id") Long debiturId,
    String cif,
    String nama,
    @JsonProperty("norek_aktif") List<String> norekAktif,
    @JsonProperty("norek_pool") List<EdgeCollectorPoolNorekMeta> norekPool) {}
