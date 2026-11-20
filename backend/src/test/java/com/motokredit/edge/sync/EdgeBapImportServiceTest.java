package com.motokredit.edge.sync;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.motokredit.bap.domain.BapRecord;
import com.motokredit.bap.repo.BapFotoAgunanRepository;
import com.motokredit.bap.repo.BapFotoFileRepository;
import com.motokredit.bap.repo.BapRecordFileRepository;
import com.motokredit.bap.repo.BapRecordRepository;
import com.motokredit.debitur.config.FileStorageProperties;
import com.motokredit.edge.sync.EdgeBapImportClient.Batch;
import com.motokredit.edge.sync.EdgeBapImportClient.FileItem;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.transaction.PlatformTransactionManager;

class EdgeBapImportServiceTest {

  private BapRecordRepository bapRepository;
  private BapRecordFileRepository fileRepository;
  private EdgeBapImportService service;
  private Path storage;

  @BeforeEach
  void setUp(@TempDir Path tempDir) {
    storage = tempDir;
    bapRepository = mock(BapRecordRepository.class);
    fileRepository = mock(BapRecordFileRepository.class);
    FileStorageProperties properties = new FileStorageProperties();
    properties.setFileStoragePathBap(tempDir.toString());
    service =
        new EdgeBapImportService(
            mock(EdgePushUserClient.class),
            mock(EdgeBapImportClient.class),
            bapRepository,
            fileRepository,
            mock(BapFotoAgunanRepository.class),
            mock(BapFotoFileRepository.class),
            new com.fasterxml.jackson.databind.ObjectMapper(),
            mock(PlatformTransactionManager.class),
            properties,
            mock(FotoBatchClassifier.class));
  }

  @Test
  void satuFileRusakMenggagalkanSeluruhBatch() {
    byte[] good = new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 1};
    String sha = EdgeBapChecksum.sha256(good);
    FileItem ok = new FileItem(1L, "a.jpg", sha, good.length);
    FileItem rusak = new FileItem(2L, "b.jpg", sha, 4);
    Batch batch = batch(9L, List.of(ok, rusak));

    assertThrows(
        IllegalStateException.class,
        () ->
            service.persistBatch(
                batch, Map.of(1L, good, 2L, new byte[] {1, 2, 3, 4})));
    verify(bapRepository, never()).save(any());
    verify(fileRepository, never()).saveAll(any());
  }

  @Test
  void checksumCocokMenyimpanSekaliDanFile() throws Exception {
    byte[] good = new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 9};
    String sha = EdgeBapChecksum.sha256(good);
    FileItem file = new FileItem(1L, "a.jpg", sha, good.length);
    when(bapRepository.findByBapEdgeId(9L)).thenReturn(Optional.empty());
    when(bapRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    when(fileRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));

    service.persistBatch(batch(9L, List.of(file)), Map.of(1L, good));

    verify(bapRepository).save(any());
    verify(fileRepository).saveAll(any());
    assertTrue(Files.exists(storage.resolve("9/1.jpg")));
  }

  @Test
  void tarikUlangTidakMenduplikasi() {
    byte[] good = new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 2};
    String sha = EdgeBapChecksum.sha256(good);
    FileItem file = new FileItem(1L, "a.jpg", sha, good.length);
    when(bapRepository.findByBapEdgeId(9L))
        .thenReturn(Optional.of(new BapRecord(9L, 7L, "Budi", Instant.parse("2026-11-20T01:00:00Z"))));

    service.persistBatch(batch(9L, List.of(file)), Map.of(1L, good));

    verify(bapRepository, never()).save(any());
  }

  @Test
  void gagalSimpanMenghapusFileYangSudahDitulis() {
    byte[] good = new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 3};
    String sha = EdgeBapChecksum.sha256(good);
    FileItem file = new FileItem(1L, "a.jpg", sha, good.length);
    when(bapRepository.findByBapEdgeId(9L)).thenReturn(Optional.empty());
    when(bapRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    when(fileRepository.saveAll(any())).thenThrow(new IllegalStateException("db"));

    assertThrows(
        IllegalStateException.class,
        () -> service.persistBatch(batch(9L, List.of(file)), Map.of(1L, good)));
    assertTrue(Files.notExists(storage.resolve("9/1.jpg")));
  }

  private static Batch batch(long id, List<FileItem> files) {
    return new Batch(
        id,
        7L,
        "Budi",
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        Instant.parse("2026-11-20T01:00:00Z"),
        "SUBMITTED",
        0,
        files);
  }
}
