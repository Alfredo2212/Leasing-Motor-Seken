package com.motokredit.pembukuan.rincianaba.web.dto;

import java.util.List;

public record RincianAbaTabunganTreeResponse(
    Long parentCoaId,
    String parentCoaLabel,
    boolean parentConfigured,
    List<RincianAbaTabunganLeafResponse> leaves) {}
