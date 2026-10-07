package com.motokredit.auth.web.dto;

/** Satu baris ringkasan di feed lonceng (bukan inbox persisten). */
public record MeNotificationItemResponse(
    String code,
    String title,
    String message,
    String severity,
    String ctaLabel,
    String ctaPath,
    Integer count) {}
