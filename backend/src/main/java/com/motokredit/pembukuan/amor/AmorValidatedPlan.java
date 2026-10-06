package com.motokredit.pembukuan.amor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Hasil validasi + rencana jadwal flat (siap persist / snapshot otor). */
public record AmorValidatedPlan(
    String keterangan,
    BigDecimal nominal,
    int jangkaWaktuBulan,
    AmorMulaiMode amorMulai,
    Long masterParentCoaId,
    Long coaPair1DebetId,
    Long coaPair1KreditId,
    Long coaPair2DebetId,
    Long coaPair2KreditId,
    LocalDate tanggalSet,
    List<AmorScheduleLine> jadwal) {}
