package com.motokredit.edge.sync;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.motokredit.edge.sync.EdgePushUserClient.EdgeHttpResult;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import org.springframework.stereotype.Component;

/** HTTP client CORE → Edge untuk push titik Denah (tanpa PNG Google). */
@Component
public class EdgePushDenahClient {

  private final HttpClient httpClient =
      HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

  public record EdgeDenahPushItem(
      String ref,
      @JsonProperty("debitur_id") long debiturId,
      String cif,
      String label,
      double lat,
      double lng,
      @JsonProperty("foto_base64") String fotoBase64) {}

  public record EdgeDenahPushRequest(List<EdgeDenahPushItem> points) {}

  public EdgeHttpResult pushPoints(String baseUrl, String apiKey, String jsonBody) throws Exception {
    String url = trimSlash(baseUrl) + "/api/core/denah/push";
    HttpRequest request =
        HttpRequest.newBuilder(URI.create(url))
            .timeout(Duration.ofSeconds(120))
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
