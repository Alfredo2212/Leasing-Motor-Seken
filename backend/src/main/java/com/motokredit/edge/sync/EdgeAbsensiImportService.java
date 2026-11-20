package com.motokredit.edge.sync;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.edge.domain.EdgeConnectionSettings;
import com.motokredit.edge.sync.EdgeAbsensiImportClient.EdgeAbsensiAckRequest;
import com.motokredit.edge.sync.EdgeAbsensiImportClient.EdgeAbsensiExportItem;
import com.motokredit.edge.sync.EdgeAbsensiImportClient.EdgeAbsensiExportResponse;
import com.motokredit.edge.sync.EdgePushUserClient.EdgeHttpResult;
import com.motokredit.kehadiran.domain.AbsensiRecord;
import com.motokredit.kehadiran.repo.AbsensiRecordRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EdgeAbsensiImportService {

  private static final Logger log = LoggerFactory.getLogger(EdgeAbsensiImportService.class);

  private final EdgePushUserClient healthClient;
  private final EdgeAbsensiImportClient client;
  private final AbsensiRecordRepository absensiRecordRepository;
  private final ObjectMapper objectMapper;

  public EdgeAbsensiImportService(
      EdgePushUserClient healthClient,
      EdgeAbsensiImportClient client,
      AbsensiRecordRepository absensiRecordRepository,
      ObjectMapper objectMapper) {
    this.healthClient = healthClient;
    this.client = client;
    this.absensiRecordRepository = absensiRecordRepository;
    this.objectMapper = objectMapper;
  }

  @Transactional
  public String importPending(EdgeConnectionSettings settings) throws Exception {
    EdgeHttpResult health =
        healthClient.getCoreHealth(settings.getBaseUrl(), settings.getApiKey());
    if (!health.ok()) {
      throw new IllegalStateException(
          "Health Edge gagal — " + EdgePushUserClient.describeFailure(health));
    }

    EdgeHttpResult exportResult =
        client.exportPending(settings.getBaseUrl(), settings.getApiKey());
    if (!exportResult.ok()) {
      throw new IllegalStateException(
          "Export absensi gagal — " + EdgePushUserClient.describeFailure(exportResult));
    }

    EdgeAbsensiExportResponse payload =
        objectMapper.readValue(exportResult.body(), EdgeAbsensiExportResponse.class);
    List<EdgeAbsensiExportItem> records =
        payload == null || payload.records() == null ? List.of() : payload.records();

    List<Long> imported = new ArrayList<>();
    List<Long> failed = new ArrayList<>();
    Instant now = Instant.now();

    for (EdgeAbsensiExportItem item : records) {
      if (item == null || item.tanggal() == null) {
        if (item != null) failed.add(item.id());
        continue;
      }
      try {
        AbsensiRecord row =
            absensiRecordRepository
                .findByCoreUserIdAndTanggal(item.coreUserId(), item.tanggal())
                .orElseGet(() -> new AbsensiRecord(item.coreUserId(), item.tanggal()));
        // Jangan timpa appeal saat re-import
        row.setMasukAt(item.masukAt());
        row.setPulangAt(item.pulangAt());
        row.setKodeCabangMasuk(item.kodeCabangMasuk());
        row.setKodeCabangPulang(item.kodeCabangPulang());
        row.setEdgeUpdatedAt(item.updatedAt());
        row.setImportedAt(now);
        absensiRecordRepository.save(row);
        imported.add(item.id());
      } catch (Exception ex) {
        log.warn("Import absensi id={} gagal: {}", item.id(), ex.getMessage());
        failed.add(item.id());
      }
    }

    String ackJson =
        objectMapper.writeValueAsString(new EdgeAbsensiAckRequest(imported, failed));
    EdgeHttpResult ack = client.acknowledge(settings.getBaseUrl(), settings.getApiKey(), ackJson);
    if (!ack.ok()) {
      throw new IllegalStateException(
          "Ack absensi gagal — " + EdgePushUserClient.describeFailure(ack));
    }

    log.info("Import absensi Edge: imported={}, failed={}", imported.size(), failed.size());
    return "Import absensi OK (masuk "
        + imported.size()
        + ", gagal "
        + failed.size()
        + ").";
  }
}
