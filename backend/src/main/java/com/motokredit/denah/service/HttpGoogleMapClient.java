package com.motokredit.denah.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.common.web.ApiException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
public class HttpGoogleMapClient implements GoogleMapClient {

  private static final String MSG_STATIC = "Gagal mengambil peta dari Google.";

  private final ObjectMapper objectMapper;
  private final HttpClient httpClient =
      HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

  public HttpGoogleMapClient(ObjectMapper objectMapper) {
    this.objectMapper = objectMapper;
  }

  @Override
  public String encodedPolyline(String apiKey, double alat, double alng, double blat, double blng) {
    try {
      String body =
          """
          {"origin":{"location":{"latLng":{"latitude":%s,"longitude":%s}}},\
          "destination":{"location":{"latLng":{"latitude":%s,"longitude":%s}}},\
          "travelMode":"DRIVE"}\
          """
              .formatted(
                  num(alat), num(alng), num(blat), num(blng));
      HttpRequest request =
          HttpRequest.newBuilder(
                  URI.create("https://routes.googleapis.com/directions/v2:computeRoutes"))
              .timeout(Duration.ofSeconds(20))
              .header("Content-Type", "application/json")
              .header("X-Goog-Api-Key", apiKey)
              .header("X-Goog-FieldMask", "routes.polyline.encodedPolyline")
              .POST(HttpRequest.BodyPublishers.ofString(body))
              .build();
      HttpResponse<String> response =
          httpClient.send(request, HttpResponse.BodyHandlers.ofString());
      if (response.statusCode() / 100 != 2) {
        return null;
      }
      JsonNode routes = objectMapper.readTree(response.body()).path("routes");
      if (!routes.isArray() || routes.isEmpty()) {
        return null;
      }
      String encoded = routes.get(0).path("polyline").path("encodedPolyline").asText("");
      return encoded.isBlank() ? null : encoded;
    } catch (Exception ex) {
      return null;
    }
  }

  @Override
  public byte[] staticMapPng(
      String apiKey, double alat, double alng, double blat, double blng, String encodedPath) {
    String url =
        "https://maps.googleapis.com/maps/api/staticmap?size=640x400&zoom=16&maptype=roadmap"
            + "&center="
            + num(blat)
            + ","
            + num(blng)
            + "&markers="
            + enc("color:green|label:A|" + num(alat) + "," + num(alng))
            + "&markers="
            + enc("color:red|label:B|" + num(blat) + "," + num(blng))
            + "&path="
            + enc("color:0x0000ff|weight:4|enc:" + encodedPath)
            + "&key="
            + enc(apiKey);
    try {
      HttpRequest request =
          HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(20)).GET().build();
      HttpResponse<byte[]> response = httpClient.send(request, HttpResponse.BodyHandlers.ofByteArray());
      byte[] body = response.body() == null ? new byte[0] : response.body();
      if (response.statusCode() / 100 != 2 || body.length < 8 || body[0] == '{') {
        throw new ApiException(HttpStatus.BAD_GATEWAY, MSG_STATIC);
      }
      return body;
    } catch (ApiException ex) {
      throw ex;
    } catch (Exception ex) {
      throw new ApiException(HttpStatus.BAD_GATEWAY, MSG_STATIC);
    }
  }

  private static String num(double value) {
    return String.format(Locale.US, "%.6f", value);
  }

  private static String enc(String raw) {
    return URLEncoder.encode(raw, StandardCharsets.UTF_8);
  }
}
