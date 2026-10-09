package com.motokredit.kolomlaporan.web.dto;

import java.util.Map;

/** Map reportKey → prefs. Report tanpa baris di DB tidak muncul (null prefs di client). */
public record AllKolomLaporanPrefsResponse(Map<String, ReportColumnPrefsDto> reports) {}
