package com.motokredit.access.web.dto;

import java.util.Map;

/** Payload Setting Limit — map kode_cabang konkret → angka (`000` diabaikan). */
public record UpdateLimitsByCabangRequest(Map<String, UserLimitsDto> limitsByCabang) {}
