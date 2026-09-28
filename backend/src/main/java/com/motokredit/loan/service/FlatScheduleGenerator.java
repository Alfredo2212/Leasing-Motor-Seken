package com.motokredit.loan.service;

import com.motokredit.loan.domain.InstallmentSchedule;
import com.motokredit.loan.domain.InstallmentStatus;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/**
 * Generate jadwal flat + JT clamp akhir bulan — blueprint §12.7 C / §13.1 / §13.4.
 */
public final class FlatScheduleGenerator {

  private FlatScheduleGenerator() {}

  /**
   * @param plafon plafon kredit
   * @param tenorBulan n bulan
   * @param sukuBungaPct suku bunga flat % p.a. (contoh 18 = 18%)
   * @param tanggalMulai JT pertama / tanggal mulai
   * @param tanggalSistem untuk status awal BEFOREDUE/DUE (dari SystemDateService / EOD)
   */
  public static List<InstallmentSchedule> generate(
      Long loanContractId,
      BigDecimal plafon,
      int tenorBulan,
      BigDecimal sukuBungaPct,
      LocalDate tanggalMulai,
      LocalDate tanggalSistem) {

    BigDecimal pokokBulanan =
        plafon.divide(BigDecimal.valueOf(tenorBulan), 0, RoundingMode.HALF_UP);
    BigDecimal bungaBulanan =
        plafon
            .multiply(sukuBungaPct)
            .divide(BigDecimal.valueOf(100), 10, RoundingMode.HALF_UP)
            .divide(BigDecimal.valueOf(12), 0, RoundingMode.HALF_UP);

    int anniversaryDay = tanggalMulai.getDayOfMonth();
    YearMonth startYm = YearMonth.from(tanggalMulai);

    List<InstallmentSchedule> rows = new ArrayList<>(tenorBulan);
    BigDecimal sumPokokSebelumAkhir = BigDecimal.ZERO;

    for (int k = 1; k <= tenorBulan; k++) {
      LocalDate jt = resolveJt(startYm, anniversaryDay, k, tanggalMulai);
      BigDecimal pokok;
      if (k < tenorBulan) {
        pokok = pokokBulanan;
        sumPokokSebelumAkhir = sumPokokSebelumAkhir.add(pokok);
      } else {
        // Koreksi baris terakhir agar Σ pokok = plafon
        pokok = plafon.subtract(sumPokokSebelumAkhir);
      }
      BigDecimal bunga = bungaBulanan;
      BigDecimal total = pokok.add(bunga);

      InstallmentSchedule row = new InstallmentSchedule();
      row.setLoanContractId(loanContractId);
      row.setNoAngsuran(k);
      row.setTglJatuhTempo(jt);
      row.setPokok(pokok);
      row.setBunga(bunga);
      row.setTotal(total);
      row.setSisaPokok(pokok);
      row.setSisaBunga(bunga);
      row.setDenda(BigDecimal.ZERO);
      row.setHariTunggak(0);
      row.setHariTunggakLibur(0);
      row.setStatus(initialStatus(jt, tanggalSistem));
      rows.add(row);
    }
    return rows;
  }

  /**
   * Baris 1 = tanggalMulai persis. Baris k: YearMonth mulai + (k-1), pasang hari anniversary;
   * jika tidak ada → clamp ke last day of month (bukan pukul maju).
   */
  static LocalDate resolveJt(
      YearMonth startYm, int anniversaryDay, int k, LocalDate tanggalMulai) {
    if (k == 1) {
      return tanggalMulai;
    }
    YearMonth ym = startYm.plusMonths(k - 1L);
    int day = Math.min(anniversaryDay, ym.lengthOfMonth());
    return ym.atDay(day);
  }

  static String initialStatus(LocalDate jt, LocalDate tanggalSistem) {
    if (jt.isAfter(tanggalSistem)) {
      return InstallmentStatus.BEFOREDUE;
    }
    if (jt.isEqual(tanggalSistem)) {
      return InstallmentStatus.DUE;
    }
    // JT sudah lewat sebelum EOD engine — tetap DUE di generate (OVERDUE dari EOD)
    return InstallmentStatus.DUE;
  }
}
