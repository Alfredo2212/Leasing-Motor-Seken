package com.xentrix.hq.web.dto;

import com.xentrix.hq.domain.HqCompany;
import java.time.OffsetDateTime;

public record HqCompanyResponse(
    Long id, String nama, String notes, boolean aktif, OffsetDateTime createdAt, OffsetDateTime updatedAt) {

  public static HqCompanyResponse from(HqCompany company) {
    return new HqCompanyResponse(
        company.getId(),
        company.getNama(),
        company.getNotes(),
        company.isAktif(),
        company.getCreatedAt(),
        company.getUpdatedAt());
  }
}
