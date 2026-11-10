package com.motokredit.backup;

import com.motokredit.common.web.ApiException;
import java.net.URI;
import java.net.URISyntaxException;
import org.springframework.http.HttpStatus;

/**
 * Parser JDBC URL PostgreSQL Spring ({@code jdbc:postgresql://host:port/db}) menjadi host / port /
 * database untuk argumen {@code pg_dump}.
 */
public final class PostgresJdbcUrl {

  private final String host;
  private final int port;
  private final String database;

  private PostgresJdbcUrl(String host, int port, String database) {
    this.host = host;
    this.port = port;
    this.database = database;
  }

  public String host() {
    return host;
  }

  public int port() {
    return port;
  }

  public String database() {
    return database;
  }

  /**
   * @param jdbcUrl misalnya {@code jdbc:postgresql://localhost:8888/motokredit}
   * @throws ApiException jika URL kosong atau tidak bisa di-parse
   */
  public static PostgresJdbcUrl parse(String jdbcUrl) {
    if (jdbcUrl == null || jdbcUrl.isBlank()) {
      throw new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "URL database tidak dikonfigurasi. Periksa spring.datasource.url / DATABASE_URL.");
    }
    String trimmed = jdbcUrl.trim();
    if (!trimmed.startsWith("jdbc:")) {
      throw invalidUrl(trimmed);
    }
    try {
      URI uri = new URI(trimmed.substring("jdbc:".length()));
      String host = uri.getHost();
      if (host == null || host.isBlank()) {
        throw invalidUrl(trimmed);
      }
      int port = uri.getPort() > 0 ? uri.getPort() : 5432;
      String path = uri.getPath();
      if (path == null || path.isBlank() || "/".equals(path)) {
        throw invalidUrl(trimmed);
      }
      String database = path.startsWith("/") ? path.substring(1) : path;
      int slash = database.indexOf('/');
      if (slash >= 0) {
        database = database.substring(0, slash);
      }
      if (database.isBlank()) {
        throw invalidUrl(trimmed);
      }
      return new PostgresJdbcUrl(host, port, database);
    } catch (URISyntaxException ex) {
      throw invalidUrl(trimmed);
    }
  }

  private static ApiException invalidUrl(String jdbcUrl) {
    return new ApiException(
        HttpStatus.INTERNAL_SERVER_ERROR,
        "URL database tidak valid untuk backup: " + jdbcUrl);
  }
}
