package com.xentrix.edge.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.xentrix.edge.config.EdgeBapProperties;
import com.xentrix.edge.domain.EdgeBap;
import com.xentrix.edge.domain.EdgeBapFile;
import com.xentrix.edge.repo.EdgeBapFileRepository;
import com.xentrix.edge.repo.EdgeBapRepository;
import com.xentrix.edge.web.dto.EdgeBapAckRequest;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class EdgeBapExportServiceTest {

  private EdgeBapRepository bapRepository;
  private EdgeBapFileRepository fileRepository;
  private EdgeBapExportService service;
  private Path storage;

  @BeforeEach
  void setUp(@TempDir Path tempDir) {
    storage = tempDir;
    bapRepository = mock(EdgeBapRepository.class);
    fileRepository = mock(EdgeBapFileRepository.class);
    EdgeBapProperties properties = new EdgeBapProperties();
    properties.setStorageDir(tempDir.toString());
    service = new EdgeBapExportService(bapRepository, fileRepository, properties);
  }

  @Test
  void tarikTerjadwalHanyaSubmitted() {
    when(bapRepository.findBySyncStatusInOrderBySubmittedAtAsc(List.of(EdgeBap.SYNC_SUBMITTED)))
        .thenReturn(List.of());
    service.export(false);
    verify(bapRepository)
        .findBySyncStatusInOrderBySubmittedAtAsc(eq(List.of(EdgeBap.SYNC_SUBMITTED)));
  }

  @Test
  void tarikManualIkutSertakanGagal() {
    service.export(true);
    verify(bapRepository)
        .findBySyncStatusInOrderBySubmittedAtAsc(
            eq(List.of(EdgeBap.SYNC_SUBMITTED, EdgeBap.SYNC_IMPORT_FAILED)));
  }

  @Test
  void checksumCocokMenghapusFileDanMenandaiImported() throws Exception {
    EdgeBap bap = withId(new EdgeBap(7L, "Budi", Instant.parse("2026-11-20T01:00:00Z")), 5L);
    Path foto = storage.resolve("7/a.jpg");
    Files.createDirectories(foto.getParent());
    Files.write(foto, new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF});
    EdgeBapFile file = new EdgeBapFile(bap, "a.jpg", "ab", 3, "7/a.jpg");
    when(bapRepository.findById(5L)).thenReturn(Optional.of(bap));
    when(fileRepository.findByBap_IdOrderByIdAsc(5L)).thenReturn(List.of(file));

    service.acknowledge(new EdgeBapAckRequest(List.of(5L), List.of()));

    assertFalse(Files.exists(foto));
    assertEquals(EdgeBap.SYNC_IMPORTED, bap.getSyncStatus());
  }

  @Test
  void gagalPertamaTetapSubmittedDanFileUtuh() throws Exception {
    EdgeBap bap = withId(new EdgeBap(7L, "Budi", Instant.parse("2026-11-20T01:00:00Z")), 5L);
    bap.setAutoRetryCount(0);
    Path foto = storage.resolve("7/a.jpg");
    Files.createDirectories(foto.getParent());
    Files.write(foto, new byte[] {1, 2, 3});
    when(bapRepository.findById(5L)).thenReturn(Optional.of(bap));

    service.acknowledge(
        new EdgeBapAckRequest(List.of(), List.of(new EdgeBapAckRequest.Failure(5L, false))));

    assertEquals(1, bap.getAutoRetryCount());
    assertEquals(EdgeBap.SYNC_SUBMITTED, bap.getSyncStatus());
    assertTrue(Files.exists(foto));
  }

  @Test
  void setelahDuaRetryMenjadiImportFailed() throws Exception {
    EdgeBap bap = withId(new EdgeBap(7L, "Budi", Instant.parse("2026-11-20T01:00:00Z")), 8L);
    bap.setAutoRetryCount(2);
    when(bapRepository.findById(8L)).thenReturn(Optional.of(bap));

    service.acknowledge(
        new EdgeBapAckRequest(List.of(), List.of(new EdgeBapAckRequest.Failure(8L, true))));

    assertEquals(EdgeBap.SYNC_IMPORT_FAILED, bap.getSyncStatus());
    assertEquals(2, bap.getAutoRetryCount());
  }

  private static EdgeBap withId(EdgeBap row, long id) throws Exception {
    Field field = EdgeBap.class.getDeclaredField("id");
    field.setAccessible(true);
    field.set(row, id);
    return row;
  }
}
