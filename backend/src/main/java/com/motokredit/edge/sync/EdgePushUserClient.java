package com.motokredit.edge.sync;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/** HTTP client CORE → Edge untuk health + push user (API key). */
@Component
public class EdgePushUserClient {

  public static final String API_KEY_HEADER = "X-Edge-Api-Key";

  private final HttpClient httpClient =
      HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

  public record EdgeUserPushItem(
      @JsonProperty("core_user_id") long coreUserId,
      String username,
      @JsonProperty("password_hash") String passwordHash,
      @JsonProperty("full_name") String fullName,
      String jabatan,
      @JsonProperty("role_label") String roleLabel,
      @JsonProperty("edge_access") boolean edgeAccess,
      @JsonProperty("account_active") boolean accountActive,
      @JsonProperty("edge_menu_codes") List<String> edgeMenuCodes,
      @JsonProperty("home_branch") String homeBranch,
      @JsonProperty("face_reset_token") long faceResetToken,
      @JsonProperty("updated_at") Instant updatedAt) {}

  public record EdgeUserPushRequest(List<EdgeUserPushItem> users) {}

  public record EdgeHttpResult(int statusCode, String body) {
    public boolean ok() {
      return statusCode >= 200 && statusCode < 300;
    }
  }

  public EdgeHttpResult getCoreHealth(String baseUrl, String apiKey) throws Exception {
    String url = trimSlash(baseUrl) + "/api/core/health";
    HttpRequest request =
        HttpRequest.newBuilder(URI.create(url))
            .timeout(Duration.ofSeconds(15))
            .header(API_KEY_HEADER, apiKey)
            .GET()
            .build();
    HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    return new EdgeHttpResult(response.statusCode(), response.body());
  }

  public EdgeHttpResult pushUsers(String baseUrl, String apiKey, String jsonBody) throws Exception {
    String url = trimSlash(baseUrl) + "/api/core/users/push";
    HttpRequest request =
        HttpRequest.newBuilder(URI.create(url))
            .timeout(Duration.ofSeconds(60))
            .header(API_KEY_HEADER, apiKey)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
            .build();
    HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    return new EdgeHttpResult(response.statusCode(), response.body());
  }

  public static String describeFailure(EdgeHttpResult result) {
    if (result.statusCode() == HttpStatus.UNAUTHORIZED.value()) {
      return "API key Edge ditolak.";
    }
    String body = result.body() == null ? "" : result.body().trim();
    if (body.length() > 200) {
      body = body.substring(0, 200) + "…";
    }
    return "HTTP " + result.statusCode() + (body.isEmpty() ? "" : ": " + body);
  }

  private static String trimSlash(String baseUrl) {
    String trimmed = baseUrl == null ? "" : baseUrl.trim();
    while (trimmed.endsWith("/")) {
      trimmed = trimmed.substring(0, trimmed.length() - 1);
    }
    return trimmed;
  }
}
