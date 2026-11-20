package com.xentrix.edge.service;

import com.xentrix.edge.config.EdgeBapProperties;
import com.xentrix.edge.domain.EdgeBap;
import com.xentrix.edge.domain.EdgeBapFile;
import com.xentrix.edge.repo.EdgeBapFileRepository;
import com.xentrix.edge.repo.EdgeBapRepository;
import com.xentrix.edge.web.dto.EdgeBapAckRequest;
import com.xentrix.edge.web.dto.EdgeBapExportResponse;
import com.xentrix.edge.web.dto.EdgeBapExportResponse.Batch;
import com.xentrix.edge.web.dto.EdgeBapExportResponse.FileItem;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Paket pull Core←Edge. Hanya batch complete. */
@Service
public class EdgeBapExportService {

  static final int MAX_AUTO_RETRIES = 2;

  private final EdgeBapRepository bapRepository;
  private final EdgeBapFileRepository fileRepository;
  private final EdgeBapProperties properties;

  public EdgeBapExportService(
      EdgeBapRepository bapRepository,
      EdgeBapFileRepository fileRepository,
      EdgeBapProperties properties) {
    this.bapRepository = bapRepository;
    this.fileRepository = fileRepository;
    this.properties = properties;
  }

  @Transactional(readOnly = true)
  public EdgeBapExportResponse export(boolean manual) {
    List<String> statuses =
        manual
            ? List.of(EdgeBap.SYNC_SUBMITTED, EdgeBap.SYNC_IMPORT_FAILED)
            : List.of(EdgeBap.SYNC_SUBMITTED);
    List<Batch> batches =
        bapRepository.findBySyncStatusInOrderBySubmittedAtAsc(statuses).stream()
            .map(this::toBatch)
            .toList();
    return new EdgeBapExportResponse(batches);
  }

  @Transactional(readOnly = true)
  public byte[] readFile(long bapId, long fileId) {
    EdgeBapFile file =
        fileRepository
            .findById(fileId)
            .filter(row -> row.getBap().getId().equals(bapId))
            .orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Foto BAP tidak ditemukan."));
    String status = file.getBap().getSyncStatus();
    if (!EdgeBap.SYNC_SUBMITTED.equals(status) && !EdgeBap.SYNC_IMPORT_FAILED.equals(status)) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Foto BAP tidak ditemukan.");
    }
    Path path = resolve(file.getRelativePath());
    if (!Files.isRegularFile(path)) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Foto BAP tidak ditemukan.");
    }
    try {
      return Files.readAllBytes(path);
    } catch (IOException ex) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Foto BAP tidak bisa dibaca.");
    }
  }

  /**
   * Checksum sudah cocok di Core: hapus file fisik, status IMPORTED, baris daftar tetap. Gagal
   * batch menaikkan retry; setelah 2 retry status IMPORT_FAILED sampai Tarik sekarang.
   */
  @Transactional
  public int acknowledge(EdgeBapAckRequest request) {
    int updated = 0;
    if (request != null && request.importedIds() != null) {
      for (Long id : request.importedIds()) {
        if (id == null) {
          continue;
        }
        EdgeBap row = bapRepository.findById(id).orElse(null);
        if (row == null) {
          continue;
        }
        deleteFiles(row.getId());
        row.setSyncStatus(EdgeBap.SYNC_IMPORTED);
        bapRepository.save(row);
        updated++;
      }
    }
    if (request != null && request.failed() != null) {
      for (EdgeBapAckRequest.Failure failure : request.failed()) {
        if (failure == null) {
          continue;
        }
        EdgeBap row = bapRepository.findById(failure.id()).orElse(null);
        if (row == null || EdgeBap.SYNC_IMPORTED.equals(row.getSyncStatus())) {
          continue;
        }
        boolean stop = failure.stopAuto() || row.getAutoRetryCount() >= MAX_AUTO_RETRIES;
        if (stop) {
          row.setAutoRetryCount(Math.max(row.getAutoRetryCount(), MAX_AUTO_RETRIES));
          row.setSyncStatus(EdgeBap.SYNC_IMPORT_FAILED);
        } else {
          row.setAutoRetryCount(row.getAutoRetryCount() + 1);
          row.setSyncStatus(EdgeBap.SYNC_SUBMITTED);
        }
        bapRepository.save(row);
        updated++;
      }
    }
    return updated;
  }

  private Batch toBatch(EdgeBap row) {
    List<FileItem> files =
        fileRepository.findByBap_IdOrderByIdAsc(row.getId()).stream()
            .map(file -> new FileItem(file.getId(), file.getOriginalName(), file.getSha256(), file.getSizeBytes()))
            .toList();
    return new Batch(
        row.getId(),
        row.getCoreUserId(),
        row.getNamaDebitur(),
        row.getJenisKendaraan(),
        row.getMerk(),
        row.getType(),
        row.getTahunPembuatan(),
        row.getNomorPolisi(),
        row.getNomorMesin(),
        row.getNomorRangka(),
        row.getWarna(),
        row.getNomorStnk(),
        row.getTanggalBerlakuStnkMulai(),
        row.getTanggalBerlakuStnkAkhir(),
        row.getBpkbAtasNama(),
        row.getBpkbNomor(),
        row.getBpkbTanggalDikeluarkan(),
        row.getPemilik(),
        row.getNilaiTaksasiHargaPasar(),
        row.getNilaiTaksasiInternet(),
        row.getNilaiTaksasiShowroom(),
        row.getNamaShowroom(),
        row.getNilaiTaksasiPenjual(),
        row.getKeteranganLainnya(),
        row.getSubmittedAt(),
        row.getSyncStatus(),
        row.getAutoRetryCount(),
        files);
  }

  private void deleteFiles(Long bapId) {
    for (EdgeBapFile file : fileRepository.findByBap_IdOrderByIdAsc(bapId)) {
      try {
        Files.deleteIfExists(resolve(file.getRelativePath()));
      } catch (IOException ignore) {
        // ack tetap menandai IMPORTED; sisa file bisa dibersihkan saat tarik berikutnya
      }
    }
  }

  private Path resolve(String relativePath) {
    Path root = Path.of(properties.getStorageDir()).toAbsolutePath().normalize();
    Path target = root.resolve(relativePath == null ? "" : relativePath).normalize();
    if (!target.startsWith(root)) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Path foto BAP tidak valid.");
    }
    return target;
  }
}
