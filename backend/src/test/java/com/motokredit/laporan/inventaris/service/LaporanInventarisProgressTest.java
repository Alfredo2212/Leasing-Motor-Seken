package com.motokredit.laporan.inventaris.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.motokredit.laporan.inventaris.service.LaporanInventarisService.AsOfProgress;
import com.motokredit.laporan.inventaris.service.LaporanInventarisService.Progress;
import com.motokredit.pembukuan.amor.AmorLineStatuses;
import com.motokredit.pembukuan.amor.TransaksiAmorStatuses;
import com.motokredit.pembukuan.inventaris.domain.TransaksiInventarisAmorLine;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Progress list as-of + jadwal: POSTED / proyeksi future / penyelesaian point-in-time. */
class LaporanInventarisProgressTest {

  private static final LocalDate SISTEM = LocalDate.of(2026, 10, 8);
  private static final BigDecimal NOMINAL = new BigDecimal("1200001.00");

  @Test
  void fromStoredLines_countsOnlyPostedAndComputesSisa() {
    BigDecimal nominal = new BigDecimal("1200000.00");
    List<TransaksiInventarisAmorLine> lines =
        List.of(
            line(1, LocalDate.of(2026, 1, 31), "400000.00", AmorLineStatuses.POSTED),
            line(2, LocalDate.of(2026, 2, 28), "400000.00", AmorLineStatuses.POSTED),
            line(3, LocalDate.of(2026, 3, 31), "400000.00", AmorLineStatuses.PENDING));

    Progress p = Progress.fromStoredLines(nominal, lines);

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
    List<TransaksiInventarisAmorLine> lines = sampleSchedule();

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
    assertEquals(0, new BigDecimal("400001.00").compareTo(p.sisa()));
    assertEquals(0, new BigDecimal("400000.00").compareTo(p.susut()));
    assertEquals(0, new BigDecimal("400001.00").compareTo(p.susutAkhir()));
    // PENDING bulan-3 belum dihitung meski JTO <= posisi jika posisi <= sistem? JTO Mar > Feb
    // — hanya 2 POSTED.
  }

  @Test
  void asOf_past_ignoresPendingEvenIfJtoLePosisi() {
    List<TransaksiInventarisAmorLine> lines =
        List.of(
            line(1, LocalDate.of(2026, 1, 31), "400000.00", AmorLineStatuses.POSTED),
            line(2, LocalDate.of(2026, 2, 28), "400000.00", AmorLineStatuses.PENDING),
            line(3, LocalDate.of(2026, 3, 31), "400001.00", AmorLineStatuses.PENDING));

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
    assertEquals(0, new BigDecimal("800001.00").compareTo(p.sisa()));
  }

  @Test
  void asOf_past_excludesLaterPostedWithJtoAfterPosisi() {
    // Backdate: bulan-2/3 sudah POSTED di DB, tapi JTO > posisi → tidak ikut akumulasi
    List<TransaksiInventarisAmorLine> lines =
        List.of(
            line(1, LocalDate.of(2026, 1, 31), "400000.00", AmorLineStatuses.POSTED),
            line(2, LocalDate.of(2026, 2, 28), "400000.00", AmorLineStatuses.POSTED),
            line(3, LocalDate.of(2026, 3, 31), "400001.00", AmorLineStatuses.POSTED));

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
    assertEquals(0, new BigDecimal("800001.00").compareTo(p.sisa()));
  }

  @Test
  void asOf_futureProjection_treatsPendingAsPosted() {
    // posisi > tanggal sistem → PENDING dengan JTO <= posisi dihitung seperti POSTED
    List<TransaksiInventarisAmorLine> lines = sampleSchedule();

    AsOfProgress p =
        AsOfProgress.compute(
            TransaksiAmorStatuses.AKTIF,
            null,
            NOMINAL,
            lines,
            LocalDate.of(2026, 12, 31),
            SISTEM);

    assertEquals(3, p.bulanKe());
    assertEquals(0, NOMINAL.compareTo(p.sudahDiamor()));
    assertEquals(0, BigDecimal.ZERO.compareTo(p.sisa()));
  }

