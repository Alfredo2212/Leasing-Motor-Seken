package com.motokredit.kolomlaporan.web.dto;

import java.util.List;

public record ReportColumnPrefsDto(String reportKey, List<ColumnPrefDto> columns) {}
