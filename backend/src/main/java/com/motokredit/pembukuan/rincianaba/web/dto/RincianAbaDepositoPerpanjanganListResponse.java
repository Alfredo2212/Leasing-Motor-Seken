package com.motokredit.pembukuan.rincianaba.web.dto;

import java.time.LocalDate;
import java.util.List;

public record RincianAbaDepositoPerpanjanganListResponse(
    LocalDate tanggalSistem,
    LocalDate tanggalJatuhTempo,
    Integer jangkaWaktuBulan,
    Integer nextUrutan,
    boolean canPerpanjang,
    List<RincianAbaDepositoPerpanjanganItemResponse> items) {}
