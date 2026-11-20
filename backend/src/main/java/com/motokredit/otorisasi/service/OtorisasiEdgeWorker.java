package com.motokredit.otorisasi.service;

import com.motokredit.edge.EdgeFeatureGate;
import com.motokredit.edge.domain.EdgeConnectionSettings;
import com.motokredit.edge.repo.EdgeConnectionSettingsRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Queue otor async terpisah dari {@code EdgeSyncWorker} (Jadwal Otomatisasi). Poll ~10 dtk hanya
 * saat ada pending Edge aktif.
 */
@Component
public class OtorisasiEdgeWorker {

  private static final Logger log = LoggerFactory.getLogger(OtorisasiEdgeWorker.class);

  private final EdgeFeatureGate edgeFeatureGate;
  private final EdgeConnectionSettingsRepository connectionSettingsRepository;
  private final OtorisasiEdgeSyncService syncService;

  public OtorisasiEdgeWorker(
      EdgeFeatureGate edgeFeatureGate,
      EdgeConnectionSettingsRepository connectionSettingsRepository,
      OtorisasiEdgeSyncService syncService) {
    this.edgeFeatureGate = edgeFeatureGate;
    this.connectionSettingsRepository = connectionSettingsRepository;
    this.syncService = syncService;
  }

  @Scheduled(fixedDelayString = "${app.otorisasi.edge.poll-ms:10000}")
  public void poll() {
    if (!edgeFeatureGate.isEdgeLicensed()) {
      return;
    }
    EdgeConnectionSettings settings =
        connectionSettingsRepository.findById(EdgeConnectionSettings.SINGLETON_ID).orElse(null);
    if (settings == null
        || settings.getBaseUrl() == null
        || settings.getBaseUrl().isBlank()
        || settings.getApiKey() == null
        || settings.getApiKey().isBlank()) {
      return;
    }
    try {
      syncService.discoverAndEnqueue();
      if (!syncService.hasActiveWork()) {
        return;
      }
      syncService.reconcileCoreFinalized();
      syncService.processNeedPush(settings);
      syncService.processOnEdgeDecisions(settings);
      syncService.processNeedConfirm(settings);
      syncService.processNeedRemove(settings);
    } catch (Exception ex) {
      log.warn("Siklus sync otor Edge gagal: {}", ex.toString());
    }
  }
}
