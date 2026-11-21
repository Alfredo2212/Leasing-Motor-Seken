package com.xentrix.hq.web.dto;

public record HqLicenseIssueRequest(
    Long companyId, String kind, String mid, Integer seat, String notes) {}
