package com.motokredit.backup.web.dto;

/**
 * Hasil restore.
 *
 * <p>{@code forceLogout=true} setelah restore database: klien harus ke halaman login dan tampilkan
 * {@code message}.
 */
public record BackupRestoreResponse(String message, boolean forceLogout) {}
