package com.motokredit.edge.sync;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.bap.domain.BapFotoAgunan;
import com.motokredit.bap.domain.BapFotoFile;
import com.motokredit.bap.domain.BapRecord;
import com.motokredit.bap.domain.BapRecordFile;
import com.motokredit.bap.repo.BapFotoAgunanRepository;
import com.motokredit.bap.repo.BapFotoFileRepository;
import com.motokredit.bap.repo.BapRecordFileRepository;
import com.motokredit.bap.repo.BapRecordRepository;
import com.motokredit.debitur.config.FileStorageProperties;
import com.motokredit.edge.domain.EdgeConnectionSettings;
import com.motokredit.edge.sync.EdgeBapImportClient.AckFailure;
import com.motokredit.edge.sync.EdgeBapImportClient.AckRequest;
import com.motokredit.edge.sync.EdgeBapImportClient.Batch;
import com.motokredit.edge.sync.EdgeBapImportClient.BytesResult;
import com.motokredit.edge.sync.EdgeBapImportClient.ExportResponse;
import com.motokredit.edge.sync.EdgeBapImportClient.FileItem;
import com.motokredit.edge.sync.EdgePushUserClient.EdgeHttpResult;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class EdgeBapImportService {

  static final int MAX_AUTO_RETRIES = 2;

  private static final Logger log = LoggerFactory.getLogger(EdgeBapImportService.class);

  private final EdgePushUserClient healthClient;
  private final EdgeBapImportClient client;
  private final BapRecordRepository bapRepository;
  private final BapRecordFileRepository fileRepository;
  private final BapFotoAgunanRepository fotoRepository;
  private final BapFotoFileRepository fotoFileRepository;
  private final ObjectMapper objectMapper;
  private final TransactionTemplate transactionTemplate;
  private final FotoBatchClassifier fotoClassifier;
  private final Path storageRoot;

  public EdgeBapImportService(
      EdgePushUserClient healthClient,
      EdgeBapImportClient client,
      BapRecordRepository bapRepository,
      BapRecordFileRepository fileRepository,
      BapFotoAgunanRepository fotoRepository,
      BapFotoFileRepository fotoFileRepository,
      ObjectMapper objectMapper,
      PlatformTransactionManager transactionManager,
      FileStorageProperties storageProperties,
      @Lazy FotoBatchClassifier fotoClassifier) {
    this.healthClient = healthClient;
    this.client = client;
    this.bapRepository = bapRepository;
    this.fileRepository = fileRepository;
    this.fotoRepository = fotoRepository;
    this.fotoFileRepository = fotoFileRepository;
    this.objectMapper = objectMapper;
    this.transactionTemplate = new TransactionTemplate(transactionManager);
    this.fotoClassifier = fotoClassifier;
    this.storageRoot = Path.of(storageProperties.getFileStoragePathBap()).toAbsolutePath().normalize();
  }

  public String importPending(EdgeConnectionSettings settings, boolean manual) throws Exception {
    EdgeHttpResult health =
        healthClient.getCoreHealth(settings.getBaseUrl(), settings.getApiKey());
    if (!health.ok()) {
      throw new IllegalStateException(
          "Health Edge gagal — " + EdgePushUserClient.describeFailure(health));
    }

    EdgeHttpResult exportResult =
        client.export(settings.getBaseUrl(), settings.getApiKey(), manual);
    if (!exportResult.ok()) {
      throw new IllegalStateException(
          "Export BAP gagal — " + EdgePushUserClient.describeFailure(exportResult));
    }
    ExportResponse payload = objectMapper.readValue(exportResult.body(), ExportResponse.class);
    List<Batch> batches =
        payload == null || payload.batches() == null ? List.of() : payload.batches();

    List<Long> imported = new ArrayList<>();
    List<AckFailure> failed = new ArrayList<>();
    for (Batch batch : batches) {
      if (batch == null) {
        continue;
      }
      try {
        Map<Long, byte[]> files = downloadAll(settings, batch);
        Long bapId = transactionTemplate.execute(status -> persistBatch(batch, files));
        if (bapId != null) {
          try {
            fotoClassifier.onBatchArrived(bapId);
          } catch (RuntimeException ex) {
            log.warn("Klasifikasi BAP {} ditunda: {}", bapId, ex.getMessage());
          }
        }
        imported.add(batch.id());
      } catch (Exception ex) {
        log.warn("Import BAP edge id={} gagal: {}", batch.id(), ex.getMessage());
        failed.add(new AckFailure(batch.id(), batch.autoRetryCount() >= MAX_AUTO_RETRIES));
      }
    }

    String ackJson = objectMapper.writeValueAsString(new AckRequest(imported, failed));
    EdgeHttpResult ack = client.acknowledge(settings.getBaseUrl(), settings.getApiKey(), ackJson);
    if (!ack.ok()) {
      throw new IllegalStateException("Ack BAP gagal — " + EdgePushUserClient.describeFailure(ack));
    }
    log.info("Import BAP Edge: imported={}, failed={}", imported.size(), failed.size());
    return "Import BAP OK (masuk " + imported.size() + ", gagal " + failed.size() + ").";
  }

  /**
   * Simpan satu batch utuh. Checksum salah atau satu file gagal melempar sebelum commit — tidak ada
   * salinan sebagian. Batch yang sama (bap_edge_id) tidak diduplikasi.
   */
  public Long persistBatch(Batch batch, Map<Long, byte[]> payloads) {
    List<FileItem> files = batch.files() == null ? List.of() : batch.files();
    Map<Long, byte[]> verified = new LinkedHashMap<>();
    for (FileItem file : files) {
      byte[] data = payloads == null ? null : payloads.get(file.id());
      EdgeBapChecksum.assertMatch(file.sha256(), file.sizeBytes(), data);
      verified.put(file.id(), data);
    }

    BapRecord existing = bapRepository.findByBapEdgeId(batch.id()).orElse(null);
    if (existing != null) {
      return null;
    }

    List<Path> written = new ArrayList<>();
    try {
      BapRecord row =
          new BapRecord(batch.id(), batch.coreUserId(), batch.namaDebitur(), batch.submittedAt());
      row.setJenisKendaraan(batch.jenisKendaraan());
      row.setMerk(batch.merk());
      row.setType(batch.type());
      row.setTahunPembuatan(batch.tahunPembuatan());
      row.setNomorPolisi(batch.nomorPolisi());
      row.setNomorMesin(batch.nomorMesin());
      row.setNomorRangka(batch.nomorRangka());
      row.setWarna(batch.warna());
      row.setNomorStnk(batch.nomorStnk());
      row.setTanggalBerlakuStnkMulai(batch.tanggalBerlakuStnkMulai());
      row.setTanggalBerlakuStnkAkhir(batch.tanggalBerlakuStnkAkhir());
      row.setBpkbAtasNama(batch.bpkbAtasNama());
      row.setBpkbNomor(batch.bpkbNomor());
      row.setBpkbTanggalDikeluarkan(batch.bpkbTanggalDikeluarkan());
      row.setPemilik(batch.pemilik());
      row.setNilaiTaksasiHargaPasar(batch.nilaiTaksasiHargaPasar());
      row.setNilaiTaksasiInternet(batch.nilaiTaksasiInternet());
      row.setNilaiTaksasiShowroom(batch.nilaiTaksasiShowroom());
      row.setNamaShowroom(batch.namaShowroom());
      row.setNilaiTaksasiPenjual(batch.nilaiTaksasiPenjual());
      row.setKeteranganLainnya(batch.keteranganLainnya());
      BapRecord saved = bapRepository.save(row);
      List<BapRecordFile> rows = new ArrayList<>();
      for (FileItem file : files) {
        String relative = batch.id() + "/" + file.id() + ".jpg";
        Path target = storageRoot.resolve(relative).normalize();
        if (!target.startsWith(storageRoot)) {
          throw new IllegalStateException("Path foto BAP tidak valid.");
        }
        Files.createDirectories(target.getParent());
        Files.write(target, verified.get(file.id()));
        written.add(target);
        byte[] stored = Files.readAllBytes(target);
        EdgeBapChecksum.assertMatch(file.sha256(), file.sizeBytes(), stored);
        rows.add(
            new BapRecordFile(
                saved,
                file.id(),
                file.originalName() == null ? "foto.jpg" : file.originalName(),
                file.sha256(),
                file.sizeBytes(),
                relative));
      }
      if (!rows.isEmpty()) {
        fileRepository.saveAll(rows);
      }
      if (saved.getId() != null) {
        fotoRepository.save(new BapFotoAgunan(saved.getId(), true));
        List<BapFotoFile> fotoFiles = new ArrayList<>();
        for (BapRecordFile stored : rows) {
          BapFotoFile foto =
              new BapFotoFile(
                  saved.getId(),
                  stored.getOriginalName(),
                  stored.getSha256(),
                  stored.getSizeBytes(),
                  stored.getRelativePath());
          fotoFiles.add(foto);
        }
        if (!fotoFiles.isEmpty()) {
          fotoFileRepository.saveAll(fotoFiles);
        }
      }
      return saved.getId();
    } catch (RuntimeException ex) {
      deleteQuietly(written);
      throw ex;
    } catch (IOException ex) {
      deleteQuietly(written);
      throw new IllegalStateException("Gagal menyimpan foto BAP di Core.", ex);
    }
  }

  private Map<Long, byte[]> downloadAll(EdgeConnectionSettings settings, Batch batch)
      throws Exception {
    Map<Long, byte[]> payloads = new LinkedHashMap<>();
    List<FileItem> files = batch.files() == null ? List.of() : batch.files();
    for (FileItem file : files) {
      BytesResult downloaded =
          client.downloadFile(settings.getBaseUrl(), settings.getApiKey(), batch.id(), file.id());
      if (!downloaded.ok() || downloaded.body() == null) {
        throw new IllegalStateException("Unduh foto BAP gagal (HTTP " + downloaded.statusCode() + ").");
      }
      payloads.put(file.id(), downloaded.body());
    }
    return payloads;
  }

  private static void deleteQuietly(List<Path> paths) {
    for (Path path : paths) {
      try {
        Files.deleteIfExists(path);
      } catch (IOException ignore) {
        // batch dibatalkan
      }
    }
  }
}
