package com.motokredit.suratpk.service;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.addon.AddonFiturHandler;
import com.motokredit.addon.AddonModules;
import com.motokredit.common.web.ApiException;
import com.motokredit.suratpk.model.SuratPkMapping;
import com.motokredit.suratpk.model.SuratPkMapping.Pilihan;
import com.motokredit.suratpk.model.SuratPkMappingKey;
import com.motokredit.suratpk.web.dto.SuratPkDtos.MappingPerubahan;
import java.io.IOException;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/** Isi Surat PK di dalam paket add-on. */
@Component
public class SuratPkAddonFitur implements AddonFiturHandler {

  static final String TEMPLATE = "surat_pk/template.xlsx";
  static final String DEFAULT = "surat_pk/default.json";

  private static final ObjectMapper JSON =
      new ObjectMapper()
          .enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION)
          .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);

  private final SuratPkExcelWriter writer;

  public SuratPkAddonFitur(SuratPkExcelWriter writer) {
    this.writer = writer;
  }

  @Override
  public String kode() {
    return AddonModules.SURAT_PK;
  }

  @Override
  public Set<String> berkas() {
    return Set.of(TEMPLATE, DEFAULT);
  }

  @Override
  public void periksa(Map<String, byte[]> isi) {
    mapping(isi.get(DEFAULT));
    writer.periksaTemplate(isi.get(TEMPLATE));
  }

  /** Bentuk: {@code {"mapping": {"KODE": {"sumber": "...", "konstanta": "..."}}}}. */
  static SuratPkMapping mapping(byte[] json) {
    JsonNode root;
    try {
      root = json == null ? null : JSON.readTree(json);
    } catch (IOException ex) {
      root = null;
    }
    if (root == null || !root.isObject() || root.size() != 1 || !root.path("mapping").isObject()) {
      throw salah("Konfigurasi default Surat PK tidak dapat dibaca.");
    }
    Map<SuratPkMappingKey, Pilihan> hasil = new EnumMap<>(SuratPkMappingKey.class);
    for (Map.Entry<String, JsonNode> e : root.get("mapping").properties()) {
      SuratPkMappingKey key =
          SuratPkMappingKey.dariKode(e.getKey())
              .orElseThrow(() -> salah("Baris mapping default Surat PK tidak dikenal."));
      JsonNode p = e.getValue();
      JsonNode konstanta = p.path("konstanta");
      boolean sah =
          p.isObject()
              && p.path("sumber").isTextual()
              && (konstanta.isMissingNode() || konstanta.isNull() || konstanta.isTextual())
              && p.properties().stream()
                  .allMatch(f -> f.getKey().equals("sumber") || f.getKey().equals("konstanta"));
      if (!sah) {
        throw salah("Mapping default untuk " + key.label() + " tidak valid.");
      }
      try {
        hasil.put(
            key,
            SuratPkMappingService.validasi(
                key,
                new MappingPerubahan(
                    key.name(),
                    p.get("sumber").textValue(),
                    konstanta.isTextual() ? konstanta.textValue() : null,
                    false)));
      } catch (ApiException ex) {
        throw salah("Mapping default Surat PK: " + ex.getMessage());
      }
    }
    return new SuratPkMapping(hasil);
  }

  private static ApiException salah(String pesan) {
    return new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, pesan);
  }
}
