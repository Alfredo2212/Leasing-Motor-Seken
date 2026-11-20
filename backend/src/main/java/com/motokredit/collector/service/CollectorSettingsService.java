package com.motokredit.collector.service;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.collector.domain.CollectorSettings;
import com.motokredit.collector.repo.CollectorSettingsRepository;
import com.motokredit.collector.web.dto.CollectorKolFlagsDto;
import com.motokredit.collector.web.dto.CollectorSettingsResponse;
import com.motokredit.collector.web.dto.UpdateCollectorSettingsRequest;
import com.motokredit.common.web.ApiException;
import com.motokredit.edge.EdgeFeatureGate;
import com.motokredit.edge.sync.EdgeSyncWorker;
import java.time.Instant;
import org.springframework.context.annotation.Lazy;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CollectorSettingsService {

  private final CollectorSettingsRepository repository;
  private final MenuAccessService menuAccessService;
  private final EdgeFeatureGate edgeFeatureGate;
  private final EdgeSyncWorker edgeSyncWorker;

  public CollectorSettingsService(
      CollectorSettingsRepository repository,
      MenuAccessService menuAccessService,
      EdgeFeatureGate edgeFeatureGate,
      @Lazy EdgeSyncWorker edgeSyncWorker) {
    this.repository = repository;
    this.menuAccessService = menuAccessService;
    this.edgeFeatureGate = edgeFeatureGate;
    this.edgeSyncWorker = edgeSyncWorker;
  }

  @Transactional(readOnly = true)
  public CollectorSettingsResponse get(UserAccount user) {
    requireAccess(user);
    return toResponse(requireRow());
  }

  @Transactional
  public CollectorSettingsResponse update(UserAccount user, UpdateCollectorSettingsRequest request) {
    requireAccess(user);
    CollectorSettingsValidator.validate(request);
    CollectorSettings row = requireRow();
    boolean poolChanged = poolChanged(row, request);
    boolean pantauChanged = pantauChanged(row, request);

    row.setPoolX(request.poolX());
    applyPoolKol(row, request.poolKol());
    row.setSetoranOn(request.setoranOn());
    row.setSetoranX(request.setoranX());
    applySetoranKol(row, request.setoranKol());
    row.setNplOn(request.nplOn());
    row.setNplXmin(request.nplXmin());
    row.setNplW(request.nplW());
    row.setUpdatedAt(Instant.now());
    repository.save(row);

    if (poolChanged) {
      edgeSyncWorker.enqueueCollectorPool();
      edgeSyncWorker.enqueueCollectorAngsuran();
    }
    if (pantauChanged) {
      edgeSyncWorker.enqueueCollectorPantau();
    }
    return toResponse(row);
  }

  @Transactional(readOnly = true)
  public CollectorSettings requireRow() {
    return repository
        .findById(CollectorSettings.SINGLETON_ID)
        .orElseThrow(
            () ->
                new ApiException(
                    HttpStatus.INTERNAL_SERVER_ERROR, "Pengaturan Collector belum tersedia."));
  }

  private void requireAccess(UserAccount user) {
    edgeFeatureGate.requireEdgeLicensed();
    menuAccessService.requireMenu(user, MenuCodes.MASTER_LAINNYA);
  }

  private static boolean poolChanged(CollectorSettings row, UpdateCollectorSettingsRequest request) {
    return row.getPoolX() != request.poolX()
        || row.isPoolKolL() != request.poolKol().l()
        || row.isPoolKolDpk() != request.poolKol().dpk()
        || row.isPoolKolKl() != request.poolKol().kl()
        || row.isPoolKolD() != request.poolKol().d()
        || row.isPoolKolM() != request.poolKol().m();
  }

  private static boolean pantauChanged(
      CollectorSettings row, UpdateCollectorSettingsRequest request) {
    return row.isSetoranOn() != request.setoranOn()
        || row.getSetoranX() != request.setoranX()
        || row.isSetoranKolL() != request.setoranKol().l()
        || row.isSetoranKolDpk() != request.setoranKol().dpk()
        || row.isSetoranKolKl() != request.setoranKol().kl()
        || row.isSetoranKolD() != request.setoranKol().d()
        || row.isSetoranKolM() != request.setoranKol().m()
        || row.isNplOn() != request.nplOn()
        || row.getNplXmin() != request.nplXmin()
        || row.getNplW() != request.nplW();
  }

  private static void applyPoolKol(CollectorSettings row, CollectorKolFlagsDto kol) {
    row.setPoolKolL(kol.l());
    row.setPoolKolDpk(kol.dpk());
    row.setPoolKolKl(kol.kl());
    row.setPoolKolD(kol.d());
    row.setPoolKolM(kol.m());
  }

  private static void applySetoranKol(CollectorSettings row, CollectorKolFlagsDto kol) {
    row.setSetoranKolL(kol.l());
    row.setSetoranKolDpk(kol.dpk());
    row.setSetoranKolKl(kol.kl());
    row.setSetoranKolD(kol.d());
    row.setSetoranKolM(kol.m());
  }

  static CollectorSettingsResponse toResponse(CollectorSettings row) {
    return new CollectorSettingsResponse(
        row.getPoolX(),
        new CollectorKolFlagsDto(
            row.isPoolKolL(),
            row.isPoolKolDpk(),
            row.isPoolKolKl(),
            row.isPoolKolD(),
            row.isPoolKolM()),
        row.isSetoranOn(),
        row.getSetoranX(),
        new CollectorKolFlagsDto(
            row.isSetoranKolL(),
            row.isSetoranKolDpk(),
            row.isSetoranKolKl(),
            row.isSetoranKolD(),
            row.isSetoranKolM()),
        row.isNplOn(),
        row.getNplXmin(),
        row.getNplW(),
        row.getUpdatedAt());
  }
}
