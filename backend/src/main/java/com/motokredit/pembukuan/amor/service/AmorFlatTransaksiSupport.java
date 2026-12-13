package com.motokredit.pembukuan.amor.service;

import com.motokredit.common.web.ApiException;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.master.coa.domain.ChartOfAccount;
import com.motokredit.master.coa.service.CoaService;
import com.motokredit.master.coa.web.dto.CoaNodeResponse;
import com.motokredit.master.pembukuan.domain.MasterPembukuanJenis;
import com.motokredit.master.pembukuan.service.MasterPembukuanService;
import com.motokredit.master.transaksi.service.MasterTransaksiService;
import com.motokredit.pembukuan.amor.AmorFlatScheduleGenerator;
import com.motokredit.pembukuan.amor.AmorMulaiMode;
import com.motokredit.pembukuan.amor.AmorScheduleLine;
import com.motokredit.pembukuan.amor.AmorValidatedPlan;
import com.motokredit.pembukuan.amor.web.dto.AmorFlatPreviewResponse;
import com.motokredit.pembukuan.amor.web.dto.AmorFlatPreviewRow;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Validasi bersama + dry-run / rencana jadwal flat Inventaris/BDD.
 */
@Service
public class AmorFlatTransaksiSupport {

  public static final int MAX_JANGKA_BULAN = 600;
  public static final String MODE_AMOR_FLAT = "FLAT";

  private final SystemDateService systemDateService;
  private final MasterPembukuanService masterPembukuanService;
  private final CoaService coaService;
  private final MasterTransaksiService masterTransaksiService;

  public AmorFlatTransaksiSupport(
      SystemDateService systemDateService,
      MasterPembukuanService masterPembukuanService,
      CoaService coaService,
      MasterTransaksiService masterTransaksiService) {
    this.systemDateService = systemDateService;
    this.masterPembukuanService = masterPembukuanService;
    this.coaService = coaService;
    this.masterTransaksiService = masterTransaksiService;
  }

  /** Status induk yang sudah disimpan di Master — tidak mensyaratkan menu Master Pembukuan. */
  @Transactional(readOnly = true)
  public boolean isIndukLengkap(MasterPembukuanJenis jenis) {
    return masterPembukuanService.isLengkap(jenis);
  }

  @Transactional(readOnly = true)
  public List<CoaNodeResponse> listPair1DebetOptions(MasterPembukuanJenis jenis) {
    Long parentId = masterPembukuanService.requireParentCoaId(jenis);
    return coaService.listDescendantLeavesForTransaksi(parentId);
  }

  /**
   * Leaf bebas untuk Pair 1 Kredit / Pair 2 Debet / Pair 2 Kredit — exclude COA Master Transaksi
   * (Titipan Nasabah, semua Kas). Non Tunai boleh dipilih.
   */
  @Transactional(readOnly = true)
  public List<CoaNodeResponse> listFreeLeafOptions() {
    Set<Long> reserved = masterTransaksiService.collectReservedCoaIdsForAmorFreeSlots();
    return coaService.listLeavesForTransaksi().stream()
        .filter(n -> !reserved.contains(n.id()))
        .toList();
  }

  /**
   * Bangun preview jadwal + validasi master/COA. Tidak menulis DB.
   * Pair 2 Debet & Kredit = leaf bebas (user pick).
   */
  @Transactional(readOnly = true)
  public AmorFlatPreviewResponse preview(
      MasterPembukuanJenis masterJenis,
      String keterangan,
      BigDecimal nominalRaw,
      Integer jangkaWaktuBulan,
      String amorMulaiRaw,
      Long coaPair1DebetId,
      Long coaPair1KreditId,
      Long coaPair2DebetId,
      Long coaPair2KreditId) {
    AmorValidatedPlan plan =
        validateAndPlan(
            masterJenis,
            keterangan,
            nominalRaw,
            jangkaWaktuBulan,
            amorMulaiRaw,
            coaPair1DebetId,
            coaPair1KreditId,
            coaPair2DebetId,
            coaPair2KreditId);
    BigDecimal total = AmorFlatScheduleGenerator.sumNominal(plan.jadwal());
    BigDecimal penyisihan = penyisihanAsetAktif(masterJenis);
    BigDecimal expectedTotal = plan.nominal().subtract(penyisihan);
    List<AmorFlatPreviewRow> jadwal =
        plan.jadwal().stream()
            .map(l -> new AmorFlatPreviewRow(l.noBulan(), l.tglJatuhTempo(), l.nominal()))
            .toList();
    return new AmorFlatPreviewResponse(
        plan.tanggalSet(),
        plan.amorMulai().name(),
        MODE_AMOR_FLAT,
        plan.nominal(),
        plan.jangkaWaktuBulan(),
        total,
        total.compareTo(expectedTotal) == 0,
        penyisihan,
        plan.coaPair1DebetId(),
        plan.coaPair1KreditId(),
        plan.coaPair2DebetId(),
        plan.coaPair2KreditId(),
        jadwal);
  }

