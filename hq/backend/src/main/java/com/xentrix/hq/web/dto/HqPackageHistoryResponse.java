package com.xentrix.hq.web.dto;

import com.xentrix.hq.domain.HqPackageRequest;
import java.time.OffsetDateTime;

public record HqPackageHistoryResponse(
    Long id,
    Long companyId,
    String companyNama,
    String kind,
    String versionLabel,
    String fromVersion,
    String rangeLabel,
    String artifactName,
    OffsetDateTime issuedAt,
    String issuedByUsername,
    String notes,
    String paket) {

  public static HqPackageHistoryResponse from(HqPackageRequest row) {
    String from = row.getFromVersion();
    String to = row.getVersionLabel();
    String range =
        row.getAddonPaket() != null
            ? row.getAddonPaket() + " " + to
            : from == null || from.isBlank() ? to : from.trim() + " → " + to;
    return new HqPackageHistoryResponse(
        row.getId(),
        row.getCompany().getId(),
        row.getCompany().getNama(),
        row.getKind(),
        to,
        from,
        range,
        row.getArtifactName(),
        row.getIssuedAt(),
        row.getIssuedBy().getUsername(),
        row.getNotes(),
        row.getAddonPaket());
  }
}
