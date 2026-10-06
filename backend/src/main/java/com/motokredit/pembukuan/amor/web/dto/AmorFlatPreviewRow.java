package com.motokredit.pembukuan.amor.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record AmorFlatPreviewRow(int noBulan, LocalDate tglJatuhTempo, BigDecimal nominal) {}
