package com.motokredit.license;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.security.interfaces.RSAPublicKey;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class LicenseTokenVerifierTest {

  private static final String NONCE = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefg";
  private static final Instant NOT_BEFORE = Instant.parse("2026-11-05T01:00:00Z");
  private static final Instant EXPIRES = NOT_BEFORE.plus(Duration.ofHours(1));
  private static final LicenseRequestCode MACHINE = new LicenseRequestCode("verifier-machine");
  private static final String MID = MACHINE.canonical();

  private static KeyPair keys;

  @BeforeAll
  static void generateEphemeralKeyPair() throws Exception {
    KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
    generator.initialize(2048);
    keys = generator.generateKeyPair();
  }

  @Test
  void acceptsValidTokenIncludingWindowEdges() throws Exception {
    String token = sign(NOT_BEFORE, EXPIRES, 2, NONCE);

    LicenseTokenClaims atStart = verifyAt(token, NOT_BEFORE);
    assertEquals(2, atStart.version());
    assertEquals(NOT_BEFORE, atStart.notBefore());
    assertEquals(EXPIRES, atStart.expiresAt());
    assertEquals(NONCE, atStart.nonce());
    assertEquals(MID, atStart.mid());

    assertEquals(NONCE, verifyAt(token, NOT_BEFORE.plus(Duration.ofMinutes(30))).nonce());
    assertEquals(NONCE, verifyAt(token, EXPIRES).nonce());
  }

  @Test
  void rejectsExpiredToken() throws Exception {
    String token = sign(NOT_BEFORE, EXPIRES, 2, NONCE);
    assertThrows(LicenseTokenException.class, () -> verifyAt(token, EXPIRES.plusSeconds(1)));
  }

  @Test
  void rejectsNotYetValidToken() throws Exception {
    String token = sign(NOT_BEFORE, EXPIRES, 2, NONCE);
    assertThrows(LicenseTokenException.class, () -> verifyAt(token, NOT_BEFORE.minusSeconds(1)));
  }

  @Test
  void rejectsFlippedSignatureBit() throws Exception {
    String token = sign(NOT_BEFORE, EXPIRES, 2, NONCE);
    int dot = token.indexOf('.');
    byte[] signature = Base64.getUrlDecoder().decode(token.substring(dot + 1));
    signature[0] ^= 0x01;
    String flipped =
        token.substring(0, dot + 1) + Base64.getUrlEncoder().withoutPadding().encodeToString(signature);

    assertThrows(LicenseTokenException.class, () -> verifyAt(flipped, NOT_BEFORE.plusSeconds(1)));
  }

  @Test
  void rejectsWindowThatIsNotExactlyOneHour() throws Exception {
    String token = sign(NOT_BEFORE, EXPIRES.plusSeconds(1), 2, NONCE);
    assertThrows(LicenseTokenException.class, () -> verifyAt(token, NOT_BEFORE.plusSeconds(1)));
  }

  @Test
  void rejectsBadNonceCharset() throws Exception {
    String token = sign(NOT_BEFORE, EXPIRES, 2, "0123456789ABCDEFGHIJKLMNOPQRSTU!");
    assertThrows(LicenseTokenException.class, () -> verifyAt(token, NOT_BEFORE.plusSeconds(1)));
  }

  @Test
  void rejectsWrongVersion() throws Exception {
    String token = sign(NOT_BEFORE, EXPIRES, 1, NONCE);
    LicenseTokenException ex =
        assertThrows(
            LicenseTokenException.class, () -> verifyAt(token, NOT_BEFORE.plusSeconds(1)));
    assertEquals("Versi token lisensi tidak didukung.", ex.getMessage());
  }

  @Test
  void rejectsMissingMachineCode() throws Exception {
    String json =
        "{\"v\":2,\"nbf\":\""
            + formatJakarta(NOT_BEFORE)
            + "\",\"exp\":\""
            + formatJakarta(EXPIRES)
            + "\",\"nonce\":\""
            + NONCE
            + "\"}";
    String token = signPayload(json);
    assertThrows(LicenseTokenException.class, () -> verifyAt(token, NOT_BEFORE.plusSeconds(1)));
  }

  @Test
  void rejectsDashedMachineCode() throws Exception {
    String token = sign(NOT_BEFORE, EXPIRES, 2, NONCE, MACHINE.display());
    LicenseTokenException ex =
        assertThrows(
            LicenseTokenException.class, () -> verifyAt(token, NOT_BEFORE.plusSeconds(1)));
    assertEquals("Kode mesin token lisensi tidak valid.", ex.getMessage());
  }

  @Test
  void rejectsMachineCodeOutsideAlphabet() throws Exception {
    String token = sign(NOT_BEFORE, EXPIRES, 2, NONCE, "0" + MID.substring(1));
    assertThrows(LicenseTokenException.class, () -> verifyAt(token, NOT_BEFORE.plusSeconds(1)));
  }

  @Test
  void rejectsExtraField() throws Exception {
    String json =
        "{\"v\":2,\"nbf\":\""
            + formatJakarta(NOT_BEFORE)
            + "\",\"exp\":\""
            + formatJakarta(EXPIRES)
            + "\",\"nonce\":\""
            + NONCE
            + "\",\"mid\":\""
            + MID
            + "\",\"kid\":\"no\"}";
    String token = signPayload(json);
    assertThrows(LicenseTokenException.class, () -> verifyAt(token, NOT_BEFORE.plusSeconds(1)));
  }

  @Test
  void rejectsOffsetOutsideJakarta() throws Exception {
    String json =
        "{\"v\":2,\"nbf\":\"2026-11-05T01:00:00Z\",\"exp\":\"2026-11-05T02:00:00Z\",\"nonce\":\""
            + NONCE
            + "\",\"mid\":\""
            + MID
            + "\"}";
    String token = signPayload(json);
    assertThrows(LicenseTokenException.class, () -> verifyAt(token, NOT_BEFORE.plusSeconds(1)));
  }

  @Test
  void loadsEmbeddedRsa2048PublicKey() {
    RSAPublicKey key = (RSAPublicKey) new LicenseTokenVerifier().rsaPublicKey();
    assertEquals(2048, key.getModulus().bitLength());
  }

  private static LicenseTokenClaims verifyAt(String token, Instant now) {
    Clock clock = Clock.fixed(now, LicenseTokenVerifier.JAKARTA);
    return new LicenseTokenVerifier(keys.getPublic(), clock).verify(token);
  }

  private static String sign(Instant notBefore, Instant expiresAt, int version, String nonce)
      throws Exception {
    return sign(notBefore, expiresAt, version, nonce, MID);
  }

  private static String sign(
      Instant notBefore, Instant expiresAt, int version, String nonce, String mid) throws Exception {
    String json =
        "{\"v\":"
            + version
            + ",\"nbf\":\""
            + formatJakarta(notBefore)
            + "\",\"exp\":\""
            + formatJakarta(expiresAt)
            + "\",\"nonce\":\""
            + nonce
            + "\",\"mid\":\""
            + mid
            + "\"}";
    return signPayload(json);
  }

  private static String signPayload(String json) throws Exception {
    byte[] payload = json.getBytes(StandardCharsets.UTF_8);
    Signature signature = Signature.getInstance("SHA256withRSA");
    signature.initSign(keys.getPrivate());
    signature.update(payload);
    Base64.Encoder encoder = Base64.getUrlEncoder().withoutPadding();
    return encoder.encodeToString(payload) + "." + encoder.encodeToString(signature.sign());
  }

  private static String formatJakarta(Instant instant) {
    return OffsetDateTime.ofInstant(instant, ZoneOffset.ofHours(7))
        .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
  }
}
