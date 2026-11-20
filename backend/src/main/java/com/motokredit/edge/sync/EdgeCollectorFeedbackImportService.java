package com.motokredit.edge.sync;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.collector.domain.CollectorFeedback;
import com.motokredit.collector.repo.CollectorFeedbackRepository;
import com.motokredit.collector.service.CollectorFeedbackStorage;
import com.motokredit.debitur.domain.Debitur;
import com.motokredit.debitur.repo.DebiturRepository;
import com.motokredit.edge.domain.EdgeConnectionSettings;
import com.motokredit.edge.sync.EdgePushCollectorClient.FeedbackAckRequest;
import com.motokredit.edge.sync.EdgePushCollectorClient.FeedbackExportResponse;
import com.motokredit.edge.sync.EdgePushCollectorClient.FeedbackItem;
import com.motokredit.edge.sync.EdgePushUserClient.EdgeHttpResult;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.PlatformTransactionManager;

@Service
public class EdgeCollectorFeedbackImportService {

  private static final Logger log = LoggerFactory.getLogger(EdgeCollectorFeedbackImportService.class);
  private static final Set<String> JENIS = Set.of("TELEPON", "KUNJUNGAN", "SP");

  private final EdgePushUserClient healthClient;
  private final EdgePushCollectorClient client;
  private final ObjectMapper objectMapper;
  private final CollectorFeedbackRepository feedbackRepository;
  private final DebiturRepository debiturRepository;
  private final CollectorFeedbackStorage storage;
  private final TransactionTemplate transactionTemplate;

  public EdgeCollectorFeedbackImportService(
      EdgePushUserClient healthClient,
      EdgePushCollectorClient client,
      ObjectMapper objectMapper,
      CollectorFeedbackRepository feedbackRepository,
      DebiturRepository debiturRepository,
      CollectorFeedbackStorage storage,
      PlatformTransactionManager transactionManager) {
    this.healthClient = healthClient;
    this.client = client;
    this.objectMapper = objectMapper;
    this.feedbackRepository = feedbackRepository;
    this.debiturRepository = debiturRepository;
    this.storage = storage;
    this.transactionTemplate = new TransactionTemplate(transactionManager);
  }

  public String importPending(EdgeConnectionSettings settings) throws Exception {
    EdgeHttpResult health = healthClient.getCoreHealth(settings.getBaseUrl(), settings.getApiKey());
    if (!health.ok()) {
      throw new IllegalStateException("Health Edge gagal — " + EdgePushUserClient.describeFailure(health));
    }
    EdgeHttpResult export = client.exportFeedback(settings.getBaseUrl(), settings.getApiKey());
    if (!export.ok()) {
      throw new IllegalStateException(
          "Export feedback Collector gagal — " + EdgePushUserClient.describeFailure(export));
    }
    FeedbackExportResponse payload =
        objectMapper.readValue(export.body(), FeedbackExportResponse.class);
    List<FeedbackItem> items =
        payload == null || payload.items() == null ? List.of() : payload.items();

    List<Long> imported = new ArrayList<>();
    for (FeedbackItem item : items) {
      if (item == null || item.cif() == null || item.cif().isBlank()) {
        continue;
      }
      try {
        transactionTemplate.executeWithoutResult(status -> persist(item));
        imported.add(item.id());
      } catch (RuntimeException ex) {
        log.warn("Import feedback Edge id={} gagal: {}", item.id(), ex.getMessage());
      }
    }

    String ackJson = objectMapper.writeValueAsString(new FeedbackAckRequest(imported));
    EdgeHttpResult ack = client.ackFeedback(settings.getBaseUrl(), settings.getApiKey(), ackJson);
    if (!ack.ok()) {
      throw new IllegalStateException(
          "Ack feedback Collector gagal — " + EdgePushUserClient.describeFailure(ack));
    }
    log.info("Import feedback Collector: {}", imported.size());
    return "Tarik feedback Collector OK (masuk " + imported.size() + ").";
  }

  void persist(FeedbackItem item) {
    if (feedbackRepository.existsByEdgeFeedbackId(item.id())) {
      return;
    }
    String jenis = item.jenis() == null ? "" : item.jenis().trim().toUpperCase(Locale.ROOT);
    if (!JENIS.contains(jenis)) {
      throw new IllegalArgumentException("Jenis feedback tidak valid.");
    }
    String keterangan = item.keterangan() == null ? "" : item.keterangan().trim();
    if (keterangan.isEmpty()) {
      throw new IllegalArgumentException("Keterangan wajib.");
    }
    if (keterangan.length() > 500) {
      keterangan = keterangan.substring(0, 500);
    }
    Debitur debitur = debiturRepository.findByCif(item.cif().trim()).orElse(null);
    String nama =
        debitur != null && debitur.getNamaLengkap() != null
            ? debitur.getNamaLengkap()
            : item.cif().trim();
    String fotoPath = null;
    try {
      fotoPath = storage.store(item.id(), item.fotoBase64());
    } catch (Exception ex) {
      throw new IllegalStateException("Gagal menyimpan foto feedback.", ex);
    }

    CollectorFeedback row = new CollectorFeedback();
    row.setEdgeFeedbackId(item.id());
    row.setCif(item.cif().trim());
    row.setDebiturId(debitur == null ? null : debitur.getId());
    row.setDebtorNama(nama);
    row.setJenis(jenis);
    row.setKeterangan(keterangan);
    row.setFotoPath(fotoPath);
    row.setSubmittedAt(item.submittedAt() == null ? Instant.now() : item.submittedAt());
    row.setSubmitterUserId(item.submitterUserId());
    row.setSubmitterName(
        item.submitterName() == null || item.submitterName().isBlank()
            ? "Petugas"
            : item.submitterName().trim());
    row.setPulledAt(Instant.now());
    feedbackRepository.save(row);
  }
}
