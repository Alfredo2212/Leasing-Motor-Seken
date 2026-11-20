package com.motokredit.debitur.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.motokredit.common.web.ApiException;
import com.motokredit.debitur.config.FileStorageProperties;
import java.nio.file.Files;
import org.junit.jupiter.api.Test;
import org.springframework.web.multipart.MultipartFile;

class LokasiFotoLimitTest {

  @Test
  void fotoLokasiDiAtas250KbDitolak() throws Exception {
    FileStorageProperties props = new FileStorageProperties();
    props.setFileStoragePathNasabah(Files.createTempDirectory("nasabah-lokasi").toString());
    FileStorageService storage = new FileStorageService(props);
    MultipartFile file = mock(MultipartFile.class);
    when(file.isEmpty()).thenReturn(false);
    when(file.getSize()).thenReturn(FileStorageService.LOKASI_MAX_BYTES + 1);
    when(file.getContentType()).thenReturn("image/jpeg");
    when(file.getOriginalFilename()).thenReturn("lokasi.jpg");
    assertThrows(ApiException.class, () -> storage.assertLokasiImage(file));
  }
}
