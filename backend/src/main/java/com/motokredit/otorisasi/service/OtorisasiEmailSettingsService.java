package com.motokredit.otorisasi.service;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.edge.EdgeFeatureGate;
import com.motokredit.otorisasi.domain.OtorisasiEmailSettings;
import com.motokredit.otorisasi.repo.OtorisasiEmailSettingsRepository;
import com.motokredit.otorisasi.web.dto.OtorisasiEmailSettingsResponse;
import com.motokredit.otorisasi.web.dto.UpdateOtorisasiEmailSettingsRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OtorisasiEmailSettingsService {

  private final OtorisasiEmailSettingsRepository repository;
  private final MenuAccessService menuAccessService;
  private final EdgeFeatureGate edgeFeatureGate;

  public OtorisasiEmailSettingsService(
      OtorisasiEmailSettingsRepository repository,
      MenuAccessService menuAccessService,
      EdgeFeatureGate edgeFeatureGate) {
    this.repository = repository;
    this.menuAccessService = menuAccessService;
    this.edgeFeatureGate = edgeFeatureGate;
  }

  @Transactional(readOnly = true)
  public OtorisasiEmailSettingsResponse get(UserAccount user) {
    menuAccessService.requireMenu(user, MenuCodes.MASTER_LAINNYA);
    return toResponse(requireRow());
  }

  @Transactional
  public OtorisasiEmailSettingsResponse update(
      UserAccount user, UpdateOtorisasiEmailSettingsRequest request) {
    menuAccessService.requireMenu(user, MenuCodes.MASTER_LAINNYA);
    OtorisasiEmailSettings row = requireRow();
    if (request.masterOn() != null) {
      row.setMasterOn(request.masterOn());
    }
    if (request.requestCore() != null) {
      row.setRequestCore(request.requestCore());
    }
    if (request.requestEdge() != null) {
      row.setRequestEdge(request.requestEdge());
    }
    if (request.statusCore() != null) {
      row.setStatusCore(request.statusCore());
    }
    if (request.statusEdge() != null) {
      row.setStatusEdge(request.statusEdge());
    }
    // Tanpa lisensi Edge → child Edge dipaksa off.
    if (!edgeFeatureGate.isEdgeLicensed()) {
      row.setRequestEdge(false);
      row.setStatusEdge(false);
    }
    if (!row.isMasterOn()) {
      // Master off: child ikut off di response/efektif; simpan flag child tetap untuk restore UX.
    }
    row.touchUpdatedAt();
    repository.save(row);
    return toResponse(row);
  }

  private OtorisasiEmailSettings requireRow() {
    return repository
        .findById(OtorisasiEmailSettings.SINGLETON_ID)
        .orElseGet(
            () -> {
              OtorisasiEmailSettings created = new OtorisasiEmailSettings();
              return repository.save(created);
            });
  }

  private OtorisasiEmailSettingsResponse toResponse(OtorisasiEmailSettings row) {
    boolean edgeOk = edgeFeatureGate.isEdgeLicensed();
    return new OtorisasiEmailSettingsResponse(
        row.isMasterOn(),
        row.isRequestCore(),
        edgeOk && row.isRequestEdge(),
        row.isStatusCore(),
        edgeOk && row.isStatusEdge(),
        edgeOk,
        row.getUpdatedAt());
  }
}
