package com.motokredit.backup.web.dto;

/** Satu file auto-backup SQL di server. */
public record AutoBackupItemDto(String filename, long sizeBytes, long lastModifiedEpochMs) {}
