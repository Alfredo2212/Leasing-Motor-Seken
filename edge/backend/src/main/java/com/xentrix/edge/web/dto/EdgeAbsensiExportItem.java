package com.xentrix.edge.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.time.LocalDate;

public record EdgeAbsensiExportItem(
    long id,
    @JsonProperty("core_user_id") long coreUserId,
    LocalDate tanggal,
    @JsonProperty("masuk_at") Instant masukAt,
    @JsonProperty("pulang_at") Instant pulangAt,
    @JsonProperty("kode_cabang_masuk") String kodeCabangMasuk,
    @JsonProperty("kode_cabang_pulang") String kodeCabangPulang,
    @JsonProperty("sync_status") String syncStatus,
    @JsonProperty("updated_at") Instant updatedAt) {}
