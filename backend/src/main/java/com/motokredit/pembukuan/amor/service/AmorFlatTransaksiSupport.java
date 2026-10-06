package com.motokredit.pembukuan.amor.service;

import com.motokredit.common.web.ApiException;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.master.coa.domain.ChartOfAccount;
import com.motokredit.master.coa.service.CoaService;
import com.motokredit.master.coa.web.dto.CoaNodeResponse;
import com.motokredit.master.pembukuan.domain.MasterPembukuanJenis;
import com.motokredit.master.pembukuan.service.MasterPembukuanService;
import com.motokredit.pembukuan.amor.AmorFlatScheduleGenerator;
import com.motokredit.pembukuan.amor.AmorMulaiMode;
import com.motokredit.pembukuan.amor.AmorScheduleLine;
import com.motokredit.pembukuan.amor.web.dto.AmorFlatPreviewResponse;
import com.motokredit.pembukuan.amor.web.dto.AmorFlatPreviewRow;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Validasi bersama + dry-run jadwal flat Inventaris/BDD. Persist & otorisasi di phase berikutnya.
 */
@Service
public class AmorFlatTransaksiSupport {

  public static final int MAX_JANGKA_BULAN = 600;
  public static final String MODE_AMOR_FLAT = "FLAT";

  private final SystemDateService systemDateService;
  private final MasterPembukuanService masterPembukuanService;
  private final CoaService coaService;

  public AmorFlatTransaksiSupport(
      SystemDateService systemDateService,
      MasterPembukuanService masterPembukuanService,
      CoaService coaService) {
    this.systemDateService = systemDateService;
    this.masterPembukuanService = masterPembukuanService;
    this.coaService = coaService;
  }

  @Transactional(readOnly = true)
  public List<CoaNodeResponse> listPair1DebetOptions(MasterPembukuanJenis jenis) {
    Long parentId = masterPembukuanService.requireParentCoaId(jenis);
    return coaService.listDescendantLeavesForTransaksi(parentId);
  }

  @Transactional(readOnly = true)
  public List<CoaNodeResponse> listFreeLeafOptions() {
    return coaService.listLeavesForTransaksi();
  }

  /**
   * Bangun preview jadwal + validasi master/COA. Tidak menulis DB.
   *
   * @return preview; Pair 2 Kredit selalu = Pair 1 Debet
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
      Long coaPair2DebetId) {
    requireKeterangan(keterangan);
    BigDecimal nominal = requireIntegerRupiah(nominalRaw);
    int jangka = requireJangka(jangkaWaktuBulan);
    AmorMulaiMode mode = AmorMulaiMode.fromCode(amorMulaiRaw);

    Long parentId = masterPembukuanService.requireParentCoaId(masterJenis);
    ChartOfAccount pair1Debet =
        requireLeafUnderParent(parentId, coaPair1DebetId, "Pair 1 Debet");
    ChartOfAccount pair1Kredit =
        coaService.requireLeafForTransaksi(coaPair1KreditId, "Pair 1 Kredit");
    ChartOfAccount pair2Debet =
        coaService.requireLeafForTransaksi(coaPair2DebetId, "Pair 2 Debet");
    Long pair2KreditId = pair1Debet.getId();

    LocalDate tanggalSet = systemDateService.current();
    List<AmorScheduleLine> lines =
        AmorFlatScheduleGenerator.generate(nominal, jangka, mode, tanggalSet);
    BigDecimal total = AmorFlatScheduleGenerator.sumNominal(lines);
    List<AmorFlatPreviewRow> jadwal =
        lines.stream()
            .map(l -> new AmorFlatPreviewRow(l.noBulan(), l.tglJatuhTempo(), l.nominal()))
            .toList();

    return new AmorFlatPreviewResponse(
        tanggalSet,
        mode.name(),
        MODE_AMOR_FLAT,
        nominal,
        jangka,
        total,
        total.compareTo(nominal) == 0,
        pair1Debet.getId(),
        pair1Kredit.getId(),
        pair2Debet.getId(),
        pair2KreditId,
        jadwal);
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

  private ChartOfAccount requireLeafUnderParent(Long parentId, Long leafId, String label) {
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
}
