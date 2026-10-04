package com.motokredit.pembukuan.rincianaba.web.dto;

public record RincianAbaDepositoPerpanjanganMutationResponse(
    String message,
    RincianAbaRowResponse data,
    RincianAbaDepositoPerpanjanganListResponse perpanjangan) {}
