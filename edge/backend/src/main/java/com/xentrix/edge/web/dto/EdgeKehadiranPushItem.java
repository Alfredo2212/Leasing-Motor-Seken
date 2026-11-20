package com.xentrix.edge.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.time.LocalTime;

public record EdgeKehadiranPushItem(
    @JsonProperty("kode_cabang") String kodeCabang,
    @JsonProperty("jam_masuk") LocalTime jamMasuk,
    @JsonProperty("jam_pulang") LocalTime jamPulang,
    Double lat,
    Double lng,
    @JsonProperty("radius_m") Integer radiusM,
    @JsonProperty("updated_at") Instant updatedAt) {}
