package com.motokredit.edge.sync;

import com.motokredit.edge.EdgeFeatureGate;
import com.motokredit.edge.domain.EdgeConnectionSettings;
import com.motokredit.edge.repo.EdgeConnectionSettingsRepository;
import com.motokredit.bap.service.FotoModelService;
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
 * Satu worker serial untuk Push User / Push Kehadiran / BAP / Absensi / Denah / Collector. Tanpa
 * lisensi EDGE job tidak dijalankan.
 */
@Service
public class EdgeSyncWorker {

  private static final Logger log = LoggerFactory.getLogger(EdgeSyncWorker.class);
  private static final int QUEUE_CAPACITY = 32;

  private final EdgeFeatureGate edgeFeatureGate;
  private final EdgeConnectionSettingsRepository settingsRepository;
  private final EdgeConnectionService connectionService;
  private final EdgePushUserService pushUserService;
  private final EdgePushKehadiranService pushKehadiranService;
  private final EdgeAbsensiImportService absensiImportService;
  private final EdgeBapImportService bapImportService;
  private final EdgePushDenahService pushDenahService;
  private final EdgePushCollectorPoolService pushCollectorPoolService;
  private final EdgePushCollectorAngsuranService pushCollectorAngsuranService;
  private final EdgePushCollectorPantauService pushCollectorPantauService;
  private final EdgeCollectorFeedbackImportService collectorFeedbackImportService;
  private final FotoModelService fotoModelService;

  private final LinkedBlockingQueue<QueuedJob> queue = new LinkedBlockingQueue<>(QUEUE_CAPACITY);
  private final AtomicBoolean running = new AtomicBoolean(false);
  private final AtomicInteger intervalMinutes = new AtomicInteger(5);
  private Thread worker;
  private volatile Instant nextScheduledAt = Instant.EPOCH;

  public EdgeSyncWorker(
      EdgeFeatureGate edgeFeatureGate,
      EdgeConnectionSettingsRepository settingsRepository,
      @Lazy EdgeConnectionService connectionService,
      @Lazy EdgePushUserService pushUserService,
      @Lazy EdgePushKehadiranService pushKehadiranService,
      @Lazy EdgeAbsensiImportService absensiImportService,
      @Lazy EdgeBapImportService bapImportService,
      @Lazy EdgePushDenahService pushDenahService,
      @Lazy EdgePushCollectorPoolService pushCollectorPoolService,
      @Lazy EdgePushCollectorAngsuranService pushCollectorAngsuranService,
      @Lazy EdgePushCollectorPantauService pushCollectorPantauService,
      @Lazy EdgeCollectorFeedbackImportService collectorFeedbackImportService,
      @Lazy FotoModelService fotoModelService) {
    this.edgeFeatureGate = edgeFeatureGate;
    this.settingsRepository = settingsRepository;
    this.connectionService = connectionService;
    this.pushUserService = pushUserService;
    this.pushKehadiranService = pushKehadiranService;
    this.absensiImportService = absensiImportService;
    this.bapImportService = bapImportService;
    this.pushDenahService = pushDenahService;
    this.pushCollectorPoolService = pushCollectorPoolService;
    this.pushCollectorAngsuranService = pushCollectorAngsuranService;
    this.pushCollectorPantauService = pushCollectorPantauService;
    this.collectorFeedbackImportService = collectorFeedbackImportService;
    this.fotoModelService = fotoModelService;
  }

