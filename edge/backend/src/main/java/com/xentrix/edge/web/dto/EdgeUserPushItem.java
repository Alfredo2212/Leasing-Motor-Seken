package com.xentrix.edge.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.util.List;

public record EdgeUserPushItem(
    @JsonProperty("core_user_id") Long coreUserId,
    String username,
    @JsonProperty("password_hash") String passwordHash,
    @JsonProperty("full_name") String fullName,
    String jabatan,
    @JsonProperty("role_label") String roleLabel,
    @JsonProperty("edge_access") Boolean edgeAccess,
    @JsonProperty("account_active") Boolean accountActive,
    @JsonProperty("edge_menu_codes") List<String> edgeMenuCodes,
    @JsonProperty("home_branch") String homeBranch,
    @JsonProperty("face_reset_token") Long faceResetToken,
    @JsonProperty("updated_at") Instant updatedAt) {}
