package com.xentrix.hq.service;

import com.xentrix.hq.config.HqProperties;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.Signature;
import java.security.interfaces.RSAPrivateCrtKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.RSAPublicKeySpec;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/**
 * Terbitkan token lisensi v2 (payload JSON + RSA-SHA256) — selaras {@code
 * tools/license/issue-license.py}.
 *
 * <p>Rekomendasi format copy-paste (HQ §8): token mentah {@code b64url(payload).b64url(sig)} tanpa
 * prefix string di tubuh token (CORE verifier membaca {@code kind} di payload). UI menampilkan label
 * jenis terpisah.
 */
@Component
public class HqLicenseSigner {

  public static final ZoneId JAKARTA = ZoneId.of("Asia/Jakarta");
  private static final DateTimeFormatter JAKARTA_FMT =
      DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssXXX");
  private static final Pattern NONCE_PATTERN = Pattern.compile("^[A-Za-z0-9_-]{32,256}$");
  private static final Base64.Encoder B64URL = Base64.getUrlEncoder().withoutPadding();

  private final HqProperties properties;

  public HqLicenseSigner(HqProperties properties) {
    this.properties = properties;
  }

  public SignedToken sign(
      String mid, String kind, Integer seat, OffsetDateTime nbfJakarta, String nonce) {
    String kindNorm = kind.trim().toUpperCase();
    if (!kindNorm.equals("CORE") && !kindNorm.equals("EDGE") && !kindNorm.equals("BRANCH")) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Jenis lisensi tidak valid.");
    }
    if (kindNorm.equals("BRANCH")) {
      if (seat == null || seat < 2) {
        throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST, "Lisensi BRANCH wajib seat ≥ 2.");
      }
    } else if (seat != null) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Seat hanya untuk jenis BRANCH.");
    }
    return signPayload(
        mid, kindNorm, seat == null ? "" : ",\"seat\":" + seat, nbfJakarta, nonce);
  }

  /** Token MODULE: nama paket dan daftar fitur ikut ditandatangani. */
  public SignedToken signModule(
      String mid,
      String paket,
      List<String> fitur,
      OffsetDateTime nbfJakarta,
      String nonce) {
    String paketNorm = HqAddonCatalog.normalizePaket(paket);
    String fiturJson =
        String.join(
            ",", HqAddonCatalog.normalizeFitur(fitur).stream().map(f -> "\"" + f + "\"").toList());
    return signPayload(
        mid,
        "MODULE",
        ",\"paket\":\"" + paketNorm + "\",\"fitur\":[" + fiturJson + "]",
        nbfJakarta,
        nonce);
  }

  private SignedToken signPayload(
      String mid, String kindNorm, String extraClaims, OffsetDateTime nbfJakarta, String nonce) {
    if (nonce == null || !NONCE_PATTERN.matcher(nonce).matches()) {
      throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Nonce token tidak valid.");
    }

    OffsetDateTime nbf = nbfJakarta.withNano(0);
    OffsetDateTime exp = nbf.plusHours(1);
    String nbfText = nbf.format(JAKARTA_FMT);
    String expText = exp.format(JAKARTA_FMT);

    StringBuilder json = new StringBuilder(180);
    json.append("{\"v\":2,\"nbf\":\"")
        .append(nbfText)
        .append("\",\"exp\":\"")
        .append(expText)
        .append("\",\"nonce\":\"")
        .append(nonce)
        .append("\",\"mid\":\"")
        .append(mid)
        .append("\",\"kind\":\"")
        .append(kindNorm)
        .append('"');
    json.append(extraClaims).append('}');

    byte[] payload = json.toString().getBytes(StandardCharsets.UTF_8);
    byte[] signature = rsaSign(payload);
    String token = B64URL.encodeToString(payload) + "." + B64URL.encodeToString(signature);
    return new SignedToken(token, kindNorm, nonce, nbf, exp);
  }

  public String newNonce() {
    byte[] bytes = new byte[32];
    new SecureRandom().nextBytes(bytes);
    String nonce = B64URL.encodeToString(bytes);
    if (!NONCE_PATTERN.matcher(nonce).matches()) {
      // fallback hex
      nonce = HexFormat.of().formatHex(bytes) + HexFormat.of().formatHex(bytes);
      nonce = B64URL.encodeToString(nonce.getBytes(StandardCharsets.UTF_8));
    }
    return nonce;
  }

  /** Memeriksa tanda tangan dengan kunci publik yang diturunkan dari kunci privat HQ. */
  boolean verifySignature(byte[] data, byte[] signature) {
    Path keyPath = resolveKeyPath();
    if (!Files.isRegularFile(keyPath)) {
      throw new ResponseStatusException(
          HttpStatus.SERVICE_UNAVAILABLE,
          "Kunci privat lisensi tidak ditemukan di mesin HQ. Set HQ_LICENSE_PRIVATE_KEY.");
    }
    PublicKey publicKey;
    try {
      var key = (RSAPrivateCrtKey) loadPrivateKey(keyPath);
      publicKey =
          KeyFactory.getInstance("RSA")
              .generatePublic(
                  new RSAPublicKeySpec(
                      key.getModulus(), key.getPublicExponent()));
    } catch (Exception ex) {
      throw new ResponseStatusException(
          HttpStatus.INTERNAL_SERVER_ERROR, "Kunci lisensi di mesin HQ tidak dapat dibaca.");
    }
    try {
      Signature verifier = Signature.getInstance("SHA256withRSA");
      verifier.initVerify(publicKey);
      verifier.update(data);
      return verifier.verify(signature);
    } catch (GeneralSecurityException ex) {
      return false;
    }
  }

  private byte[] rsaSign(byte[] payload) {
    Path keyPath = resolveKeyPath();
    if (!Files.isRegularFile(keyPath)) {
      throw new ResponseStatusException(
          HttpStatus.SERVICE_UNAVAILABLE,
          "Kunci privat lisensi tidak ditemukan di mesin HQ. Set HQ_LICENSE_PRIVATE_KEY.");
    }
    try {
      PrivateKey key = loadPrivateKey(keyPath);
      Signature signer = Signature.getInstance("SHA256withRSA");
      signer.initSign(key);
      signer.update(payload);
      byte[] sig = signer.sign();
      if (sig.length != 256) {
        throw new ResponseStatusException(
            HttpStatus.INTERNAL_SERVER_ERROR, "Tanda tangan token tidak valid.");
      }
      return sig;
    } catch (ResponseStatusException ex) {
      throw ex;
    } catch (Exception ex) {
      throw new ResponseStatusException(
          HttpStatus.INTERNAL_SERVER_ERROR, "Token lisensi tidak dapat ditandatangani.");
    }
  }

  Path resolveKeyPath() {
    Path configured = Path.of(properties.getLicensePrivateKey());
    if (configured.isAbsolute()) {
      return configured.normalize();
    }
    Path cwd = Path.of("").toAbsolutePath().normalize();
    Path[] candidates =
        new Path[] {
          cwd.resolve(configured).normalize(),
          cwd.resolve("../../tools/license/private.pem").normalize(),
          cwd.resolve("../tools/license/private.pem").normalize(),
          cwd.getParent() == null
              ? null
              : cwd.getParent().resolve("tools/license/private.pem").normalize(),
        };
    for (Path candidate : candidates) {
      if (candidate != null && Files.isRegularFile(candidate)) {
        return candidate;
      }
    }
    return cwd.resolve(configured).normalize();
  }

  static PrivateKey loadPrivateKey(Path pemPath) throws Exception {
    String pem = Files.readString(pemPath, StandardCharsets.UTF_8);
    String normalized =
        pem.replace("-----BEGIN PRIVATE KEY-----", "")
            .replace("-----END PRIVATE KEY-----", "")
            .replace("-----BEGIN RSA PRIVATE KEY-----", "")
            .replace("-----END RSA PRIVATE KEY-----", "")
            .replaceAll("\\s", "");
    byte[] der = Base64.getDecoder().decode(normalized);
    // PKCS#8 expected; jika RSA PEM klasik, openssl-converted PKCS8 needed
    if (pem.contains("BEGIN RSA PRIVATE KEY")) {
      throw new IllegalStateException(
          "Private key harus PKCS#8 (BEGIN PRIVATE KEY). Konversi dengan openssl pkcs8.");
    }
    return KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(der));
  }

  public record SignedToken(
      String token, String kind, String nonce, OffsetDateTime nbf, OffsetDateTime exp) {}
}
