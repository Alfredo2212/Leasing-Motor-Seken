package com.motokredit.laporan.bdd.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.motokredit.laporan.bdd.service.LaporanBddService.AsOfProgress;
import com.motokredit.laporan.bdd.service.LaporanBddService.Progress;
import com.motokredit.pembukuan.amor.AmorLineStatuses;
import com.motokredit.pembukuan.amor.TransaksiAmorStatuses;
import com.motokredit.pembukuan.bdd.domain.TransaksiBddAmorLine;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Progress list as-of + jadwal: POSTED / proyeksi future / selesai point-in-time (BDD). */
class LaporanBddProgressTest {

  private static final LocalDate SISTEM = LocalDate.of(2026, 10, 8);
  /** BDD: Σ jadwal = nominal (Susut Akhir menyerap rounding; tanpa residu Rp1). */
  private static final BigDecimal NOMINAL = new BigDecimal("1200000.00");

  @Test
  void fromStoredLines_countsOnlyPostedAndComputesSisa() {
    List<TransaksiBddAmorLine> lines =
        List.of(
            line(1, LocalDate.of(2026, 1, 31), "400000.00", AmorLineStatuses.POSTED),
            line(2, LocalDate.of(2026, 2, 28), "400000.00", AmorLineStatuses.POSTED),
            line(3, LocalDate.of(2026, 3, 31), "400000.00", AmorLineStatuses.PENDING));

    Progress p = Progress.fromStoredLines(NOMINAL, lines);

    assertEquals(LocalDate.of(2026, 1, 31), p.jtoAwal());
    assertEquals(LocalDate.of(2026, 3, 31), p.jtoAkhir());
    assertEquals(2, p.bulanKe());
    assertEquals(0, new BigDecimal("800000.00").compareTo(p.sudahDiamor()));
    assertEquals(0, new BigDecimal("400000.00").compareTo(p.sisa()));
  }

  @Test
  void fromStoredLines_emptyOrNull_returnsFullSisa() {
    BigDecimal nominal = new BigDecimal("500000.00");

    Progress empty = Progress.fromStoredLines(nominal, List.of());
    assertNull(empty.jtoAwal());
    assertNull(empty.jtoAkhir());
    assertEquals(0, empty.bulanKe());
    assertEquals(0, BigDecimal.ZERO.compareTo(empty.sudahDiamor()));
    assertEquals(0, nominal.compareTo(empty.sisa()));

    Progress nullLines = Progress.fromStoredLines(nominal, null);
    assertEquals(0, nullLines.bulanKe());
    assertEquals(0, nominal.compareTo(nullLines.sisa()));
  }

  @Test
  void asOf_pastOrToday_countsOnlyPostedWithJtoLePosisi() {
    List<TransaksiBddAmorLine> lines = sampleSchedule();

    AsOfProgress p =
        AsOfProgress.compute(
            TransaksiAmorStatuses.AKTIF,
            null,
            NOMINAL,
            lines,
            LocalDate.of(2026, 2, 28),
            SISTEM);

    assertEquals(TransaksiAmorStatuses.AKTIF, p.statusAsOf());
    assertEquals(2, p.bulanKe());
    assertEquals(0, new BigDecimal("800000.00").compareTo(p.sudahDiamor()));
    assertEquals(0, new BigDecimal("400000.00").compareTo(p.sisa()));
    assertEquals(0, new BigDecimal("400000.00").compareTo(p.susut()));
    assertEquals(0, new BigDecimal("400000.00").compareTo(p.susutAkhir()));
  }

  @Test
  void asOf_past_ignoresPendingEvenIfJtoLePosisi() {
    List<TransaksiBddAmorLine> lines =
        List.of(
            line(1, LocalDate.of(2026, 1, 31), "400000.00", AmorLineStatuses.POSTED),
            line(2, LocalDate.of(2026, 2, 28), "400000.00", AmorLineStatuses.PENDING),
            line(3, LocalDate.of(2026, 3, 31), "400000.00", AmorLineStatuses.PENDING));

    AsOfProgress p =
        AsOfProgress.compute(
            TransaksiAmorStatuses.AKTIF,
            null,
            NOMINAL,
            lines,
            LocalDate.of(2026, 10, 8),
            SISTEM);

    assertEquals(1, p.bulanKe());
    assertEquals(0, new BigDecimal("400000.00").compareTo(p.sudahDiamor()));
    assertEquals(0, new BigDecimal("800000.00").compareTo(p.sisa()));
  }

