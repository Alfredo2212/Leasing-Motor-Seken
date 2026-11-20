package com.xentrix.edge.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;

public record EdgeCollectorFeedbackExportItem(
    long id,
    String cif,
    String jenis,
    String keterangan,
    @JsonProperty("submitted_at") Instant submittedAt,
    @JsonProperty("submitter_user_id") long submitterUserId,
    @JsonProperty("submitter_name") String submitterName,
    @JsonProperty("foto_base64") String fotoBase64) {}
