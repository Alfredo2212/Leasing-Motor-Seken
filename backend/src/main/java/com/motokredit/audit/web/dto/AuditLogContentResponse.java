package com.motokredit.audit.web.dto;

/** Respons GET /api/audit/logs — konten inline atau tail jika truncated. */
public record AuditLogContentResponse(
    String kind,
    String date,
    boolean exists,
    long sizeBytes,
    boolean truncated,
    String content,
    String note) {}