  @Test
  void asOf_past_excludesLaterPostedWithJtoAfterPosisi() {
    List<TransaksiBddAmorLine> lines =
        List.of(
            line(1, LocalDate.of(2026, 1, 31), "400000.00", AmorLineStatuses.POSTED),
            line(2, LocalDate.of(2026, 2, 28), "400000.00", AmorLineStatuses.POSTED),
            line(3, LocalDate.of(2026, 3, 31), "400000.00", AmorLineStatuses.POSTED));

    AsOfProgress p =
        AsOfProgress.compute(
            TransaksiAmorStatuses.AKTIF,
            null,
            NOMINAL,
            lines,
            LocalDate.of(2026, 1, 31),
            SISTEM);

    assertEquals(1, p.bulanKe());
    assertEquals(0, new BigDecimal("400000.00").compareTo(p.sudahDiamor()));
    assertEquals(0, new BigDecimal("800000.00").compareTo(p.sisa()));
  }

  @Test
  void asOf_futureProjection_treatsPendingAsPosted() {
    List<TransaksiBddAmorLine> lines = sampleSchedule();

    AsOfProgress p =
        AsOfProgress.compute(
            TransaksiAmorStatuses.AKTIF,
            null,
            NOMINAL,
            lines,
            LocalDate.of(2026, 12, 31),
            SISTEM);

    // Proyeksi penuh → sisa 0, tetapi status tetap AKTIF (belum ada tanggal_selesai)
    assertEquals(TransaksiAmorStatuses.AKTIF, p.statusAsOf());
    assertEquals(3, p.bulanKe());
    assertEquals(0, NOMINAL.compareTo(p.sudahDiamor()));
    assertEquals(0, BigDecimal.ZERO.compareTo(p.sisa()));
  }

  @Test
  void asOf_future_countsPendingLePosisi_excludesJtoAfterPosisiAndCancelled() {
    List<TransaksiBddAmorLine> lines =
        List.of(
            line(1, LocalDate.of(2026, 9, 30), "400000.00", AmorLineStatuses.POSTED),
            line(2, LocalDate.of(2026, 10, 31), "400000.00", AmorLineStatuses.PENDING),
            line(3, LocalDate.of(2026, 11, 30), "200000.00", AmorLineStatuses.CANCELLED),
            line(4, LocalDate.of(2026, 12, 31), "200000.00", AmorLineStatuses.PENDING));

    AsOfProgress p =
        AsOfProgress.compute(
            TransaksiAmorStatuses.AKTIF,
            null,
            NOMINAL,
            lines,
            LocalDate.of(2026, 11, 15),
            SISTEM);

    assertEquals(2, p.bulanKe());
    assertEquals(0, new BigDecimal("800000.00").compareTo(p.sudahDiamor()));
    assertEquals(0, new BigDecimal("400000.00").compareTo(p.sisa()));
  }

  @Test
  void asOf_susutIsFirstLine_susutAkhirIsLastLine_scheduleSumsToNominal() {
    List<TransaksiBddAmorLine> lines =
        List.of(
            line(1, LocalDate.of(2026, 1, 31), "400000.00", AmorLineStatuses.POSTED),
            line(2, LocalDate.of(2026, 2, 28), "400000.00", AmorLineStatuses.POSTED),
            line(3, LocalDate.of(2026, 3, 31), "400000.00", AmorLineStatuses.PENDING));

    AsOfProgress p =
        AsOfProgress.compute(
            TransaksiAmorStatuses.AKTIF, null, NOMINAL, lines, SISTEM, SISTEM);

    assertEquals(0, new BigDecimal("400000.00").compareTo(p.susut()));
    assertEquals(0, new BigDecimal("400000.00").compareTo(p.susutAkhir()));
    assertEquals(
        0,
        NOMINAL.compareTo(p.susut().add(new BigDecimal("400000.00")).add(p.susutAkhir())));
  }

  @Test
  void asOf_susutAkhirAbsorbsRoundingTail() {
    BigDecimal nominal = new BigDecimal("1000001.00");
    List<TransaksiBddAmorLine> lines =
        List.of(
            line(1, LocalDate.of(2026, 1, 31), "333333.00", AmorLineStatuses.POSTED),
            line(2, LocalDate.of(2026, 2, 28), "333333.00", AmorLineStatuses.PENDING),
            line(3, LocalDate.of(2026, 3, 31), "333335.00", AmorLineStatuses.PENDING));

    AsOfProgress p =
        AsOfProgress.compute(
            TransaksiAmorStatuses.AKTIF, null, nominal, lines, SISTEM, SISTEM);

    assertEquals(0, new BigDecimal("333333.00").compareTo(p.susut()));
    assertEquals(0, new BigDecimal("333335.00").compareTo(p.susutAkhir()));
    assertEquals(0, p.susut().add(new BigDecimal("333333.00")).add(p.susutAkhir()).compareTo(nominal));
  }

