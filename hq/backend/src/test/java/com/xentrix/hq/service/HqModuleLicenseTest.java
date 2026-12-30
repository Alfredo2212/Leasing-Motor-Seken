package com.xentrix.hq.service;

import static com.xentrix.hq.service.HqAddonFixture.MID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xentrix.hq.web.dto.HqLicenseIssueRequest;
import com.xentrix.hq.web.dto.HqLicenseIssueResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Base64;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.web.server.ResponseStatusException;

class HqModuleLicenseTest {

  @TempDir Path root;
  HqAddonFixture fx;

  @BeforeEach
  void setUp() throws Exception {
    fx = new HqAddonFixture(root);
  }

  @Test
  void moduleTokenSignedAndRecorded() throws Exception {
    HqLicenseIssueResponse r = issue("MODULE", " uji ", List.of("SURAT_PK"));
    assertEquals("MODULE", r.kind());
    assertEquals("UJI", r.paket());
    assertEquals(List.of("SURAT_PK"), r.fitur());
    assertEquals(1, fx.issued.size());

    String[] parts = r.token().split("\\.");
    byte[] payload = Base64.getUrlDecoder().decode(parts[0]);
    assertTrue(fx.signer.verifySignature(payload, Base64.getUrlDecoder().decode(parts[1])));
    JsonNode json = new ObjectMapper().readTree(payload);
    assertEquals("MODULE", json.get("kind").asText());
    assertEquals("UJI", json.get("paket").asText());
    assertEquals("SURAT_PK", json.get("fitur").get(0).asText());
    assertFalse(json.has("seat"));

    when(fx.issues.search(any(), any(), any(), any(), any(), any())).thenReturn(fx.issued);
    String csv =
        new String(
            fx.licenses.exportCsv(null, 7L, null, null, null, null, null), StandardCharsets.UTF_8);
    assertTrue(csv.endsWith(",UJI,SURAT_PK\n"), csv);
  }

  @Test
  void invalidModuleRequestsRejected() {
    assertThrows(ResponseStatusException.class, () -> issue("MODULE", "", List.of("SURAT_PK")));
    assertThrows(ResponseStatusException.class, () -> issue("MODULE", "a\"b", List.of("SURAT_PK")));
    assertThrows(ResponseStatusException.class, () -> issue("MODULE", "UJI", List.of()));
    assertThrows(ResponseStatusException.class, () -> issue("MODULE", "UJI", List.of("LAIN")));
    assertThrows(ResponseStatusException.class, () -> issue("EDGE", "UJI", null));
    assertTrue(fx.issued.isEmpty());
  }

  @Test
  void existingKindsUnchanged() {
    HqLicenseIssueResponse r = issue("EDGE", null, null);
    assertNull(r.paket());
    String json =
        new String(
            Base64.getUrlDecoder().decode(r.token().split("\\.")[0]), StandardCharsets.UTF_8);
    assertTrue(json.endsWith("\"kind\":\"EDGE\"}"), json);
  }

  private HqLicenseIssueResponse issue(String kind, String paket, List<String> fitur) {
    return fx.licenses.issue(
        null, new HqLicenseIssueRequest(7L, kind, MID, null, null, paket, fitur));
  }
}
