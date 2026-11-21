package com.xentrix.hq.web.dto;

import com.xentrix.hq.domain.HqPackageRequest;
import java.time.OffsetDateTime;

public record HqPackageHistoryResponse(
    Long id,
    Long companyId,
    String companyNama,
    String kind,
    String versionLabel,
    String artifactName,
    OffsetDateTime issuedAt,
    String issuedByUsername,
    String notes) {

  public static HqPackageHistoryResponse from(HqPackageRequest row) {
    return new HqPackageHistoryResponse(
        row.getId(),
        row.getCompany().getId(),
        row.getCompany().getNama(),
        row.getKind(),
        row.getVersionLabel(),
        row.getArtifactName(),
        row.getIssuedAt(),
        row.getIssuedBy().getUsername(),
        row.getNotes());
  }
}
