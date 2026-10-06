package com.motokredit.transaksi.service;

import com.motokredit.loan.domain.InstallmentSchedule;
import com.motokredit.loan.domain.InstallmentStatus;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Rumus pelunasan dipercepat v0.24 — blueprint §13.5.
 * Mode: BUNGA_SAMPAI_JTO_LEWAT | BUNGA_SAMPAI_AKHIR_KONTRAK | BUNGA_PROPORSIONAL.
 */
public final class EarlyPayoffCalculator {

  public static final String MODE_SAMPAI_JTO_LEWAT = "BUNGA_SAMPAI_JTO_LEWAT";
  public static final String MODE_SAMPAI_AKHIR = "BUNGA_SAMPAI_AKHIR_KONTRAK";
  public static final String MODE_PROPORSIONAL = "BUNGA_PROPORSIONAL";

  private EarlyPayoffCalculator() {}

  public record LineBreakdown(
      Long scheduleId,
      int noAngsuran,
      LocalDate tglJatuhTempo,
      String status,
      BigDecimal pokokJadwal,
      BigDecimal bungaJadwal,
      BigDecimal dendaJadwal,
      BigDecimal pokokHitung,
      BigDecimal bungaHitung,
      BigDecimal dendaHitung,
      String catatanBunga) {}

  public record Result(
      String modeBunga,
      BigDecimal penaltyPct,
      LocalDate tanggalSistem,
      LocalDate cutoffJto,
      Integer n,
      Integer N,
      BigDecimal pokokComponent,
      BigDecimal bungaComponent,
      BigDecimal dasarPenalty,
      BigDecimal penaltyAmount,
      BigDecimal dendaComponent,
      BigDecimal total,
      List<LineBreakdown> lines) {}

  public static Result calculate(
      List<InstallmentSchedule> allRows,
      String modeBunga,
      BigDecimal penaltyPct,
      LocalDate tanggalSistem) {
    Objects.requireNonNull(modeBunga, "modeBunga");
    Objects.requireNonNull(penaltyPct, "penaltyPct");
    Objects.requireNonNull(tanggalSistem, "tanggalSistem");
    if (penaltyPct.compareTo(BigDecimal.ZERO) < 0) {
      throw new IllegalArgumentException("penaltyPct tidak boleh negatif");
    }

    String mode = modeBunga.trim().toUpperCase();
    List<InstallmentSchedule> unpaid =
        allRows.stream()
            .filter(r -> !InstallmentStatus.PAID.equals(r.getStatus()))
            .sorted(Comparator.comparingInt(InstallmentSchedule::getNoAngsuran))
            .toList();

    InstallmentSchedule cutoff = findCutoff(unpaid, tanggalSistem);
    LocalDate cutoffJto = cutoff == null ? null : cutoff.getTglJatuhTempo();
    InstallmentSchedule nextAfterCutoff = findNextAfterCutoff(unpaid, cutoff);

    Integer n = null;
    Integer N = null;
    if (MODE_PROPORSIONAL.equals(mode) && cutoffJto != null && nextAfterCutoff != null) {
      n = (int) Math.max(0, ChronoUnit.DAYS.between(cutoffJto, tanggalSistem) - 1);
      N = (int) ChronoUnit.DAYS.between(cutoffJto, nextAfterCutoff.getTglJatuhTempo());
      if (N <= 0) {
        N = 1;
      }
    }

    List<LineBreakdown> lines = new ArrayList<>();
    BigDecimal pokokSum = BigDecimal.ZERO;
    BigDecimal bungaSum = BigDecimal.ZERO;
    BigDecimal dendaSum = BigDecimal.ZERO;

    for (InstallmentSchedule row : unpaid) {
      BigDecimal pokok = nz(row.getSisaPokok() != null ? row.getSisaPokok() : row.getPokok());
      BigDecimal bungaJadwal = nz(row.getSisaBunga() != null ? row.getSisaBunga() : row.getBunga());
      BigDecimal denda = nz(row.getDenda());
      BigDecimal bungaHitung;
      String catatan;

      if (MODE_SAMPAI_AKHIR.equals(mode)) {
        bungaHitung = bungaJadwal;
        catatan = "penuh (mode akhir kontrak)";
      } else if (MODE_PROPORSIONAL.equals(mode)) {
        if (cutoff == null) {
          bungaHitung = BigDecimal.ZERO;
          catatan = "0 (belum ada JTO lewat)";
        } else if (!row.getTglJatuhTempo().isAfter(cutoffJto)) {
          bungaHitung = bungaJadwal;
          catatan = "penuh (cutoff & sebelumnya)";
        } else if (nextAfterCutoff != null && row.getId().equals(nextAfterCutoff.getId())) {
          bungaHitung = proportionalBunga(bungaJadwal, n, N);
          catatan = "proporsional n/N = " + n + "/" + N;
        } else {
          bungaHitung = BigDecimal.ZERO;
          catatan = "0 (setelah periode berjalan)";
        }
      } else {
        // Mode 1 — BUNGA_SAMPAI_JTO_LEWAT (default)
        if (cutoff != null && !row.getTglJatuhTempo().isAfter(cutoffJto)) {
          bungaHitung = bungaJadwal;
          catatan = "penuh (cutoff & sebelumnya)";
        } else {
          bungaHitung = BigDecimal.ZERO;
          catatan = cutoff == null ? "0 (belum ada JTO lewat)" : "0 (setelah cutoff)";
        }
      }

      lines.add(
          new LineBreakdown(
              row.getId(),
              row.getNoAngsuran(),
              row.getTglJatuhTempo(),
              row.getStatus(),
              pokok,
              bungaJadwal,
              denda,
              pokok,
              bungaHitung,
              denda,
              catatan));
      pokokSum = pokokSum.add(pokok);
      bungaSum = bungaSum.add(bungaHitung);
      dendaSum = dendaSum.add(denda);
    }

    BigDecimal dasar = roundRp(pokokSum.add(bungaSum));
    BigDecimal penalty =
        roundRp(dasar.multiply(penaltyPct).divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP));
    BigDecimal dendaRounded = roundRp(dendaSum);
    BigDecimal total = roundRp(dasar.add(penalty).add(dendaRounded));

