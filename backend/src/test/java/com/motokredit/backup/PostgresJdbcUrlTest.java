package com.motokredit.backup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.motokredit.common.web.ApiException;
import org.junit.jupiter.api.Test;

class PostgresJdbcUrlTest {

  @Test
  void parsesLocalDefaultPortStyleUrl() {
    PostgresJdbcUrl parsed = PostgresJdbcUrl.parse("jdbc:postgresql://localhost:8888/motokredit");
    assertEquals("localhost", parsed.host());
    assertEquals(8888, parsed.port());
    assertEquals("motokredit", parsed.database());
  }

  @Test
  void parsesDockerServiceUrlAndDefaultPort() {
    PostgresJdbcUrl parsed = PostgresJdbcUrl.parse("jdbc:postgresql://db/motokredit");
    assertEquals("db", parsed.host());
    assertEquals(5432, parsed.port());
    assertEquals("motokredit", parsed.database());
  }

  @Test
  void parsesUrlWithQueryParams() {
    PostgresJdbcUrl parsed =
        PostgresJdbcUrl.parse("jdbc:postgresql://db:5432/motokredit?ssl=false");
    assertEquals("db", parsed.host());
    assertEquals(5432, parsed.port());
    assertEquals("motokredit", parsed.database());
  }

  @Test
  void rejectsBlankAndNonJdbc() {
    assertThrows(ApiException.class, () -> PostgresJdbcUrl.parse(" "));
    assertThrows(ApiException.class, () -> PostgresJdbcUrl.parse("postgresql://localhost/db"));
    assertThrows(ApiException.class, () -> PostgresJdbcUrl.parse("jdbc:postgresql://localhost/"));
  }
}
