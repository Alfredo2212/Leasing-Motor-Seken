package com.motokredit.license;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.addon.AddonModules;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Verifikasi token lisensi offline (RSA-2048, SHA256withRSA), payload versi 2.
 * Field wajib: {@code v}, {@code nbf}, {@code exp}, {@code nonce}, {@code mid}.
 * Opsional: {@code kind} ({@code CORE}|{@code EDGE}|{@code BRANCH}; default CORE bila absen),
 * {@code seat} (integer ≥ 2, hanya BRANCH), {@code paket} dan {@code fitur} (hanya MODULE).
 * Jendela {@code nbf}/{@code exp} memakai jam dinding server (Asia/Jakarta), bukan tanggal bisnis.
 */
@Component
public final class LicenseTokenVerifier {

  static final ZoneId JAKARTA = ZoneId.of("Asia/Jakarta");
  static final ZoneOffset JAKARTA_OFFSET = ZoneOffset.ofHours(7);
  static final Duration WINDOW = Duration.ofHours(1);
  private static final int VERSION = 2;
  private static final int MAX_TOKEN_LENGTH = 8192;
  private static final Pattern NONCE = Pattern.compile("^[A-Za-z0-9_-]{32,256}$");
  private static final Set<String> REQUIRED_FIELDS = Set.of("v", "nbf", "exp", "nonce", "mid");
  private static final Set<String> ALLOWED_FIELDS =
      Set.of("v", "nbf", "exp", "nonce", "mid", "kind", "seat", "paket", "fitur");
  private static final String BEGIN = "-----BEGIN PUBLIC KEY-----";
  private static final String END = "-----END PUBLIC KEY-----";
  private static final ObjectMapper JSON =
      new ObjectMapper().enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION);

  private final PublicKey publicKey;
  private final Clock clock;

  /** Kunci publik classpath {@code license/public.pem}, jam dinding Asia/Jakarta. */
  @Autowired
  public LicenseTokenVerifier() {
    this(readClasspathPublicKey(), Clock.system(JAKARTA));
  }

  /** Tes memakai kunci ephemeral dan jam tetap. */
  public LicenseTokenVerifier(PublicKey publicKey, Clock clock) {
    if (publicKey == null || clock == null) {
      throw new IllegalArgumentException("Kunci publik dan jam wajib diisi.");
    }
    if (!(publicKey instanceof java.security.interfaces.RSAPublicKey rsa)
        || rsa.getModulus().bitLength() != 2048) {
      throw new IllegalArgumentException("Kunci publik lisensi harus RSA-2048.");
    }
    this.publicKey = publicKey;
    this.clock = clock;
  }

  public LicenseTokenClaims verify(String token) {
    LicenseTokenClaims claims = verifySignature(token);
    Instant now = clock.instant();
    if (now.isBefore(claims.notBefore())) {
      throw new LicenseTokenException("Token lisensi belum berlaku.");
    }
    if (now.isAfter(claims.expiresAt())) {
      throw new LicenseTokenException("Token lisensi sudah kedaluwarsa.");
    }
    return claims;
  }

  /**
   * Memeriksa tanda tangan dan isi token tanpa jendela waktunya. Hanya untuk membaca ulang token
   * yang sudah ditukar.
   */
  public LicenseTokenClaims verifyRedeemed(String token) {
    return verifySignature(token);
  }

  /** Memeriksa tanda tangan data lain yang diterbitkan pemegang kunci lisensi. */
  public boolean signatureMatches(byte[] data, byte[] signature) {
    return data != null && signature != null && signatureValid(data, signature);
  }

  private LicenseTokenClaims verifySignature(String token) {
    if (token == null || token.length() < 3 || token.length() > MAX_TOKEN_LENGTH || token.indexOf('.') < 1) {
      throw new LicenseTokenException("Format token lisensi tidak valid.");
    }
    int dot = token.indexOf('.');
    if (dot != token.lastIndexOf('.') || dot == token.length() - 1) {
      throw new LicenseTokenException("Format token lisensi tidak valid.");
    }
    byte[] payload = decode(token.substring(0, dot));
    byte[] signature = decode(token.substring(dot + 1));
    if (payload.length == 0 || signature.length == 0 || !signatureValid(payload, signature)) {
      throw new LicenseTokenException("Tanda tangan token lisensi tidak valid.");
    }

    JsonNode node = readPayload(payload);
    int version = requireVersion(node);
    String nonce = requireNonce(node);
    String mid = requireMachineCode(node);
    LicenseKind kind = requireKind(node);
    Integer seat = requireSeat(node, kind);
    String paket = requirePaket(node, kind);
    List<String> fitur = requireFitur(node, kind);
    OffsetDateTime notBefore = requireJakartaTime(node.get("nbf"));
    OffsetDateTime expiresAt = requireJakartaTime(node.get("exp"));
    if (!expiresAt.toInstant().equals(notBefore.toInstant().plus(WINDOW))) {
      throw new LicenseTokenException("Masa berlaku token lisensi harus tepat 1 jam.");
    }
    return new LicenseTokenClaims(
        version,
        notBefore.toInstant(),
        expiresAt.toInstant(),
        nonce,
        mid,
        kind,
        seat,
        paket,
        fitur);
  }

  private static String requirePaket(JsonNode node, LicenseKind kind) {
    JsonNode paket = node.get("paket");
    if (kind != LicenseKind.MODULE) {
      if (paket != null) {
        throw new LicenseTokenException("Payload token lisensi tidak valid.");
      }
      return null;
    }
    if (paket == null || !paket.isTextual() || !AddonModules.kodeSah(paket.textValue())) {
      throw new LicenseTokenException("Nama paket pada token lisensi tidak valid.");
    }
    return paket.textValue();
  }

  private static List<String> requireFitur(JsonNode node, LicenseKind kind) {
    JsonNode fitur = node.get("fitur");
    if (kind != LicenseKind.MODULE) {
      if (fitur != null) {
        throw new LicenseTokenException("Payload token lisensi tidak valid.");
      }
      return List.of();
    }
    String pesan = "Daftar fitur pada token lisensi tidak valid.";
    if (fitur == null
        || !fitur.isArray()
        || fitur.isEmpty()
        || fitur.size() > AddonModules.MAKS_FITUR) {
      throw new LicenseTokenException(pesan);
    }
    List<String> hasil = new ArrayList<>();
    for (JsonNode f : fitur) {
      if (!f.isTextual() || !AddonModules.kodeSah(f.textValue()) || hasil.contains(f.textValue())) {
        throw new LicenseTokenException(pesan);
      }
      hasil.add(f.textValue());
    }
    return hasil;
  }

  PublicKey rsaPublicKey() {
    return publicKey;
  }

  private boolean signatureValid(byte[] payload, byte[] signature) {
    try {
      Signature verifier = Signature.getInstance("SHA256withRSA");
      verifier.initVerify(publicKey);
      verifier.update(payload);
      return verifier.verify(signature);
    } catch (GeneralSecurityException ex) {
      return false;
    }
  }

  private static byte[] decode(String part) {
    try {
      return Base64.getUrlDecoder().decode(part);
    } catch (IllegalArgumentException ex) {
      throw new LicenseTokenException("Format token lisensi tidak valid.");
    }
  }

  private static JsonNode readPayload(byte[] payload) {
    try (JsonParser parser = JSON.createParser(payload)) {
      parser.enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION);
      JsonNode node = JSON.readTree(parser);
      if (parser.nextToken() != null || node == null || !node.isObject()) {
        throw new LicenseTokenException("Payload token lisensi tidak valid.");
      }
      Set<String> names = new HashSet<>();
      node.fieldNames().forEachRemaining(names::add);
      if (!names.containsAll(REQUIRED_FIELDS) || !ALLOWED_FIELDS.containsAll(names)) {
        throw new LicenseTokenException("Payload token lisensi tidak valid.");
      }
      return node;
    } catch (LicenseTokenException ex) {
      throw ex;
    } catch (IOException ex) {
      throw new LicenseTokenException("Payload token lisensi tidak valid.");
    }
  }

  private static int requireVersion(JsonNode node) {
    JsonNode version = node.get("v");
    if (version == null || !version.isIntegralNumber() || !version.canConvertToInt() || version.intValue() != VERSION) {
      throw new LicenseTokenException("Versi token lisensi tidak didukung.");
    }
    return VERSION;
  }

  private static String requireNonce(JsonNode node) {
    JsonNode nonce = node.get("nonce");
    if (nonce == null || !nonce.isTextual() || !NONCE.matcher(nonce.textValue()).matches()) {
      throw new LicenseTokenException("Nonce token lisensi tidak valid.");
    }
    return nonce.textValue();
  }

  private static String requireMachineCode(JsonNode node) {
    JsonNode mid = node.get("mid");
    if (mid == null || !mid.isTextual() || !LicenseRequestCode.isCanonical(mid.textValue())) {
      throw new LicenseTokenException("Kode mesin token lisensi tidak valid.");
    }
    return mid.textValue();
  }

  private static LicenseKind requireKind(JsonNode node) {
    JsonNode kind = node.get("kind");
    if (kind == null || kind.isNull()) {
      return LicenseKind.CORE;
    }
    if (!kind.isTextual()) {
      throw new LicenseTokenException("Jenis lisensi token tidak valid.");
    }
    return LicenseKind.parseOrDefault(kind.textValue());
  }

  private static Integer requireSeat(JsonNode node, LicenseKind kind) {
    JsonNode seat = node.get("seat");
    if (kind == LicenseKind.BRANCH) {
      if (seat == null || !seat.isIntegralNumber() || !seat.canConvertToInt() || seat.intValue() < 2) {
        throw new LicenseTokenException("Nomor seat cabang pada token tidak valid.");
      }
      return seat.intValue();
    }
    if (seat != null && !seat.isNull()) {
      throw new LicenseTokenException("Payload token lisensi tidak valid.");
    }
    return null;
  }

  private static OffsetDateTime requireJakartaTime(JsonNode node) {
    if (node == null || !node.isTextual()) {
      throw new LicenseTokenException("Waktu token lisensi tidak valid.");
    }
    OffsetDateTime parsed;
    try {
      parsed = OffsetDateTime.parse(node.textValue());
    } catch (DateTimeParseException ex) {
      throw new LicenseTokenException("Waktu token lisensi tidak valid.");
    }
    if (!JAKARTA_OFFSET.equals(parsed.getOffset())) {
      throw new LicenseTokenException("Waktu token lisensi tidak valid.");
    }
    return parsed;
  }

  private static PublicKey readClasspathPublicKey() {
    ClassLoader loader = LicenseTokenVerifier.class.getClassLoader();
    try (InputStream in = loader.getResourceAsStream("license/public.pem")) {
      if (in == null) {
        throw new IllegalStateException("Kunci publik lisensi tidak ada di classpath: license/public.pem");
      }
      String pem = new String(in.readAllBytes(), StandardCharsets.US_ASCII);
      int begin = pem.indexOf(BEGIN);
      int end = pem.indexOf(END);
      if (begin < 0 || end < begin) {
        throw new IllegalStateException("Kunci publik lisensi bukan PEM PUBLIC KEY.");
      }
      String body = pem.substring(begin + BEGIN.length(), end).replaceAll("\\s", "");
      byte[] der = Base64.getDecoder().decode(body);
      return KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(der));
    } catch (IllegalStateException ex) {
      throw ex;
    } catch (Exception ex) {
      throw new IllegalStateException("Gagal membaca kunci publik lisensi.", ex);
    }
  }
}
