package com.motokredit.edge.sync;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.motokredit.edge.sync.EdgePushUserClient.EdgeHttpResult;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.util.List;
import org.springframework.stereotype.Component;

/** HTTP client CORE → Edge untuk push titik Kehadiran. */
@Component
public class EdgePushKehadiranClient {

  private final HttpClient httpClient =
      HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

  public record EdgeKehadiranPushItem(
      @JsonProperty("kode_cabang") String kodeCabang,
      @JsonProperty("jam_masuk") LocalTime jamMasuk,
      @JsonProperty("jam_pulang") LocalTime jamPulang,
      double lat,
      double lng,
      @JsonProperty("radius_m") int radiusM,
      @JsonProperty("updated_at") Instant updatedAt) {}

  public record EdgeKehadiranPushRequest(List<EdgeKehadiranPushItem> points) {}

  public EdgeHttpResult pushPoints(String baseUrl, String apiKey, String jsonBody) throws Exception {
    String url = trimSlash(baseUrl) + "/api/core/kehadiran/push";
    HttpRequest request =
        HttpRequest.newBuilder(URI.create(url))
            .timeout(Duration.ofSeconds(60))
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
