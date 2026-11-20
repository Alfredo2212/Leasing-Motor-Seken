package com.xentrix.edge.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.xentrix.edge.config.EdgeBapProperties;
import com.xentrix.edge.domain.EdgeBap;
import com.xentrix.edge.domain.EdgeBapFile;
import com.xentrix.edge.repo.EdgeBapFileRepository;
import com.xentrix.edge.repo.EdgeBapRepository;
import com.xentrix.edge.web.dto.BapMutationResponse;
import com.xentrix.edge.web.dto.BapSubmitRequest;
import com.xentrix.edge.web.dto.EdgeSessionResponse;
import jakarta.servlet.http.HttpServletRequest;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

class EdgeBapServiceTest {

  private EdgeBapRepository bapRepository;
  private EdgeBapFileRepository fileRepository;
  private EdgeAuthService authService;
  private EdgeFaceService faceService;
  private EdgeBapService service;
  private HttpServletRequest request;
  private Path storageDir;

  @BeforeEach
  void setUp(@TempDir Path tempDir) {
    storageDir = tempDir;
    bapRepository = mock(EdgeBapRepository.class);
    fileRepository = mock(EdgeBapFileRepository.class);
    authService = mock(EdgeAuthService.class);
    faceService = mock(EdgeFaceService.class);
    EdgeBapProperties properties = new EdgeBapProperties();
    properties.setStorageDir(tempDir.toString());
    service = new EdgeBapService(bapRepository, fileRepository, authService, faceService, properties);
    request = mock(HttpServletRequest.class);
    when(authService.currentSession(request))
        .thenReturn(
            new EdgeSessionResponse(
                true, 7L, "petugas", "Petugas", List.of("EDGE_BAP"), true, true, "ok"));
    when(faceService.isFaceOkToday(request)).thenReturn(true);
  }

  @Test
  void submitTanpaNamaDitolakDanTidakMenyimpan() {
    ResponseStatusException ex =
        assertThrows(
            ResponseStatusException.class,
            () -> service.submit(requestWithNama("  "), List.of(), request));
    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    assertEquals(EdgeBapService.MSG_NAMA, ex.getReason());
    verify(bapRepository, never()).save(any());
  }

  @Test
  void fotoLebihDari250KbDitolakDanBatchTidakTersimpan() {
    byte[] big = new byte[EdgeBapFileRules.MAX_BYTES + 1];
    big[0] = (byte) 0xFF;
    big[1] = (byte) 0xD8;
    big[2] = (byte) 0xFF;
    MockMultipartFile file = new MockMultipartFile("files", "besar.jpg", "image/jpeg", big);

    ResponseStatusException ex =
        assertThrows(
            ResponseStatusException.class,
            () -> service.submit(requestWithNama("Budi"), List.of(file), request));
    assertEquals(EdgeBapFileRules.MSG_OVERSIZE, ex.getReason());
    verify(bapRepository, never()).save(any());
    verify(fileRepository, never()).saveAll(any());
  }

