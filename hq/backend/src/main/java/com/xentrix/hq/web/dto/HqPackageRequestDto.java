package com.xentrix.hq.web.dto;

public record HqPackageRequestDto(Long companyId, String kind, String versionLabel, String notes) {}
