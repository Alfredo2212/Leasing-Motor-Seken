package com.xentrix.hq.web.dto;

import java.util.List;

/** {@code paket} dan {@code fitur} hanya untuk jenis MODULE. */
public record HqLicenseIssueRequest(
    Long companyId,
    String kind,
    String mid,
    Integer seat,
    String notes,
    String paket,
    List<String> fitur) {

  public HqLicenseIssueRequest(Long companyId, String kind, String mid, Integer seat, String notes) {
    this(companyId, kind, mid, seat, notes, null, null);
  }
}