  @Test
  void asOf_cancelledNeverCounts() {
    List<TransaksiBddAmorLine> lines =
        List.of(
            line(1, LocalDate.of(2026, 1, 31), "400000.00", AmorLineStatuses.POSTED),
            line(2, LocalDate.of(2026, 2, 28), "400000.00", AmorLineStatuses.CANCELLED),
            line(3, LocalDate.of(2026, 3, 31), "400000.00", AmorLineStatuses.CANCELLED));

    AsOfProgress future =
        AsOfProgress.compute(
            TransaksiAmorStatuses.SELESAI,
            LocalDate.of(2026, 2, 15),
            NOMINAL,
            lines,
            LocalDate.of(2026, 12, 31),
            SISTEM);

    assertEquals(TransaksiAmorStatuses.SELESAI, future.statusAsOf());
    assertEquals(1, future.bulanKe());
    assertEquals(0, NOMINAL.compareTo(future.sudahDiamor()));
    assertEquals(0, BigDecimal.ZERO.compareTo(future.sisa()));
  }

  @Test
  void asOf_selesaiWhenTanggalSelesaiLePosisi_forcesFullAkumulasi() {
    List<TransaksiBddAmorLine> lines =
        List.of(
            line(1, LocalDate.of(2026, 1, 31), "400000.00", AmorLineStatuses.POSTED),
            line(2, LocalDate.of(2026, 2, 28), "400000.00", AmorLineStatuses.POSTED),
            line(3, LocalDate.of(2026, 3, 31), "400000.00", AmorLineStatuses.POSTED));

    AsOfProgress p =
        AsOfProgress.compute(
            TransaksiAmorStatuses.SELESAI,
            LocalDate.of(2026, 3, 31),
            NOMINAL,
            lines,
            LocalDate.of(2026, 10, 8),
            SISTEM);

    assertEquals(TransaksiAmorStatuses.SELESAI, p.statusAsOf());
    assertEquals(0, NOMINAL.compareTo(p.sudahDiamor()));
    assertEquals(0, BigDecimal.ZERO.compareTo(p.sisa()));
  }

  /**
   * BDD tidak memakai residu Rp1: Σ jadwal = nominal (Susut Akhir menyerap rounding). Jadwal
   * penuh POSTED → sisa tepat 0, bukan 1.
   */
  @Test
  void asOf_noRp1Residual_fullPostedScheduleSisaExactlyZero() {
    BigDecimal nominal = new BigDecimal("1000001.00");
    List<TransaksiBddAmorLine> lines =
        List.of(
            line(1, LocalDate.of(2026, 1, 31), "333333.00", AmorLineStatuses.POSTED),
            line(2, LocalDate.of(2026, 2, 28), "333333.00", AmorLineStatuses.POSTED),
            line(3, LocalDate.of(2026, 3, 31), "333335.00", AmorLineStatuses.POSTED));

    AsOfProgress aktifFull =
        AsOfProgress.compute(
            TransaksiAmorStatuses.AKTIF, null, nominal, lines, SISTEM, SISTEM);

    assertEquals(TransaksiAmorStatuses.AKTIF, aktifFull.statusAsOf());
    assertEquals(3, aktifFull.bulanKe());
    assertEquals(0, nominal.compareTo(aktifFull.sudahDiamor()));
    assertEquals(0, BigDecimal.ZERO.compareTo(aktifFull.sisa()));
    assertEquals(0, new BigDecimal("333333.00").compareTo(aktifFull.susut()));
    assertEquals(0, new BigDecimal("333335.00").compareTo(aktifFull.susutAkhir()));
    assertEquals(
        0,
        aktifFull.susut().add(new BigDecimal("333333.00")).add(aktifFull.susutAkhir()).compareTo(nominal));
  }

  @Test
  void asOf_backdateBeforeTanggalSelesai_treatsAsAktifFromAmorLines() {
    List<TransaksiBddAmorLine> lines =
        List.of(
            line(1, LocalDate.of(2026, 1, 31), "400000.00", AmorLineStatuses.POSTED),
            line(2, LocalDate.of(2026, 2, 28), "400000.00", AmorLineStatuses.POSTED),
            line(3, LocalDate.of(2026, 3, 31), "400000.00", AmorLineStatuses.POSTED));

    AsOfProgress p =
        AsOfProgress.compute(
            TransaksiAmorStatuses.SELESAI,
            LocalDate.of(2026, 3, 31),
            NOMINAL,
            lines,
            LocalDate.of(2026, 1, 31),
            SISTEM);

    assertEquals(TransaksiAmorStatuses.AKTIF, p.statusAsOf());
    assertEquals(1, p.bulanKe());
    assertEquals(0, new BigDecimal("400000.00").compareTo(p.sudahDiamor()));
    assertEquals(0, new BigDecimal("800000.00").compareTo(p.sisa()));
  }