  @Test
  void heicDitolakDenganPesanIndonesia() {
    byte[] jpeg = new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x00};
    MockMultipartFile file = new MockMultipartFile("files", "foto.heic", "image/heic", jpeg);
    ResponseStatusException ex =
        assertThrows(
            ResponseStatusException.class,
            () -> service.submit(requestWithNama("Budi"), List.of(file), request));
    assertEquals(EdgeBapFileRules.MSG_HEIC, ex.getReason());
    verify(bapRepository, never()).save(any());
  }

  @Test
  void submitJpegKecilMenyimpanSha256() throws Exception {
    byte[] jpeg = new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x10};
    MockMultipartFile file = new MockMultipartFile("files", "foto.jpg", "image/jpeg", jpeg);
    when(bapRepository.save(any())).thenAnswer(inv -> withId(inv.getArgument(0), 15L));
    when(fileRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));

    BapMutationResponse response = service.submit(requestWithNama("Siti"), List.of(file), request);

    assertEquals(15L, response.id());
    assertEquals("Siti", response.namaDebitur());
    verify(fileRepository).saveAll(any());
  }

  @Test
  void pdfDitolak() {
    byte[] pdf = "%PDF-1.4".getBytes();
    MockMultipartFile file = new MockMultipartFile("files", "dok.pdf", "application/pdf", pdf);
    ResponseStatusException ex =
        assertThrows(
            ResponseStatusException.class,
            () -> service.submit(requestWithNama("Budi"), List.of(file), request));
    assertEquals(EdgeBapFileRules.MSG_NOT_IMAGE, ex.getReason());
  }

  @Test
  void editSetelahSubmitDitolak() {
    EdgeBap row = new EdgeBap(7L, "Budi", Instant.parse("2026-11-20T08:00:00Z"));
    when(bapRepository.findByIdAndCoreUserId(3L, 7L)).thenReturn(Optional.of(row));

    ResponseStatusException ex =
        assertThrows(ResponseStatusException.class, () -> service.rejectUpdate(3L, request));
    assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    assertEquals(EdgeBapService.MSG_EDIT, ex.getReason());
  }

  @Test
  void editMilikOrangLainTidakDitemukan() {
    when(bapRepository.findByIdAndCoreUserId(anyLong(), anyLong())).thenReturn(Optional.empty());
    ResponseStatusException ex =
        assertThrows(ResponseStatusException.class, () -> service.rejectUpdate(9L, request));
    assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
  }

  @Test
  void daftarHanyaMemanggilBarisUserSendiri() throws Exception {
    EdgeBap mine = withId(new EdgeBap(7L, "Milik Saya", Instant.parse("2026-11-20T01:00:00Z")), 3L);
    when(bapRepository.findByCoreUserIdOrderBySubmittedAtDesc(7L)).thenReturn(List.of(mine));

    var list = service.listMine(request);
    assertEquals(1, list.items().size());
    assertEquals("Milik Saya", list.items().get(0).namaDebitur());
    verify(bapRepository).findByCoreUserIdOrderBySubmittedAtDesc(7L);
  }

  @Test
  void tanpaGrantMenuDitolak() {
    when(authService.currentSession(request))
        .thenReturn(
            new EdgeSessionResponse(
                true, 7L, "petugas", "Petugas", List.of("EDGE_ABSENSI"), true, true, "ok"));
    ResponseStatusException ex =
        assertThrows(
            ResponseStatusException.class,
            () -> service.submit(requestWithNama("Budi"), List.of(), request));
    assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    assertEquals(EdgeBapService.MSG_MENU, ex.getReason());
  }

  @Test
  void fileTersimpanDiLuarDenganSha() throws Exception {
    byte[] jpeg = new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x22};
    MockMultipartFile file = new MockMultipartFile("files", "unit.jpg", "image/jpeg", jpeg);
    when(bapRepository.save(any())).thenAnswer(inv -> withId(inv.getArgument(0), 4L));
    when(fileRepository.saveAll(any()))
        .thenAnswer(
            inv -> {
              @SuppressWarnings("unchecked")
              List<EdgeBapFile> rows = (List<EdgeBapFile>) inv.getArgument(0);
              assertEquals(1, rows.size());
              assertEquals(64, rows.get(0).getSha256().length());
              assertTrue(rows.get(0).getRelativePath().startsWith("7/"));
              assertTrue(Files.exists(storageDir.resolve(rows.get(0).getRelativePath())));
              return rows;
            });
    service.submit(requestWithNama("Budi"), List.of(file), request);
  }

  private static EdgeBap withId(EdgeBap row, long id) throws Exception {
    Field field = EdgeBap.class.getDeclaredField("id");
    field.setAccessible(true);
    field.set(row, id);
    return row;
  }

  private static BapSubmitRequest requestWithNama(String nama) {
    return new BapSubmitRequest(
        nama, null, null, null, null, null, null, null, null, null, null, null, null, null, null,
        null, null, null, null, null, null, null);
  }
}
