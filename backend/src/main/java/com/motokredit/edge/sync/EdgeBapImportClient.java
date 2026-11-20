package com.motokredit.edge.sync;

import com.motokredit.edge.sync.EdgePushUserClient.EdgeHttpResult;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class EdgeBapImportClient {

  private final HttpClient httpClient =
      HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

  public record FileItem(long id, String originalName, String sha256, long sizeBytes) {}

  public record Batch(
      long id,
      long coreUserId,
      String namaDebitur,
      String jenisKendaraan,
      String merk,
      String type,
      String tahunPembuatan,
      String nomorPolisi,
      String nomorMesin,
      String nomorRangka,
      String warna,
      String nomorStnk,
      LocalDate tanggalBerlakuStnkMulai,
      LocalDate tanggalBerlakuStnkAkhir,
      String bpkbAtasNama,
      String bpkbNomor,
      LocalDate bpkbTanggalDikeluarkan,
      String pemilik,
      BigDecimal nilaiTaksasiHargaPasar,
      BigDecimal nilaiTaksasiInternet,
      BigDecimal nilaiTaksasiShowroom,
      String namaShowroom,
      BigDecimal nilaiTaksasiPenjual,
      String keteranganLainnya,
      Instant submittedAt,
      String syncStatus,
      int autoRetryCount,
      List<FileItem> files) {}

  public record ExportResponse(List<Batch> batches) {}

  public record AckFailure(long id, boolean stopAuto) {}

  public record AckRequest(List<Long> importedIds, List<AckFailure> failed) {}

  public record BytesResult(int statusCode, byte[] body) {
    public boolean ok() {
      return statusCode >= 200 && statusCode < 300;
    }
  }

  public EdgeHttpResult export(String baseUrl, String apiKey, boolean manual) throws Exception {
    String url =
        trimSlash(baseUrl) + "/api/core/bap/export?manual=" + (manual ? "true" : "false");
    HttpRequest request =
        HttpRequest.newBuilder(URI.create(url))
            .timeout(Duration.ofSeconds(60))
            .header(EdgePushUserClient.API_KEY_HEADER, apiKey)
            .GET()
            .build();
    HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    return new EdgeHttpResult(response.statusCode(), response.body());
  }

  public BytesResult downloadFile(String baseUrl, String apiKey, long bapId, long fileId)
      throws Exception {
    String url = trimSlash(baseUrl) + "/api/core/bap/" + bapId + "/files/" + fileId;
    HttpRequest request =
        HttpRequest.newBuilder(URI.create(url))
            .timeout(Duration.ofSeconds(60))
            .header(EdgePushUserClient.API_KEY_HEADER, apiKey)
            .GET()
            .build();
    HttpResponse<byte[]> response =
        httpClient.send(request, HttpResponse.BodyHandlers.ofByteArray());
    return new BytesResult(response.statusCode(), response.body());
  }

  public EdgeHttpResult acknowledge(String baseUrl, String apiKey, String jsonBody)
      throws Exception {
    String url = trimSlash(baseUrl) + "/api/core/bap/ack";
    HttpRequest request =
        HttpRequest.newBuilder(URI.create(url))
            .timeout(Duration.ofSeconds(30))
            .header(EdgePushUserClient.API_KEY_HEADER, apiKey)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
            .build();
    HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    return new EdgeHttpResult(response.statusCode(), response.body());
  }

  static String trimSlash(String baseUrl) {
    String trimmed = baseUrl == null ? "" : baseUrl.trim();
    while (trimmed.endsWith("/")) {
      trimmed = trimmed.substring(0, trimmed.length() - 1);
    }
    return trimmed;
  }
}
