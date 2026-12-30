package com.xentrix.hq.web.dto;

import com.xentrix.hq.domain.HqLicenseIssue;
import java.time.OffsetDateTime;
import java.util.List;

public record HqLicenseIssueResponse(
    Long id,
    Long companyId,
    String companyNama,
    String kind,
    String mid,
    Integer seat,
    String kodeCabang,
    String nonce,
    OffsetDateTime nbf,
    OffsetDateTime exp,
    OffsetDateTime issuedAt,
    String issuedByUsername,
    String notes,
    String tokenPrefix,
    String token,
    String paket,
    List<String> fitur) {

  public static HqLicenseIssueResponse from(HqLicenseIssue row, String tokenOrNull) {
    Integer seat = row.getSeat();
    return new HqLicenseIssueResponse(
        row.getId(),
        row.getCompany().getId(),
        row.getCompany().getNama(),
        row.getKind(),
        row.getMid(),
        seat,
        seat == null ? null : String.format("%03d", seat),
        row.getNonce(),
        row.getNbf(),
        row.getExp(),
        row.getIssuedAt(),
        row.getIssuedBy().getUsername(),
        row.getNotes(),
        row.getTokenPrefix(),
        tokenOrNull,
        row.getAddonPaket(),
        row.getAddonFitur() == null
            ? List.of()
            : List.of(row.getAddonFitur().split(",")));
  }

  public static HqLicenseIssueResponse history(HqLicenseIssue row) {
    return from(row, null);
  }
}
