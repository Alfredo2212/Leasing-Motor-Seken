package com.motokredit.backup.web.dto;

import java.util.List;

/** Daftar auto-backup (terbaru dulu). Restore tetap lewat unggah Restore Database. */
public record AutoBackupListResponse(List<AutoBackupItemDto> items) {}
