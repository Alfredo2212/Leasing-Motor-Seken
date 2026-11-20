package com.motokredit.edge.sync;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.motokredit.edge.sync.EdgePushUserClient.EdgeHttpResult;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Component;

/** HTTP client CORE → Edge untuk antrian otorisasi (queue async terpisah). */
@Component
public class EdgePushOtorisasiClient {

  private final HttpClient httpClient =
      HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

  public record PendingItem(
      @JsonProperty("core_request_id") long coreRequestId,
      @JsonProperty("assignee_user_id") long assigneeUserId,
      String jenis,
      @JsonProperty("pengaju_nama") String pengajuNama,
      @JsonProperty("assignee_nama") String assigneeNama,
      @JsonProperty("loan_contract_id") Long loanContractId,
      @JsonProperty("no_referensi") String noReferensi,
      BigDecimal plafon,
      @JsonProperty("snapshot_ringkas") String snapshotRingkas,
      @JsonProperty("created_at_core") Instant createdAtCore) {}

  public record PendingPushRequest(List<PendingItem> items) {}

  public record RemoveRequest(@JsonProperty("core_request_ids") List<Long> coreRequestIds) {}

  public record ConfirmItem(
      @JsonProperty("core_request_id") long coreRequestId, boolean ok, String message) {}

  public record ConfirmRequest(List<ConfirmItem> items) {}

  public record DecisionItem(
      @JsonProperty("core_request_id") long coreRequestId,
      @JsonProperty("assignee_user_id") long assigneeUserId,
      String aksi,
      String keterangan,
      @JsonProperty("decided_at") Instant decidedAt) {}

  public record DecisionExportResponse(List<DecisionItem> items) {}

  public record DecisionAckRequest(@JsonProperty("core_request_ids") List<Long> coreRequestIds) {}

  public EdgeHttpResult pushPending(String baseUrl, String apiKey, String jsonBody)
      throws Exception {
    return post(baseUrl, apiKey, "/api/core/otorisasi/pending/push", jsonBody);
  }

  public EdgeHttpResult removePending(String baseUrl, String apiKey, String jsonBody)
      throws Exception {
    return post(baseUrl, apiKey, "/api/core/otorisasi/pending/remove", jsonBody);
  }

  public EdgeHttpResult confirm(String baseUrl, String apiKey, String jsonBody) throws Exception {
    return post(baseUrl, apiKey, "/api/core/otorisasi/confirm", jsonBody);
  }

  public EdgeHttpResult exportDecisions(String baseUrl, String apiKey) throws Exception {
    String url = trimSlash(baseUrl) + "/api/core/otorisasi/decisions/export";
    HttpRequest request =
        HttpRequest.newBuilder(URI.create(url))
            .timeout(Duration.ofSeconds(30))
            .header(EdgePushUserClient.API_KEY_HEADER, apiKey)
            .GET()
            .build();
    HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    return new EdgeHttpResult(response.statusCode(), response.body());
  }

  public EdgeHttpResult ackDecisions(String baseUrl, String apiKey, String jsonBody)
      throws Exception {
    return post(baseUrl, apiKey, "/api/core/otorisasi/decisions/ack", jsonBody);
  }

  private EdgeHttpResult post(String baseUrl, String apiKey, String path, String jsonBody)
      throws Exception {
    String url = trimSlash(baseUrl) + path;
    HttpRequest request =
        HttpRequest.newBuilder(URI.create(url))
            .timeout(Duration.ofSeconds(60))
            .header(EdgePushUserClient.API_KEY_HEADER, apiKey)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(jsonBody == null ? "{}" : jsonBody))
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
