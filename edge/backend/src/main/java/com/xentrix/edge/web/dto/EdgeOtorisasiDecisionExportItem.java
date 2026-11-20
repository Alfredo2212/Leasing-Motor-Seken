package com.xentrix.edge.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;

public record EdgeOtorisasiDecisionExportItem(
    @JsonProperty("core_request_id") long coreRequestId,
    @JsonProperty("assignee_user_id") long assigneeUserId,
    String aksi,
    String keterangan,
    @JsonProperty("decided_at") Instant decidedAt) {}
