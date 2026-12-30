package com.motokredit.suratpk.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.common.web.ApiException;
import com.motokredit.suratpk.model.SuratPkMapping;
import com.motokredit.suratpk.model.SuratPkMappingKey;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Isi paket sementara khusus dev, dibaca dari folder lokal di luar jar. File baru dibaca saat
 * dipakai, jadi file yang hilang atau rusak tidak menghalangi backend start.
 */
@Component
public class DevSuratPkPaket implements SuratPkPaket {

  static final String FILE_DEFAULT = "default-surat-pk.json";
  static final String FILE_TEMPLATE = "template-surat-pk.xlsx";

  private static final Logger log = LoggerFactory.getLogger(DevSuratPkPaket.class);

  record Konfigurasi(Map<SuratPkMappingKey, SuratPkMapping.Pilihan> mapping) {}

  private final Path folder;
  private final ObjectMapper objectMapper;

  public DevSuratPkPaket(
      @Value("${app.suratpk.dev-dir:../data/suratpk}") String folder, ObjectMapper objectMapper) {
    this.folder = Path.of(folder);
    this.objectMapper = objectMapper;
  }

  @Override
  public SuratPkMapping mappingDefault() {
    Path file = folder.resolve(FILE_DEFAULT);
    if (!Files.isRegularFile(file)) {
      return SuratPkMapping.bawaan();
    }
    try {
      Konfigurasi konfig = objectMapper.readValue(Files.readAllBytes(file), Konfigurasi.class);
      return konfig == null || konfig.mapping() == null
          ? SuratPkMapping.bawaan()
          : new SuratPkMapping(konfig.mapping());
    } catch (IOException | RuntimeException ex) {
      log.warn("Konfigurasi default Surat PK tidak dapat dibaca: {}", file, ex);
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_ENTITY, "Konfigurasi default Surat PK tidak dapat dibaca.");
    }
  }

  @Override
  public byte[] template() {
    Path file = folder.resolve(FILE_TEMPLATE);
    try {
      return Files.readAllBytes(file);
    } catch (IOException ex) {
      log.warn("Template Surat PK tidak ditemukan: {}", file.toAbsolutePath());
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_ENTITY, "Template Surat PK belum tersedia.");
    }
  }
}