  @Test
  void asOf_future_countsPendingLePosisi_excludesJtoAfterPosisiAndCancelled() {
    // posisi > sistem: POSTED+PENDING dengan JTO<=posisi ikut; CANCELLED & JTO>posisi tidak
    List<TransaksiInventarisAmorLine> lines =
        List.of(
            line(1, LocalDate.of(2026, 9, 30), "400000.00", AmorLineStatuses.POSTED),
            line(2, LocalDate.of(2026, 10, 31), "400000.00", AmorLineStatuses.PENDING),
            line(3, LocalDate.of(2026, 11, 30), "200000.00", AmorLineStatuses.CANCELLED),
            line(4, LocalDate.of(2026, 12, 31), "200001.00", AmorLineStatuses.PENDING));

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
    assertEquals(0, new BigDecimal("400001.00").compareTo(p.sisa()));
  }

  @Test
  void asOf_susutIsFirstLine_susutAkhirIsLastLine_includingRp1Diff() {
    List<TransaksiInventarisAmorLine> lines = sampleSchedule();

    AsOfProgress p =
        AsOfProgress.compute(
            TransaksiAmorStatuses.AKTIF,
            null,
            NOMINAL,
            lines,
            SISTEM,
            SISTEM);

    assertEquals(0, new BigDecimal("400000.00").compareTo(p.susut()));
    assertEquals(0, new BigDecimal("400001.00").compareTo(p.susutAkhir()));
    assertEquals(-1, p.susut().compareTo(p.susutAkhir()));
  }

  @Test
  void asOf_cancelledNeverCounts() {
    List<TransaksiInventarisAmorLine> lines =
        List.of(
            line(1, LocalDate.of(2026, 1, 31), "400000.00", AmorLineStatuses.POSTED),
            line(2, LocalDate.of(2026, 2, 28), "400000.00", AmorLineStatuses.CANCELLED),
            line(3, LocalDate.of(2026, 3, 31), "400001.00", AmorLineStatuses.CANCELLED));

    AsOfProgress future =
        AsOfProgress.compute(
            TransaksiAmorStatuses.SELESAI,
            LocalDate.of(2026, 2, 15),
            NOMINAL,
            lines,
            LocalDate.of(2026, 12, 31),
            SISTEM);

    // SELESAI as-of → akumulasi = nominal, sisa 0; CANCELLED tidak menambah bulanKe
    assertEquals(TransaksiAmorStatuses.SELESAI, future.statusAsOf());
    assertEquals(1, future.bulanKe());
    assertEquals(0, NOMINAL.compareTo(future.sudahDiamor()));
    assertEquals(0, BigDecimal.ZERO.compareTo(future.sisa()));
  }

  @Test
  void asOf_selesaiWhenPenyelesaianLePosisi_forcesFullAkumulasi() {
    List<TransaksiInventarisAmorLine> lines =
        List.of(
            line(1, LocalDate.of(2026, 1, 31), "400000.00", AmorLineStatuses.POSTED),
            line(2, LocalDate.of(2026, 2, 28), "400000.00", AmorLineStatuses.CANCELLED),
            line(3, LocalDate.of(2026, 3, 31), "400001.00", AmorLineStatuses.CANCELLED));

    AsOfProgress p =
        AsOfProgress.compute(
            TransaksiAmorStatuses.SELESAI,
            LocalDate.of(2026, 2, 10),
            NOMINAL,
            lines,
            LocalDate.of(2026, 10, 8),
            SISTEM);

    assertEquals(TransaksiAmorStatuses.SELESAI, p.statusAsOf());
    assertEquals(0, NOMINAL.compareTo(p.sudahDiamor()));
    assertEquals(0, BigDecimal.ZERO.compareTo(p.sisa()));
  }

  @Test
  void asOf_backdateBeforePenyelesaian_treatsAsAktifFromAmorLines() {
    List<TransaksiInventarisAmorLine> lines =
        List.of(
            line(1, LocalDate.of(2026, 1, 31), "400000.00", AmorLineStatuses.POSTED),
            line(2, LocalDate.of(2026, 2, 28), "400000.00", AmorLineStatuses.CANCELLED),
            line(3, LocalDate.of(2026, 3, 31), "400001.00", AmorLineStatuses.CANCELLED));

    AsOfProgress p =
        AsOfProgress.compute(
            TransaksiAmorStatuses.SELESAI,
            LocalDate.of(2026, 2, 15),
            NOMINAL,
            lines,
            LocalDate.of(2026, 2, 10),
            SISTEM);

    assertEquals(TransaksiAmorStatuses.AKTIF, p.statusAsOf());
    assertEquals(1, p.bulanKe());
    assertEquals(0, new BigDecimal("400000.00").compareTo(p.sudahDiamor()));
    assertEquals(0, new BigDecimal("800001.00").compareTo(p.sisa()));
  }

