package com.motokredit.agunan.web.dto;

import java.time.Instant;

public record AgunanFotoItemResponse(
    Long id, String filePath, String originalFilename, int urutan, Instant createdAt) {}