  /**
   * Validasi master/COA + bangun jadwal flat. Tidak menulis DB.
   * Pair 2 Debet & Kredit = leaf bebas. {@code tanggalSet} = tanggal bisnis sistem saat dipanggil.
   */
  @Transactional(readOnly = true)
  public AmorValidatedPlan validateAndPlan(
      MasterPembukuanJenis masterJenis,
      String keteranganRaw,
      BigDecimal nominalRaw,
      Integer jangkaWaktuBulan,
      String amorMulaiRaw,
      Long coaPair1DebetId,
      Long coaPair1KreditId,
      Long coaPair2DebetId,
      Long coaPair2KreditId) {
    String keterangan = requireKeterangan(keteranganRaw);
    BigDecimal nominal = requireIntegerRupiah(nominalRaw);
    boolean leaveResidual = leaveResidualOneRupiah(masterJenis);
    if (leaveResidual && nominal.compareTo(BigDecimal.ONE) <= 0) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Nominal Inventaris harus lebih dari Rp1 (Rp1 disisihkan sebagai penyisihan aset aktif).");
    }
    int jangka = requireJangka(jangkaWaktuBulan);
    AmorMulaiMode mode = AmorMulaiMode.fromCode(amorMulaiRaw);

    Long parentId = masterPembukuanService.requireParentCoaId(masterJenis);
    ChartOfAccount pair1Debet =
        requireLeafUnderParent(parentId, coaPair1DebetId, "Pair 1 Debet");
    ChartOfAccount pair1Kredit = requireFreeLeaf(coaPair1KreditId, "Pair 1 Kredit");
    ChartOfAccount pair2Debet = requireFreeLeaf(coaPair2DebetId, "Pair 2 Debet");
    ChartOfAccount pair2Kredit = requireFreeLeaf(coaPair2KreditId, "Pair 2 Kredit");
    if (Objects.equals(pair1Debet.getId(), pair1Kredit.getId())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Pair 1 Debet dan Kredit tidak boleh sama.");
    }
    if (Objects.equals(pair2Debet.getId(), pair2Kredit.getId())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Pair 2 Debet dan Kredit tidak boleh sama.");
    }

    LocalDate tanggalSet = systemDateService.current();
    List<AmorScheduleLine> lines =
        AmorFlatScheduleGenerator.generate(nominal, jangka, mode, tanggalSet, leaveResidual);
    return new AmorValidatedPlan(
        keterangan,
        nominal,
        jangka,
        mode,
        parentId,
        pair1Debet.getId(),
        pair1Kredit.getId(),
        pair2Debet.getId(),
        pair2Kredit.getId(),
        tanggalSet,
        lines);
  }

  public static String requireKeterangan(String keterangan) {
    if (keterangan == null || keterangan.isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Keterangan wajib diisi.");
    }
    String trimmed = keterangan.trim();
    if (trimmed.length() > 1000) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Keterangan maksimal 1000 karakter.");
    }
    return trimmed;
  }

  public static BigDecimal requireIntegerRupiah(BigDecimal nominal) {
    if (nominal == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Nominal wajib diisi.");
    }
    if (nominal.compareTo(BigDecimal.ZERO) <= 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Nominal harus lebih dari 0.");
    }
    if (nominal.remainder(BigDecimal.ONE).compareTo(BigDecimal.ZERO) != 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Nominal harus bilangan bulat (tanpa sen).");
    }
    return nominal.setScale(0, RoundingMode.UNNECESSARY);
  }

  /** Inventaris menyisihkan Rp1; BDD tidak. */
  public static boolean leaveResidualOneRupiah(MasterPembukuanJenis masterJenis) {
    return masterJenis == MasterPembukuanJenis.INVENTARIS_BERWUJUD
        || masterJenis == MasterPembukuanJenis.INVENTARIS_TIDAK_BERWUJUD;
  }

  public static BigDecimal penyisihanAsetAktif(MasterPembukuanJenis masterJenis) {
    return leaveResidualOneRupiah(masterJenis) ? BigDecimal.ONE : BigDecimal.ZERO;
  }

  public static int requireJangka(Integer jangkaWaktuBulan) {
    if (jangkaWaktuBulan == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Jangka waktu wajib diisi.");
    }
    if (jangkaWaktuBulan < 1) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Jangka waktu minimal 1 bulan.");
    }
    if (jangkaWaktuBulan > MAX_JANGKA_BULAN) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Jangka waktu maksimal " + MAX_JANGKA_BULAN + " bulan.");
    }
    return jangkaWaktuBulan;
  }

  public ChartOfAccount requireLeafUnderParent(Long parentId, Long leafId, String label) {
    if (leafId == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "COA " + label + " wajib dipilih.");
    }
    ChartOfAccount leaf = coaService.requireLeafForTransaksi(leafId, label);
    if (Objects.equals(parentId, leafId)
        || !coaService.collectSelfAndDescendantIds(parentId).contains(leafId)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "COA " + label + " harus leaf di bawah induk Master Pembukuan.");
    }
    return leaf;
  }

  /** Leaf postable bebas — tolak COA reserved Master Transaksi. */
  public ChartOfAccount requireFreeLeaf(Long leafId, String label) {
    if (leafId == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "COA " + label + " wajib dipilih.");
    }
    ChartOfAccount leaf = coaService.requireLeafForTransaksi(leafId, label);
    masterTransaksiService.requireNotReservedForAmorFreeSlot(leaf.getId(), label);
    return leaf;
  }
}