    return new Result(
        mode,
        penaltyPct,
        tanggalSistem,
        cutoffJto,
        n,
        N,
        roundRp(pokokSum),
        roundRp(bungaSum),
        dasar,
        penalty,
        dendaRounded,
        total,
        List.copyOf(lines));
  }

  /**
   * Override nominal bunga tanpa menghitung ulang mode per baris. Dasar penalty, penalty amount,
   * dan total dihitung ulang dari pokok + bunga override + penaltyPct yang sama.
   */
  public static Result withBungaOverride(Result base, BigDecimal bungaOverride) {
    Objects.requireNonNull(base, "base");
    Objects.requireNonNull(bungaOverride, "bungaOverride");
    if (bungaOverride.compareTo(BigDecimal.ZERO) < 0) {
      throw new IllegalArgumentException("bungaComponent tidak boleh negatif");
    }
    BigDecimal bunga = roundRp(bungaOverride);
    BigDecimal dasar = roundRp(base.pokokComponent().add(bunga));
    BigDecimal penalty =
        roundRp(
            dasar
                .multiply(base.penaltyPct())
                .divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP));
    BigDecimal total = roundRp(dasar.add(penalty).add(base.dendaComponent()));
    return new Result(
        base.modeBunga(),
        base.penaltyPct(),
        base.tanggalSistem(),
        base.cutoffJto(),
        base.n(),
        base.N(),
        base.pokokComponent(),
        bunga,
        dasar,
        penalty,
        base.dendaComponent(),
        total,
        base.lines());
  }

  /**
   * Override nominal denda aggregate tanpa mengubah breakdown per baris. Pokok, bunga, dasar
   * penalty, dan penalty amount tetap; hanya denda + total yang dihitung ulang.
   */
  public static Result withDendaOverride(Result base, BigDecimal dendaOverride) {
    Objects.requireNonNull(base, "base");
    Objects.requireNonNull(dendaOverride, "dendaOverride");
    if (dendaOverride.compareTo(BigDecimal.ZERO) < 0) {
      throw new IllegalArgumentException("dendaComponent tidak boleh negatif");
    }
    BigDecimal denda = roundRp(dendaOverride);
    BigDecimal total = roundRp(base.dasarPenalty().add(base.penaltyAmount()).add(denda));
    return new Result(
        base.modeBunga(),
        base.penaltyPct(),
        base.tanggalSistem(),
        base.cutoffJto(),
        base.n(),
        base.N(),
        base.pokokComponent(),
        base.bungaComponent(),
        base.dasarPenalty(),
        base.penaltyAmount(),
        denda,
        total,
        base.lines());
  }

  /** Cutoff = baris unpaid dengan JTO ≤ tanggal sistem (terakhir). */
  static InstallmentSchedule findCutoff(List<InstallmentSchedule> unpaid, LocalDate tanggalSistem) {
    InstallmentSchedule cutoff = null;
    for (InstallmentSchedule row : unpaid) {
      if (!row.getTglJatuhTempo().isAfter(tanggalSistem)) {
        cutoff = row;
      }
    }
    return cutoff;
  }

  static InstallmentSchedule findNextAfterCutoff(
      List<InstallmentSchedule> unpaid, InstallmentSchedule cutoff) {
    if (cutoff == null) {
      return null;
    }
    for (InstallmentSchedule row : unpaid) {
      if (row.getTglJatuhTempo().isAfter(cutoff.getTglJatuhTempo())) {
        return row;
      }
    }
    return null;
  }

  static BigDecimal proportionalBunga(BigDecimal bungaBaris, Integer n, Integer N) {
    if (n == null || N == null || N <= 0 || n <= 0) {
      return BigDecimal.ZERO;
    }
    return roundRp(
        bungaBaris
            .multiply(BigDecimal.valueOf(n))
            .divide(BigDecimal.valueOf(N), 8, RoundingMode.HALF_UP));
  }

  static BigDecimal roundRp(BigDecimal v) {
    return nz(v).setScale(0, RoundingMode.HALF_UP);
  }

  private static BigDecimal nz(BigDecimal v) {
    return v == null ? BigDecimal.ZERO : v;
  }
}
