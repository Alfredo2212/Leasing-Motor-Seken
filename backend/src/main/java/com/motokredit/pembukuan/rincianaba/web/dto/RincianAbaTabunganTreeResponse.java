package com.motokredit.pembukuan.rincianaba.web.dto;

import java.util.List;

/**
 * Tree response for demand-deposit Rincian ABA. shared by Tabungan & Giro (identical shape).
 */
public record RincianAbaTabunganTreeResponse(
    Long parentCoaId,
    String parentCoaLabel,
    boolean parentConfigured,
    List<RincianAbaTabunganLeafResponse> leaves) {}
