package com.motokredit.kolomlaporan.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record UpdateKolomLaporanRequest(@NotNull @Valid List<ColumnPrefDto> columns) {}
