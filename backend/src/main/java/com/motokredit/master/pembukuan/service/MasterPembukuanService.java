package com.motokredit.master.pembukuan.service;

import com.motokredit.common.web.ApiException;
import com.motokredit.master.coa.domain.ChartOfAccount;
import com.motokredit.master.coa.repo.ChartOfAccountRepository;
import com.motokredit.master.coa.service.CoaService;
import com.motokredit.master.pembukuan.domain.MasterPembukuanGlobal;
import com.motokredit.master.pembukuan.domain.MasterPembukuanJenis;
import com.motokredit.master.pembukuan.repo.MasterPembukuanGlobalRepository;
import com.motokredit.master.pembukuan.web.dto.MasterPembukuanBddResponse;
import com.motokredit.master.pembukuan.web.dto.MasterPembukuanInventarisResponse;
import com.motokredit.master.pembukuan.web.dto.MasterPembukuanPersediaanResponse;
import com.motokredit.master.pembukuan.web.dto.UpdateMasterPembukuanBddRequest;
import com.motokredit.master.pembukuan.web.dto.UpdateMasterPembukuanInventarisRequest;
import com.motokredit.master.pembukuan.web.dto.UpdateMasterPembukuanPersediaanRequest;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Master Pembukuan — induk COA L2–L4 untuk Inventaris, BDD, dan Persediaan.
 */
@Service
public class MasterPembukuanService {

  public static final String MSG_COA_BELUM_DIATUR = "COA Belum diatur";

  public static final String MSG_INVENTARIS_OVERLAP =
      "COA Inventaris Berwujud dan Tidak Berwujud tidak boleh overlap.";

  public static final String MSG_PERSEDIAAN_OVERLAP =
      "COA Persediaan Kendaraan dan Lainnya tidak boleh overlap.";

  private final MasterPembukuanGlobalRepository globalRepository;
  private final ChartOfAccountRepository coaRepository;
  private final CoaService coaService;

  public MasterPembukuanService(
      MasterPembukuanGlobalRepository globalRepository,
      ChartOfAccountRepository coaRepository,
      CoaService coaService) {
    this.globalRepository = globalRepository;
    this.coaRepository = coaRepository;
    this.coaService = coaService;
  }

  @Transactional(readOnly = true)
  public MasterPembukuanInventarisResponse getInventaris() {
    return toInventarisResponse(requireGlobal());
  }

  @Transactional
  public MasterPembukuanInventarisResponse updateInventaris(
      Long actorUserId, UpdateMasterPembukuanInventarisRequest request) {
    MasterPembukuanGlobal row = requireGlobal();
    Long berwujudId =
        resolveParentOrNull(request == null ? null : request.berwujudCoaId(), "Inventaris Berwujud");
    Long tidakBerwujudId =
        resolveParentOrNull(
            request == null ? null : request.tidakBerwujudCoaId(), "Inventaris Tidak Berwujud");
    assertNoOverlap(berwujudId, tidakBerwujudId, MSG_INVENTARIS_OVERLAP);
    row.setInventarisBerwujudCoaId(berwujudId);
    row.setInventarisTidakBerwujudCoaId(tidakBerwujudId);
    row.setUpdatedBy(actorUserId);
    row.touchUpdatedAt();
    globalRepository.save(row);
    coaService.markUsed(berwujudId);
    coaService.markUsed(tidakBerwujudId);
    return toInventarisResponse(row);
  }

  @Transactional(readOnly = true)
  public MasterPembukuanBddResponse getBdd() {
    return toBddResponse(requireGlobal());
  }

  @Transactional
  public MasterPembukuanBddResponse updateBdd(
      Long actorUserId, UpdateMasterPembukuanBddRequest request) {
    MasterPembukuanGlobal row = requireGlobal();
    Long bddId = resolveParentOrNull(request == null ? null : request.bddCoaId(), "BDD");
    row.setBddCoaId(bddId);
    row.setUpdatedBy(actorUserId);
    row.touchUpdatedAt();
    globalRepository.save(row);
    coaService.markUsed(bddId);
    return toBddResponse(row);
  }

  @Transactional(readOnly = true)
  public MasterPembukuanPersediaanResponse getPersediaan() {
    return toPersediaanResponse(requireGlobal());
  }

  @Transactional
  public MasterPembukuanPersediaanResponse updatePersediaan(
      Long actorUserId, UpdateMasterPembukuanPersediaanRequest request) {
    MasterPembukuanGlobal row = requireGlobal();
    Long kendaraanId =
        resolveParentOrNull(
            request == null ? null : request.kendaraanCoaId(), "Persediaan Kendaraan");
    Long lainnyaId =
        resolveParentOrNull(request == null ? null : request.lainnyaCoaId(), "Persediaan Lainnya");
    assertNoOverlap(kendaraanId, lainnyaId, MSG_PERSEDIAAN_OVERLAP);
    row.setPersediaanKendaraanCoaId(kendaraanId);
    row.setPersediaanLainnyaCoaId(lainnyaId);
    row.setUpdatedBy(actorUserId);
    row.touchUpdatedAt();
    globalRepository.save(row);
    coaService.markUsed(kendaraanId);
    coaService.markUsed(lainnyaId);
    return toPersediaanResponse(row);
  }

  @Transactional(readOnly = true)
  public boolean isLengkap(MasterPembukuanJenis jenis) {
    MasterPembukuanGlobal row = requireGlobal();
    return switch (jenis) {
      case INVENTARIS_BERWUJUD -> row.isInventarisBerwujudLengkap();
      case INVENTARIS_TIDAK_BERWUJUD -> row.isInventarisTidakBerwujudLengkap();
      case BDD -> row.isBddLengkap();
      case PERSEDIAAN_KENDARAAN -> row.isPersediaanKendaraanLengkap();
      case PERSEDIAAN_LAINNYA -> row.isPersediaanLainnyaLengkap();
    };
  }