  private record QueuedJob(EdgeSyncJobType type, boolean manual) {}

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
    return queue.offer(new QueuedJob(EdgeSyncJobType.FULL_CYCLE, true));
  }

  /** Enqueue push user segera (event: password / akses / menu / status). */
  public boolean enqueuePushUser() {
    if (!edgeFeatureGate.isEdgeLicensed()) {
      return false;
    }
    // Hindari duplikat antrian push jika sudah ada FULL_CYCLE atau PUSH_USER menunggu
    if (queued(EdgeSyncJobType.PUSH_USER) || queued(EdgeSyncJobType.FULL_CYCLE)) {
      return true;
    }
    return queue.offer(new QueuedJob(EdgeSyncJobType.PUSH_USER, false));
  }

  /** Enqueue push titik Kehadiran segera (event: simpan Master Kehadiran). */
  public boolean enqueuePushKehadiran() {
    if (!edgeFeatureGate.isEdgeLicensed()) {
      return false;
    }
    if (queued(EdgeSyncJobType.PUSH_KEHADIRAN) || queued(EdgeSyncJobType.FULL_CYCLE)) {
      return true;
    }
    return queue.offer(new QueuedJob(EdgeSyncJobType.PUSH_KEHADIRAN, false));
  }

  /** Enqueue push pool Collector segera (event: simpan filter Pool). */
  public boolean enqueueCollectorPool() {
    return enqueueCollector(EdgeSyncJobType.COLLECTOR_POOL);
  }

  /** Enqueue tarik feedback Collector. */
  public boolean enqueueCollectorFeedback() {
    return enqueueCollector(EdgeSyncJobType.COLLECTOR_FEEDBACK);
  }

  /** Enqueue push snapshot angsuran Collector (ikut ubah filter Pool). */
  public boolean enqueueCollectorAngsuran() {
    return enqueueCollector(EdgeSyncJobType.COLLECTOR_ANGSURAN);
  }

  /** Enqueue push snapshot Pantau segera (event: simpan filter B/C). */
  public boolean enqueueCollectorPantau() {
    return enqueueCollector(EdgeSyncJobType.COLLECTOR_PANTAU);
  }

  private boolean enqueueCollector(EdgeSyncJobType type) {
    if (!edgeFeatureGate.isEdgeLicensed()) {
      return false;
    }
    if (queued(type) || queued(EdgeSyncJobType.FULL_CYCLE)) {
      return true;
    }
    return queue.offer(new QueuedJob(type, false));
  }

  private void loop() {
    while (running.get()) {
      try {
        maybeEnqueueScheduled();
        maybeEnqueueCekUlang();
        QueuedJob job = queue.poll(2, TimeUnit.SECONDS);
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
    if (queue.offer(new QueuedJob(EdgeSyncJobType.FULL_CYCLE, false))) {
      nextScheduledAt = now.plus(Duration.ofMinutes(intervalMinutes.get()));
    }
  }

  public boolean enqueueFoto(EdgeSyncJobType type) {
    if (!edgeFeatureGate.isEdgeLicensed()) {
      return false;
    }
    if (queued(type)) {
      return true;
    }
    return queue.offer(new QueuedJob(type, true));
  }

  private void maybeEnqueueCekUlang() {
    if (!edgeFeatureGate.isEdgeLicensed() || queued(EdgeSyncJobType.FOTO_CEK_ULANG)) {
      return;
    }
    try {
      if (fotoModelService.cekUlangDue() && queue.offer(new QueuedJob(EdgeSyncJobType.FOTO_CEK_ULANG, false))) {
        return;
      }
    } catch (RuntimeException ex) {
      log.debug("Jadwal cek ulang belum siap: {}", ex.getMessage());
    }
  }

  private boolean queued(EdgeSyncJobType type) {
    for (QueuedJob job : queue) {
      if (job.type() == type) {
        return true;
      }
    }
    return false;
  }

  private void runJob(QueuedJob queuedJob) {
    EdgeSyncJobType job = queuedJob.type();
    if (job == EdgeSyncJobType.FOTO_TRAIN
        || job == EdgeSyncJobType.FOTO_BACKLOG
        || job == EdgeSyncJobType.FOTO_CEK_ULANG) {
      if (!edgeFeatureGate.isEdgeLicensed()) {
        return;
      }
      try {
        if (job == EdgeSyncJobType.FOTO_TRAIN) {
          fotoModelService.runTrainJob();
        } else if (job == EdgeSyncJobType.FOTO_BACKLOG) {
          fotoModelService.runBacklogJob();
        } else {
          fotoModelService.runCekUlangJob();
        }
      } catch (Exception ex) {
        log.warn("Job foto {} gagal: {}", job, ex.getMessage());
      }
      return;
    }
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
        summary.append(pushUserService.pushAll(settings));
      } catch (Exception ex) {
        connectionService.recordRunResult("ERROR", "Push user: " + ex.getMessage());
        return;
      }
      try {
        summary.append(' ').append(pushKehadiranService.pushAll(settings));
      } catch (Exception ex) {
        connectionService.recordRunResult("ERROR", "Push kehadiran: " + ex.getMessage());
        return;
      }
      try {
        summary.append(' ').append(absensiImportService.importPending(settings));
      } catch (Exception ex) {
        connectionService.recordRunResult("ERROR", "Import absensi: " + ex.getMessage());
        return;
      }
      try {
        summary.append(' ').append(bapImportService.importPending(settings, queuedJob.manual()));
      } catch (Exception ex) {
        connectionService.recordRunResult("ERROR", "Import BAP: " + ex.getMessage());
        return;
      }
      try {
        summary.append(' ').append(pushDenahService.pushAll(settings));
      } catch (Exception ex) {
        connectionService.recordRunResult("ERROR", "Push denah: " + ex.getMessage());
        return;
      }
      try {
        summary.append(' ').append(runCollectorSlot(EdgeSyncJobType.COLLECTOR_POOL, settings));
      } catch (Exception ex) {
        connectionService.recordRunResult("ERROR", "Push pool Collector: " + ex.getMessage());
        return;
      }
      try {
        summary.append(' ').append(runCollectorSlot(EdgeSyncJobType.COLLECTOR_ANGSURAN, settings));
      } catch (Exception ex) {
        connectionService.recordRunResult("ERROR", "Push angsuran Collector: " + ex.getMessage());
        return;
      }
      try {
        summary.append(' ').append(runCollectorSlot(EdgeSyncJobType.COLLECTOR_PANTAU, settings));
      } catch (Exception ex) {
        connectionService.recordRunResult("ERROR", "Push Pantau Collector: " + ex.getMessage());
        return;
      }
      try {
        summary.append(' ').append(runCollectorSlot(EdgeSyncJobType.COLLECTOR_FEEDBACK, settings));
      } catch (Exception ex) {
        connectionService.recordRunResult("ERROR", "Tarik feedback Collector: " + ex.getMessage());
        return;
      }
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

    if (job == EdgeSyncJobType.PUSH_KEHADIRAN) {
      try {
        String msg = pushKehadiranService.pushAll(settings);
        connectionService.recordRunResult("OK", msg);
      } catch (Exception ex) {
        connectionService.recordRunResult("ERROR", "Push kehadiran: " + ex.getMessage());
      }
      return;
    }

    if (job == EdgeSyncJobType.DENAH) {
      try {
        String msg = pushDenahService.pushAll(settings);
        connectionService.recordRunResult("OK", msg);
      } catch (Exception ex) {
        connectionService.recordRunResult("ERROR", "Push denah: " + ex.getMessage());
      }
      return;
    }

    if (job == EdgeSyncJobType.ABSENSI) {
      try {
        String msg = absensiImportService.importPending(settings);
        connectionService.recordRunResult("OK", msg);
      } catch (Exception ex) {
        connectionService.recordRunResult("ERROR", "Import absensi: " + ex.getMessage());
      }
      return;
    }

    if (job == EdgeSyncJobType.COLLECTOR_POOL
        || job == EdgeSyncJobType.COLLECTOR_ANGSURAN
        || job == EdgeSyncJobType.COLLECTOR_PANTAU
        || job == EdgeSyncJobType.COLLECTOR_FEEDBACK) {
      try {
        String msg = runCollectorSlot(job, settings);
        connectionService.recordRunResult("OK", msg);
      } catch (Exception ex) {
        connectionService.recordRunResult("ERROR", job + ": " + ex.getMessage());
      }
      return;
    }

    log.debug("Edge sync stub: {}", job);
    connectionService.recordRunResult("OK", "Job " + job + " (stub) selesai.");
  }

  private String runCollectorSlot(EdgeSyncJobType job, EdgeConnectionSettings settings)
      throws Exception {
    return switch (job) {
      case COLLECTOR_POOL -> pushCollectorPoolService.pushAll(settings);
      case COLLECTOR_ANGSURAN -> pushCollectorAngsuranService.pushAll(settings);
      case COLLECTOR_PANTAU -> pushCollectorPantauService.pushAll(settings);
      case COLLECTOR_FEEDBACK -> collectorFeedbackImportService.importPending(settings);
      default -> "Job " + job + " (stub) selesai.";
    };
  }
}
