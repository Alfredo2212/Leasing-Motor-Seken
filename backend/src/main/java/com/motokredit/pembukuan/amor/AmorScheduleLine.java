package com.motokredit.pembukuan.amor;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Satu baris jadwal amortisasi flat (preview atau persist). */
public record AmorScheduleLine(int noBulan, LocalDate tglJatuhTempo, BigDecimal nominal) {}
