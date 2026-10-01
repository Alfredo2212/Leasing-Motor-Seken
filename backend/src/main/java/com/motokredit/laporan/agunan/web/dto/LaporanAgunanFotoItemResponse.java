package com.motokredit.laporan.agunan.web.dto;

import java.time.Instant;

/**
 * Metadata foto di detail Laporan Agunan. {@code url} mengarah ke binary read-only laporan
 * ({@code GET /api/laporan/agunan/{id}/foto/{fotoId}}).
 */
public record LaporanAgunanFotoItemResponse(
    Long id, String originalFilename, int urutan, Instant createdAt, String url) {}