  @Test
  void asOf_backdateBeforePenyelesaian_keepsRp1ResidualWhenScheduleFullyPosted() {
    // Jadwal penuh POSTED total = nominal−1 (residu Rp1), header SELESAI, posisi < penyelesaian
    // → as-of masih AKTIF; akumulasi dari baris; sisa = Rp1 sampai settlement as-of berlaku
    BigDecimal residual = BigDecimal.ONE;
    BigDecimal scheduleTotal = NOMINAL.subtract(residual); // 1_200_000
    List<TransaksiInventarisAmorLine> lines =
        List.of(
            line(1, LocalDate.of(2026, 1, 31), "400000.00", AmorLineStatuses.POSTED),
            line(2, LocalDate.of(2026, 2, 28), "400000.00", AmorLineStatuses.POSTED),
            line(3, LocalDate.of(2026, 3, 31), "400000.00", AmorLineStatuses.POSTED));

    AsOfProgress p =
        AsOfProgress.compute(
            TransaksiAmorStatuses.SELESAI,
            LocalDate.of(2026, 4, 1),
            NOMINAL,
            lines,
            LocalDate.of(2026, 3, 31),
            SISTEM);

    assertEquals(TransaksiAmorStatuses.AKTIF, p.statusAsOf());
    assertEquals(3, p.bulanKe());
    assertEquals(0, scheduleTotal.compareTo(p.sudahDiamor()));
    assertEquals(0, residual.compareTo(p.sisa()));
  }

  @Test
  void statusAsOf_helpers() {
    assertEquals(
        TransaksiAmorStatuses.SELESAI,
        LaporanInventarisService.statusAsOf(
            TransaksiAmorStatuses.SELESAI, LocalDate.of(2026, 5, 1), LocalDate.of(2026, 5, 1)));
    assertEquals(
        TransaksiAmorStatuses.AKTIF,
        LaporanInventarisService.statusAsOf(
            TransaksiAmorStatuses.SELESAI, LocalDate.of(2026, 5, 2), LocalDate.of(2026, 5, 1)));
    assertEquals(
        TransaksiAmorStatuses.MENUNGGU_OTOR,
        LaporanInventarisService.statusAsOf(
            TransaksiAmorStatuses.MENUNGGU_OTOR, null, LocalDate.of(2026, 5, 1)));
    assertEquals(
        TransaksiAmorStatuses.REVERSED,
        LaporanInventarisService.statusAsOf(
            TransaksiAmorStatuses.REVERSED, null, LocalDate.of(2026, 5, 1)));
  }

  @Test
  void asOf_reversed_sisaNolDanTidakDianggapAktif() {
    AsOfProgress p =
        AsOfProgress.compute(
            TransaksiAmorStatuses.REVERSED,
            null,
            NOMINAL,
            sampleSchedule(),
            SISTEM,
            SISTEM);
    assertEquals(TransaksiAmorStatuses.REVERSED, p.statusAsOf());
    assertEquals(0, BigDecimal.ZERO.compareTo(p.sisa()));
    assertEquals(0, BigDecimal.ZERO.compareTo(p.sudahDiamor()));
  }

  @Test
  void amorMulaiLabel_indonesian() {
    assertEquals("Akhir bulan ini", LaporanInventarisService.amorMulaiLabel("AKHIR_BULAN_INI"));
    assertEquals(
        "Akhir bulan berikutnya",
        LaporanInventarisService.amorMulaiLabel("AKHIR_BULAN_BERIKUTNYA"));
  }

  private static List<TransaksiInventarisAmorLine> sampleSchedule() {
    return List.of(
        line(1, LocalDate.of(2026, 1, 31), "400000.00", AmorLineStatuses.POSTED),
        line(2, LocalDate.of(2026, 2, 28), "400000.00", AmorLineStatuses.POSTED),
        line(3, LocalDate.of(2026, 3, 31), "400001.00", AmorLineStatuses.PENDING));
  }

  private static TransaksiInventarisAmorLine line(
      int noBulan, LocalDate jt, String nominal, String status) {
    TransaksiInventarisAmorLine l = new TransaksiInventarisAmorLine();
    l.setNoBulan(noBulan);
    l.setTglJatuhTempo(jt);
    l.setNominal(new BigDecimal(nominal));
    l.setStatus(status);
    return l;
  }
}
