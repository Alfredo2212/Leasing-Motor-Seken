package com.motokredit.edge.sync;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.motokredit.edge.sync.EdgePushUserClient.EdgeHttpResult;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Component;

/** HTTP client CORE → Edge untuk push/pull Collector. */
@Component
public class EdgePushCollectorClient {

  private final HttpClient httpClient =
      HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

  public record PoolNorekMeta(String norek, int hariTunggak, Short kol) {}

  public record PoolItem(
      @JsonProperty("debitur_id") long debiturId,
      String cif,
      String nama,
      @JsonProperty("norek_aktif") List<String> norekAktif,
      @JsonProperty("norek_pool") List<PoolNorekMeta> norekPool) {}

  public record PoolPushRequest(List<PoolItem> items) {}

  public record AngsuranRow(
      String norek,
      int noAngsuran,
      String tglJatuhTempo,
      int hariTunggak,
      String sisaPokok,
      String sisaBunga,
      String denda,
      String totalTgk,
      Short kolSaatIni,
      Short kolCif,
      String status) {}

  public record AngsuranSection(String norek, List<AngsuranRow> rows) {}

  public record AngsuranItem(
      String cif,
      String nama,
      String noHp,
      String alamat,
      String asOf,
      List<AngsuranSection> sections) {}

  public record AngsuranPushRequest(List<AngsuranItem> items) {}

  public record PantauItem(
      String mode,
      String cif,
      String nama,
      String norek,
      int hariTunggak,
      String saldoTitipan) {}

  public record PantauPushRequest(
      boolean setoranOn, boolean nplOn, List<PantauItem> items) {}

  public record FeedbackItem(
      long id,
      String cif,
      String jenis,
      String keterangan,
      @JsonProperty("submitted_at") Instant submittedAt,
      @JsonProperty("submitter_user_id") long submitterUserId,
      @JsonProperty("submitter_name") String submitterName,
      @JsonProperty("foto_base64") String fotoBase64) {}

  public record FeedbackExportResponse(List<FeedbackItem> items) {}

  public record FeedbackAckRequest(List<Long> importedIds) {}

  public EdgeHttpResult pushPool(String baseUrl, String apiKey, String jsonBody) throws Exception {
    return post(baseUrl, apiKey, "/api/core/collector/pool/push", jsonBody);
  }

  public EdgeHttpResult pushAngsuran(String baseUrl, String apiKey, String jsonBody)
      throws Exception {
    return post(baseUrl, apiKey, "/api/core/collector/angsuran/push", jsonBody);
  }

  public EdgeHttpResult pushPantau(String baseUrl, String apiKey, String jsonBody) throws Exception {
    return post(baseUrl, apiKey, "/api/core/collector/pantau/push", jsonBody);
  }

  public EdgeHttpResult exportFeedback(String baseUrl, String apiKey) throws Exception {
    String url = trimSlash(baseUrl) + "/api/core/collector/feedback/export";
    HttpRequest request =
        HttpRequest.newBuilder(URI.create(url))
            .timeout(Duration.ofSeconds(60))
            .header(EdgePushUserClient.API_KEY_HEADER, apiKey)
            .GET()
            .build();
    HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    return new EdgeHttpResult(response.statusCode(), response.body());
  }

  public EdgeHttpResult ackFeedback(String baseUrl, String apiKey, String jsonBody)
      throws Exception {
    return post(baseUrl, apiKey, "/api/core/collector/feedback/ack", jsonBody);
  }

  private EdgeHttpResult post(String baseUrl, String apiKey, String path, String jsonBody)
      throws Exception {
    String url = trimSlash(baseUrl) + path;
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
