package com.xentrix.hq.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.xentrix.hq.config.HqProperties;
import com.xentrix.hq.service.HqLicenseSigner.SignedToken;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;

class HqLicenseSignerTest {

  @Test
  void signsBranchTokenWhenPrivateKeyPresent() throws Exception {
    Path key =
        Path.of("").toAbsolutePath().resolve("../../tools/license/private.pem").normalize();
    if (!Files.isRegularFile(key)) {
      key = Path.of("../tools/license/private.pem").toAbsolutePath().normalize();
    }
    if (!Files.isRegularFile(key)) {
      key = Path.of("../../tools/license/private.pem").toAbsolutePath().normalize();
    }
    assumeTrue(Files.isRegularFile(key), "private.pem tidak ada di lingkungan CI");

    HqProperties props = new HqProperties();
    props.setLicensePrivateKey(key.toString());
    HqLicenseSigner signer = new HqLicenseSigner(props);

    String mid = "ABCDEFGHJKLMNPQRSTUVWXY23";
    String nonce = signer.newNonce();
    OffsetDateTime nbf = OffsetDateTime.now(HqLicenseSigner.JAKARTA).withNano(0);
    SignedToken token = signer.sign(mid, "BRANCH", 2, nbf, nonce);

    assertEquals("BRANCH", token.kind());
    assertTrue(token.token().contains("."));
    assertEquals(1, token.token().chars().filter(c -> c == '.').count());
    // payload contains kind+seat
    String payloadB64 = token.token().substring(0, token.token().indexOf('.'));
    String json =
        new String(java.util.Base64.getUrlDecoder().decode(pad(payloadB64)), java.nio.charset.StandardCharsets.UTF_8);
    assertTrue(json.contains("\"kind\":\"BRANCH\""));
    assertTrue(json.contains("\"seat\":2"));
  }

  private static String pad(String b64) {
    int mod = b64.length() % 4;
    if (mod == 0) return b64;
    return b64 + "====".substring(mod);
  }
}
