package com.motokredit.edge.sync;

import com.motokredit.edge.EdgeFeatureGate;
import com.motokredit.edge.domain.EdgeConnectionSettings;
import com.motokredit.edge.repo.EdgeConnectionSettingsRepository;
import com.motokredit.edge.service.EdgeConnectionService;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

/**
 * Satu worker serial untuk Push User / BAP / Absensi / Denah / Collector. PHASE 2.4: PUSH_USER
 * HTTP nyata; slot lain masih stub. Tanpa lisensi EDGE job tidak dijalankan.
 */
@Service
public class EdgeSyncWorker {

  private static final Logger log = LoggerFactory.getLogger(EdgeSyncWorker.class);
  private static final int QUEUE_CAPACITY = 32;

  private final EdgeFeatureGate edgeFeatureGate;
  private final EdgeConnectionSettingsRepository settingsRepository;
  private final EdgeConnectionService connectionService;
  private final EdgePushUserService pushUserService;

  private final LinkedBlockingQueue<EdgeSyncJobType> queue =
      new LinkedBlockingQueue<>(QUEUE_CAPACITY);
  private final AtomicBoolean running = new AtomicBoolean(false);
  private final AtomicInteger intervalMinutes = new AtomicInteger(5);
  private Thread worker;
  private volatile Instant nextScheduledAt = Instant.EPOCH;

  public EdgeSyncWorker(
      EdgeFeatureGate edgeFeatureGate,
      EdgeConnectionSettingsRepository settingsRepository,
      @Lazy EdgeConnectionService connectionService,
      @Lazy EdgePushUserService pushUserService) {
    this.edgeFeatureGate = edgeFeatureGate;
    this.settingsRepository = settingsRepository;
    this.connectionService = connectionService;
    this.pushUserService = pushUserService;
  }

  @PostConstruct
  void start() {
    refreshSchedule();
    running.set(true);
    worker = new Thread(this::loop, "edge-sync-worker");
    worker.setDaemon(true);
    worker.start();
  }

  @PreDestroy
  void stop() {
    running.set(false);
    if (worker != null) {
      worker.interrupt();
    }
  }

  public void refreshSchedule() {
    settingsRepository
        .findById(EdgeConnectionSettings.SINGLETON_ID)
        .ifPresent(
            row -> {
              int minutes = Math.max(1, row.getIntervalMinutes());
              intervalMinutes.set(minutes);
              nextScheduledAt = Instant.now().plus(Duration.ofMinutes(minutes));
            });
  }

  /** Enqueue full cycle dari tombol manual. */
  public boolean enqueueFullCycleManual() {
    if (!edgeFeatureGate.isEdgeLicensed()) {
      return false;
    }
    return queue.offer(EdgeSyncJobType.FULL_CYCLE);
  }

  /** Enqueue push user segera (event: password / akses / menu / status). */
  public boolean enqueuePushUser() {
    if (!edgeFeatureGate.isEdgeLicensed()) {
      return false;
    }
    // Hindari duplikat antrian push jika sudah ada FULL_CYCLE atau PUSH_USER menunggu
    if (queue.contains(EdgeSyncJobType.PUSH_USER) || queue.contains(EdgeSyncJobType.FULL_CYCLE)) {
      return true;
    }
    return queue.offer(EdgeSyncJobType.PUSH_USER);
  }

  private void loop() {
    while (running.get()) {
      try {
        maybeEnqueueScheduled();
        EdgeSyncJobType job = queue.poll(2, TimeUnit.SECONDS);
        if (job == null) {
          continue;
        }
        runJob(job);
      } catch (InterruptedException ex) {
        Thread.currentThread().interrupt();
        break;
      } catch (Exception ex) {
        log.warn("Worker sync Edge gagal: {}", ex.getMessage());
        try {
          connectionService.recordRunResult("ERROR", ex.getMessage());
        } catch (Exception ignore) {
          // jangan jatuhkan worker
        }
      }
    }
  }

  private void maybeEnqueueScheduled() {
    if (!edgeFeatureGate.isEdgeLicensed()) {
      return;
    }
    Instant now = Instant.now();
    if (now.isBefore(nextScheduledAt)) {
      return;
    }
    if (queue.offer(EdgeSyncJobType.FULL_CYCLE)) {
      nextScheduledAt = now.plus(Duration.ofMinutes(intervalMinutes.get()));
    }
  }

  private void runJob(EdgeSyncJobType job) {
    if (!edgeFeatureGate.isEdgeLicensed()) {
      connectionService.recordRunResult("SKIPPED", "Lisensi EDGE belum aktif.");
      return;
    }
    EdgeConnectionSettings settings =
        settingsRepository.findById(EdgeConnectionSettings.SINGLETON_ID).orElse(null);
    if (settings == null
        || settings.getBaseUrl() == null
        || settings.getBaseUrl().isBlank()
        || settings.getApiKey() == null
        || settings.getApiKey().isBlank()) {
      connectionService.recordRunResult("SKIPPED", "URL atau API key Edge belum diisi.");
      return;
    }

    if (job == EdgeSyncJobType.FULL_CYCLE) {
      StringBuilder summary = new StringBuilder();
      try {
        String pushMsg = pushUserService.pushAll(settings);
        summary.append(pushMsg);
      } catch (Exception ex) {
        connectionService.recordRunResult("ERROR", "Push user: " + ex.getMessage());
        return;
      }
      for (EdgeSyncJobType step :
          new EdgeSyncJobType[] {
            EdgeSyncJobType.BAP,
            EdgeSyncJobType.ABSENSI,
            EdgeSyncJobType.DENAH,
            EdgeSyncJobType.COLLECTOR
          }) {
        log.debug("Edge sync stub: {}", step);
      }
      summary.append(" Slot BAP/Absensi/Denah/Collector masih stub.");
      connectionService.recordRunResult("OK", summary.toString());
      return;
    }

    if (job == EdgeSyncJobType.PUSH_USER) {
      try {
        String msg = pushUserService.pushAll(settings);
        connectionService.recordRunResult("OK", msg);
      } catch (Exception ex) {
        connectionService.recordRunResult("ERROR", "Push user: " + ex.getMessage());
      }
      return;
    }

    log.debug("Edge sync stub: {}", job);
    connectionService.recordRunResult("OK", "Job " + job + " (stub) selesai.");
  }
}
