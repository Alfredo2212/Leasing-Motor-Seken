package com.motokredit.pembukuan.amor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Jadwal amortisasi flat Inventaris/BDD: bulanan HALF_UP 0 desimal, baris terakhir residual agar
 * Σ = target; setiap JT = akhir bulan.
 *
 * <p>BDD: target = nominal penuh. Inventaris: target = nominal − 1 (Rp1 penyisihan aset aktif tidak
 * masuk jadwal).
 */
public final class AmorFlatScheduleGenerator {

  private AmorFlatScheduleGenerator() {}

  /**
   * @param nominal total yang diamortisasi (rupiah integer)
   * @param jangkaBulan tenor ≥ 1
   * @param mode basis bulan pertama
   * @param tanggalSistem tanggal bisnis sistem (bukan kalender server)
   */
  public static List<AmorScheduleLine> generate(
      BigDecimal nominal, int jangkaBulan, AmorMulaiMode mode, LocalDate tanggalSistem) {
    return generate(nominal, jangkaBulan, mode, tanggalSistem, false);
  }

  /**
   * @param leaveResidualOneRupiah jika true (Inventaris): Σ baris = nominal − 1; Rp1 terakhir tidak
   *     diamortisasi lewat jadwal
   */
  public static List<AmorScheduleLine> generate(
      BigDecimal nominal,
      int jangkaBulan,
      AmorMulaiMode mode,
      LocalDate tanggalSistem,
      boolean leaveResidualOneRupiah) {
    Objects.requireNonNull(nominal, "nominal");
    Objects.requireNonNull(mode, "mode");
    Objects.requireNonNull(tanggalSistem, "tanggalSistem");
    if (jangkaBulan < 1) {
      throw new IllegalArgumentException("jangkaBulan harus ≥ 1");
    }
    if (nominal.compareTo(BigDecimal.ZERO) <= 0) {
      throw new IllegalArgumentException("nominal harus > 0");
    }
    if (leaveResidualOneRupiah && nominal.compareTo(BigDecimal.ONE) <= 0) {
      throw new IllegalArgumentException("nominal harus > 1 bila leaveResidualOneRupiah");
    }

    BigDecimal targetSum =
        leaveResidualOneRupiah ? nominal.subtract(BigDecimal.ONE) : nominal;

    YearMonth firstYm = YearMonth.from(tanggalSistem);
    if (mode == AmorMulaiMode.AKHIR_BULAN_BERIKUTNYA) {
      firstYm = firstYm.plusMonths(1);
    }

    BigDecimal bulanan =
        targetSum.divide(BigDecimal.valueOf(jangkaBulan), 0, RoundingMode.HALF_UP);
    List<AmorScheduleLine> rows = new ArrayList<>(jangkaBulan);
    BigDecimal sumSebelumAkhir = BigDecimal.ZERO;

    for (int k = 1; k <= jangkaBulan; k++) {
      YearMonth ym = firstYm.plusMonths(k - 1L);
      LocalDate jt = ym.atEndOfMonth();
      BigDecimal amount;
      if (k < jangkaBulan) {
        amount = bulanan;
        sumSebelumAkhir = sumSebelumAkhir.add(amount);
      } else {
        amount = targetSum.subtract(sumSebelumAkhir);
      }
      rows.add(new AmorScheduleLine(k, jt, amount));
    }
    return rows;
  }

  /** Σ nominal baris (untuk footer preview). */
  public static BigDecimal sumNominal(List<AmorScheduleLine> rows) {
    BigDecimal total = BigDecimal.ZERO;
    if (rows == null) {
      return total;
    }
    for (AmorScheduleLine row : rows) {
      if (row != null && row.nominal() != null) {
        total = total.add(row.nominal());
      }
    }
    return total;
  }
}
