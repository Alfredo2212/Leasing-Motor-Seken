package com.motokredit.addon;

import com.motokredit.license.LicenseTokenVerifier;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Base64;

/** Kunci sementara untuk menandatangani token dan paket uji. */
public final class AddonTestKeys {

  public static final Instant NOW = Instant.parse("2026-12-30T03:30:00Z");
  private static final KeyPair KEYS = generate();

  private AddonTestKeys() {}

  public static LicenseTokenVerifier verifier() {
    return verifier(NOW);
  }

  public static LicenseTokenVerifier verifier(Instant now) {
    return new LicenseTokenVerifier(KEYS.getPublic(), Clock.fixed(now, ZoneOffset.ofHours(7)));
  }

  public static byte[] sign(byte[] data) {
    try {
      Signature s = Signature.getInstance("SHA256withRSA");
      s.initSign(KEYS.getPrivate());
      s.update(data);
      return s.sign();
    } catch (Exception ex) {
      throw new IllegalStateException(ex);
    }
  }

  public static String nonce(String seed) {
    return (seed + "_".repeat(40)).substring(0, 40);
  }

  public static String moduleToken(String mid, String seed, String paket, String... fitur) {
    return moduleToken(mid, seed, NOW.minus(Duration.ofMinutes(10)), paket, fitur);
  }

  public static String moduleToken(
      String mid, String seed, Instant nbf, String paket, String... fitur) {
    String list = String.join("\",\"", fitur);
    return token(
        mid,
        seed,
        nbf,
        ",\"kind\":\"MODULE\",\"paket\":\"" + paket + "\",\"fitur\":[\"" + list + "\"]");
  }

  public static String token(String mid, String seed, Instant nbf, String extra) {
    byte[] payload =
        ("{\"v\":2,\"nbf\":\""
                + time(nbf)
                + "\",\"exp\":\""
                + time(nbf.plus(Duration.ofHours(1)))
                + "\",\"nonce\":\""
                + nonce(seed)
                + "\",\"mid\":\""
                + mid
                + "\""
                + extra
                + "}")
            .getBytes(StandardCharsets.UTF_8);
    Base64.Encoder b64 = Base64.getUrlEncoder().withoutPadding();
    return b64.encodeToString(payload) + "." + b64.encodeToString(sign(payload));
  }

  private static String time(Instant t) {
    return t.atOffset(ZoneOffset.ofHours(7)).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
  }

  private static KeyPair generate() {
    try {
      KeyPairGenerator g = KeyPairGenerator.getInstance("RSA");
      g.initialize(2048);
      return g.generateKeyPair();
    } catch (Exception ex) {
      throw new IllegalStateException(ex);
    }
  }
}
