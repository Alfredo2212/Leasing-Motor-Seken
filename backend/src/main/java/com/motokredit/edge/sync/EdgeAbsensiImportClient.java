package com.motokredit.edge.sync;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.motokredit.edge.sync.EdgePushUserClient.EdgeHttpResult;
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
public class EdgeAbsensiImportClient {

  private final HttpClient httpClient =
      HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

  public record EdgeAbsensiExportItem(
      long id,
      @JsonProperty("core_user_id") long coreUserId,
      LocalDate tanggal,
      @JsonProperty("masuk_at") Instant masukAt,
      @JsonProperty("pulang_at") Instant pulangAt,
      @JsonProperty("kode_cabang_masuk") String kodeCabangMasuk,
      @JsonProperty("kode_cabang_pulang") String kodeCabangPulang,
      @JsonProperty("sync_status") String syncStatus,
      @JsonProperty("updated_at") Instant updatedAt) {}

  public record EdgeAbsensiExportResponse(List<EdgeAbsensiExportItem> records) {}

  public record EdgeAbsensiAckRequest(
      @JsonProperty("imported_ids") List<Long> importedIds,
      @JsonProperty("failed_ids") List<Long> failedIds) {}

  public EdgeHttpResult exportPending(String baseUrl, String apiKey) throws Exception {
    String url = trimSlash(baseUrl) + "/api/core/absensi/export";
    HttpRequest request =
        HttpRequest.newBuilder(URI.create(url))
            .timeout(Duration.ofSeconds(60))
            .header(EdgePushUserClient.API_KEY_HEADER, apiKey)
            .GET()
            .build();
    HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    return new EdgeHttpResult(response.statusCode(), response.body());
  }

  public EdgeHttpResult acknowledge(String baseUrl, String apiKey, String jsonBody)
      throws Exception {
    String url = trimSlash(baseUrl) + "/api/core/absensi/ack";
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

  private static String trimSlash(String baseUrl) {
    String trimmed = baseUrl == null ? "" : baseUrl.trim();
    while (trimmed.endsWith("/")) {
      trimmed = trimmed.substring(0, trimmed.length() - 1);
    }
    return trimmed;
  }
}
