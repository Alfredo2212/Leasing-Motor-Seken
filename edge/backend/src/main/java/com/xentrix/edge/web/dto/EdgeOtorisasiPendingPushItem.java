package com.xentrix.edge.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.time.Instant;

public record EdgeOtorisasiPendingPushItem(
    @JsonProperty("core_request_id") long coreRequestId,
    @JsonProperty("assignee_user_id") long assigneeUserId,
    String jenis,
    @JsonProperty("pengaju_nama") String pengajuNama,
    @JsonProperty("assignee_nama") String assigneeNama,
    @JsonProperty("loan_contract_id") Long loanContractId,
    @JsonProperty("no_referensi") String noReferensi,
    BigDecimal plafon,
    @JsonProperty("snapshot_ringkas") String snapshotRingkas,
    @JsonProperty("created_at_core") Instant createdAtCore) {}