  /** Gate transaksi — 400 jika induk jenis belum diatur. */
  @Transactional(readOnly = true)
  public void requireLengkap(MasterPembukuanJenis jenis) {
    if (!isLengkap(jenis)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_COA_BELUM_DIATUR);
    }
  }

  @Transactional(readOnly = true)
  public Long requireParentCoaId(MasterPembukuanJenis jenis) {
    requireLengkap(jenis);
    MasterPembukuanGlobal row = requireGlobal();
    return switch (jenis) {
      case INVENTARIS_BERWUJUD -> row.getInventarisBerwujudCoaId();
      case INVENTARIS_TIDAK_BERWUJUD -> row.getInventarisTidakBerwujudCoaId();
      case BDD -> row.getBddCoaId();
      case PERSEDIAAN_KENDARAAN -> row.getPersediaanKendaraanCoaId();
      case PERSEDIAAN_LAINNYA -> row.getPersediaanLainnyaCoaId();
    };
  }

  @Transactional(readOnly = true)
  public boolean isInventarisBerwujudLengkap() {
    return isLengkap(MasterPembukuanJenis.INVENTARIS_BERWUJUD);
  }

  @Transactional(readOnly = true)
  public boolean isInventarisTidakBerwujudLengkap() {
    return isLengkap(MasterPembukuanJenis.INVENTARIS_TIDAK_BERWUJUD);
  }

  @Transactional(readOnly = true)
  public boolean isBddLengkap() {
    return isLengkap(MasterPembukuanJenis.BDD);
  }

  @Transactional(readOnly = true)
  public boolean isPersediaanKendaraanLengkap() {
    return isLengkap(MasterPembukuanJenis.PERSEDIAAN_KENDARAAN);
  }

  @Transactional(readOnly = true)
  public boolean isPersediaanLainnyaLengkap() {
    return isLengkap(MasterPembukuanJenis.PERSEDIAAN_LAINNYA);
  }

  private Long resolveParentOrNull(Long coaId, String label) {
    if (coaId == null) {
      return null;
    }
    return coaService.requireHeaderParentLevel2to4(coaId, label).getId();
  }

  /**
   * Tolak jika dua induk sama, satu ancestor/descendant yang lain, atau set leaf keturunan
   * beririsan.
   */
  private void assertNoOverlap(Long firstId, Long secondId, String message) {
    if (firstId == null || secondId == null) {
      return;
    }
    List<Long> ids = List.of(firstId, secondId);
    if (firstId.equals(secondId)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, message);
    }
    List<Set<Long>> trees = new ArrayList<>(2);
    List<Set<Long>> leafSets = new ArrayList<>(2);
    for (Long id : ids) {
      Set<Long> tree = coaService.collectSelfAndDescendantIds(id);
      trees.add(tree);
      Set<Long> leaves = new HashSet<>();
      for (Long nodeId : tree) {
        ChartOfAccount coa = coaRepository.findById(nodeId).orElse(null);
        if (coa != null && coa.getLevel() == 5) {
          leaves.add(nodeId);
        }
      }
      leafSets.add(leaves);
    }
    if (trees.get(0).contains(secondId) || trees.get(1).contains(firstId)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, message);
    }
    Set<Long> intersect = new HashSet<>(leafSets.get(0));
    intersect.retainAll(leafSets.get(1));
    if (!intersect.isEmpty()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, message);
    }
  }

  private MasterPembukuanGlobal requireGlobal() {
    return globalRepository
        .findById(MasterPembukuanGlobal.SINGLETON_ID)
        .orElseGet(
            () -> {
              MasterPembukuanGlobal created = new MasterPembukuanGlobal();
              created.setId(MasterPembukuanGlobal.SINGLETON_ID);
              return globalRepository.save(created);
            });
  }

  private MasterPembukuanInventarisResponse toInventarisResponse(MasterPembukuanGlobal row) {
    return new MasterPembukuanInventarisResponse(
        row.getInventarisBerwujudCoaId(),
        labelOf(row.getInventarisBerwujudCoaId()),
        row.getInventarisTidakBerwujudCoaId(),
        labelOf(row.getInventarisTidakBerwujudCoaId()),
        row.isInventarisBerwujudLengkap(),
        row.isInventarisTidakBerwujudLengkap(),
        row.getUpdatedAt());
  }

  private MasterPembukuanBddResponse toBddResponse(MasterPembukuanGlobal row) {
    return new MasterPembukuanBddResponse(
        row.getBddCoaId(),
        labelOf(row.getBddCoaId()),
        row.isBddLengkap(),
        row.getUpdatedAt());
  }

  private MasterPembukuanPersediaanResponse toPersediaanResponse(MasterPembukuanGlobal row) {
    return new MasterPembukuanPersediaanResponse(
        row.getPersediaanKendaraanCoaId(),
        labelOf(row.getPersediaanKendaraanCoaId()),
        row.getPersediaanLainnyaCoaId(),
        labelOf(row.getPersediaanLainnyaCoaId()),
        row.isPersediaanKendaraanLengkap(),
        row.isPersediaanLainnyaLengkap(),
        row.getUpdatedAt());
  }

  private String labelOf(Long coaId) {
    if (coaId == null) {
      return null;
    }
    return coaRepository
        .findById(coaId)
        .map(c -> c.getKode() + " — " + c.getNama())
        .orElse(null);
  }
}
