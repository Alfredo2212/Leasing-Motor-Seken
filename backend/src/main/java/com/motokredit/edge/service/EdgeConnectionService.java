package com.motokredit.edge.service;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.common.web.ApiException;
import com.motokredit.edge.EdgeFeatureGate;
import com.motokredit.edge.domain.EdgeConnectionSettings;
import com.motokredit.edge.repo.EdgeConnectionSettingsRepository;
import com.motokredit.edge.sync.EdgeSyncWorker;
import com.motokredit.edge.web.dto.EdgeConnectionSettingsResponse;
import com.motokredit.edge.web.dto.UpdateEdgeConnectionRequest;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EdgeConnectionService {

  private final EdgeConnectionSettingsRepository repository;
  private final EdgeFeatureGate edgeFeatureGate;
  private final MenuAccessService menuAccessService;
  private final EdgeSyncWorker edgeSyncWorker;

  public EdgeConnectionService(
      EdgeConnectionSettingsRepository repository,
      EdgeFeatureGate edgeFeatureGate,
      MenuAccessService menuAccessService,
      EdgeSyncWorker edgeSyncWorker) {
    this.repository = repository;
    this.edgeFeatureGate = edgeFeatureGate;
    this.menuAccessService = menuAccessService;
    this.edgeSyncWorker = edgeSyncWorker;
  }

  @Transactional(readOnly = true)
  public EdgeConnectionSettingsResponse get(UserAccount user) {
    requireAccess(user);
    return toResponse(requireRow());
  }

  @Transactional
  public EdgeConnectionSettingsResponse update(UserAccount user, UpdateEdgeConnectionRequest request) {
    requireAccess(user);
    EdgeConnectionSettings row = requireRow();
    if (request.baseUrl() != null) {
      String url = request.baseUrl().trim();
      row.setBaseUrl(url.isEmpty() ? null : url);
    }
    if (Boolean.TRUE.equals(request.clearApiKey())) {
      row.setApiKey(null);
    } else if (request.apiKey() != null) {
      String key = request.apiKey().trim();
      row.setApiKey(key.isEmpty() ? null : key);
    }
    if (request.intervalMinutes() != null) {
      row.setIntervalMinutes(request.intervalMinutes());
    }
    row.setUpdatedAt(Instant.now());
    repository.save(row);
    edgeSyncWorker.refreshSchedule();
    return toResponse(row);
  }

  @Transactional
  public EdgeConnectionSettingsResponse runNow(UserAccount user) {
    requireAccess(user);
    edgeFeatureGate.requireEdgeLicensed();
    EdgeConnectionSettings row = requireRow();
    if (row.getBaseUrl() == null || row.getBaseUrl().isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "URL Edge belum diisi.");
    }
    if (row.getApiKey() == null || row.getApiKey().isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "API key Edge belum diisi.");
    }
    boolean queued = edgeSyncWorker.enqueueFullCycleManual();
    if (!queued) {
      throw new ApiException(
          HttpStatus.CONFLICT, "Sinkronisasi Edge sedang berjalan. Coba lagi sebentar.");
    }
    row.setLastStatus("QUEUED");
    row.setLastMessage("Permintaan jalankan sekarang masuk antrian.");
    row.setUpdatedAt(Instant.now());
    repository.save(row);
    return toResponse(row);
  }

  @Transactional
  public void recordRunResult(String status, String message) {
    EdgeConnectionSettings row = requireRow();
    row.setLastRunAt(Instant.now());
    row.setLastStatus(status);
    row.setLastMessage(message == null ? null : truncate(message, 512));
    row.setUpdatedAt(Instant.now());
    repository.save(row);
  }

  @Transactional(readOnly = true)
  public EdgeConnectionSettings requireRow() {
    return repository
        .findById(EdgeConnectionSettings.SINGLETON_ID)
        .orElseThrow(
            () ->
                new ApiException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Pengaturan koneksi Edge belum diinisialisasi. Jalankan migrasi V108."));
  }

  private void requireAccess(UserAccount user) {
    edgeFeatureGate.requireEdgeLicensed();
    menuAccessService.requireMenu(user, MenuCodes.SETTING_JADWAL_OTOMATISASI);
  }

  private static EdgeConnectionSettingsResponse toResponse(EdgeConnectionSettings row) {
    return new EdgeConnectionSettingsResponse(
        row.getBaseUrl(),
        row.getApiKey() != null && !row.getApiKey().isBlank(),
        row.getIntervalMinutes(),
        row.getLastRunAt(),
        row.getLastStatus(),
        row.getLastMessage(),
        row.getUpdatedAt());
  }

  private static String truncate(String value, int max) {
    if (value.length() <= max) {
      return value;
    }
    return value.substring(0, max);
  }
}