  @Test
  void asOf_selesaiHeaderNullTanggalSelesai_fallsBackToMaxJto() {
    List<TransaksiBddAmorLine> lines =
        List.of(
            line(1, LocalDate.of(2026, 1, 31), "400000.00", AmorLineStatuses.POSTED),
            line(2, LocalDate.of(2026, 2, 28), "400000.00", AmorLineStatuses.POSTED),
            line(3, LocalDate.of(2026, 3, 31), "400000.00", AmorLineStatuses.POSTED));

    AsOfProgress selesai =
        AsOfProgress.compute(
            TransaksiAmorStatuses.SELESAI,
            null,
            NOMINAL,
            lines,
            LocalDate.of(2026, 3, 31),
            SISTEM);
    assertEquals(TransaksiAmorStatuses.SELESAI, selesai.statusAsOf());
    assertEquals(0, NOMINAL.compareTo(selesai.sudahDiamor()));

    AsOfProgress before =
        AsOfProgress.compute(
            TransaksiAmorStatuses.SELESAI,
            null,
            NOMINAL,
            lines,
            LocalDate.of(2026, 2, 28),
            SISTEM);
    assertEquals(TransaksiAmorStatuses.AKTIF, before.statusAsOf());
    assertEquals(2, before.bulanKe());
    assertEquals(0, new BigDecimal("800000.00").compareTo(before.sudahDiamor()));
  }

  @Test
  void statusAsOf_helpers() {
    assertEquals(
        TransaksiAmorStatuses.SELESAI,
        LaporanBddService.statusAsOf(
            TransaksiAmorStatuses.SELESAI,
            LocalDate.of(2026, 5, 1),
            LocalDate.of(2026, 5, 1),
            null));
    assertEquals(
        TransaksiAmorStatuses.AKTIF,
        LaporanBddService.statusAsOf(
            TransaksiAmorStatuses.SELESAI,
            LocalDate.of(2026, 5, 2),
            LocalDate.of(2026, 5, 1),
            null));
    assertEquals(
        TransaksiAmorStatuses.MENUNGGU_OTOR,
        LaporanBddService.statusAsOf(
            TransaksiAmorStatuses.MENUNGGU_OTOR, null, LocalDate.of(2026, 5, 1), null));
    assertEquals(
        TransaksiAmorStatuses.SELESAI,
        LaporanBddService.statusAsOf(
            TransaksiAmorStatuses.SELESAI,
            null,
            LocalDate.of(2026, 5, 1),
            LocalDate.of(2026, 4, 30)));
    assertEquals(
        TransaksiAmorStatuses.REVERSED,
        LaporanBddService.statusAsOf(
            TransaksiAmorStatuses.REVERSED, null, LocalDate.of(2026, 5, 1), null));
  }

  @Test
  void asOf_reversed_sisaNolDanTidakDianggapAktif() {
    AsOfProgress p =
        AsOfProgress.compute(
            TransaksiAmorStatuses.REVERSED, null, NOMINAL, sampleSchedule(), SISTEM, SISTEM);
    assertEquals(TransaksiAmorStatuses.REVERSED, p.statusAsOf());
    assertEquals(0, BigDecimal.ZERO.compareTo(p.sisa()));
    assertEquals(0, BigDecimal.ZERO.compareTo(p.sudahDiamor()));
  }

  @Test
  void amorMulaiLabel_indonesian() {
    assertEquals("Akhir bulan ini", LaporanBddService.amorMulaiLabel("AKHIR_BULAN_INI"));
    assertEquals(
        "Akhir bulan berikutnya", LaporanBddService.amorMulaiLabel("AKHIR_BULAN_BERIKUTNYA"));
  }

  private static List<TransaksiBddAmorLine> sampleSchedule() {
    return List.of(
        line(1, LocalDate.of(2026, 1, 31), "400000.00", AmorLineStatuses.POSTED),
        line(2, LocalDate.of(2026, 2, 28), "400000.00", AmorLineStatuses.POSTED),
        line(3, LocalDate.of(2026, 3, 31), "400000.00", AmorLineStatuses.PENDING));
  }

  private static TransaksiBddAmorLine line(
      int noBulan, LocalDate jt, String nominal, String status) {
    TransaksiBddAmorLine l = new TransaksiBddAmorLine();
    l.setNoBulan(noBulan);
    l.setTglJatuhTempo(jt);
    l.setNominal(new BigDecimal(nominal));
    l.setStatus(status);
    return l;
  }
}
