package com.xentrix.hq.service;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xentrix.hq.service.HqPackageArchiveCatalog.AddonEntry;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/**
 * Memeriksa paket add-on rakitan {@code tools/addon/buat_paket.py} sebelum dibagikan. Aturannya
 * selaras dengan {@code AddonArsip} di CORE.
 */
@Component
public class HqAddonArchive {

  static final String AWALAN = "XENTRIX-ADDON-V1\n";
  static final int MAKS_ZIP = 5 * 1024 * 1024;
  private static final int MAKS_ISI = 20 * 1024 * 1024;
  private static final int MAKS_MANIFEST = 64 * 1024;
  private static final int MAKS_ENTRI = 100;
  private static final Set<String> FIELD =
      Set.of("format", "paket", "versi", "minXentrix", "fitur", "berkas");
  private static final Pattern PATH = Pattern.compile("^[a-z0-9_]+/[a-z0-9_-]+\\.[a-z0-9]+$");
  private static final Pattern VERSI = Pattern.compile("^\\d{1,6}(\\.\\d{1,6}){1,3}$");
  private static final ObjectMapper JSON =
      new ObjectMapper()
          .enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION)
          .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);

  record Verified(String minXentrix, List<String> fitur, byte[] bytes) {}

  private final HqLicenseSigner signer;

  public HqAddonArchive(HqLicenseSigner signer) {
    this.signer = signer;
  }

  Verified verify(AddonEntry entry) {
    byte[] zip;
    try {
      if (Files.size(entry.path()) > MAKS_ZIP) {
        throw bad("Ukuran paket add-on melebihi 5 MB.");
      }
      zip = Files.readAllBytes(entry.path());
    } catch (IOException ex) {
      throw bad("Arsip paket add-on tidak dapat dibaca.");
    }
    Map<String, byte[]> files = open(zip);
    byte[] manifest = files.remove("manifest.json");
    byte[] sig = files.remove("manifest.sig");
    if (manifest == null || sig == null) {
      throw bad("Arsip ini bukan paket add-on yang bertanda tangan.");
    }
    if (manifest.length == 0 || manifest.length > MAKS_MANIFEST) {
      throw badManifest();
    }
    byte[] signature;
    try {
      signature = Base64.getDecoder().decode(new String(sig, StandardCharsets.US_ASCII).strip());
    } catch (IllegalArgumentException ex) {
      throw bad("Tanda tangan paket add-on tidak valid.");
    }
    byte[] prefix = AWALAN.getBytes(StandardCharsets.US_ASCII);
    byte[] data = new byte[prefix.length + manifest.length];
    System.arraycopy(prefix, 0, data, 0, prefix.length);
    System.arraycopy(manifest, 0, data, prefix.length, manifest.length);
    if (!signer.verifySignature(data, signature)) {
      throw bad("Tanda tangan paket add-on tidak valid.");
    }

    JsonNode n;
    try {
      n = JSON.readTree(manifest);
    } catch (IOException ex) {
      throw badManifest();
    }
    if (n == null || !n.isObject()) {
      throw badManifest();
    }
    Set<String> names = new HashSet<>();
    n.fieldNames().forEachRemaining(names::add);
    if (!names.equals(FIELD) || !n.get("format").isInt() || n.get("format").intValue() != 1) {
      throw badManifest();
    }
    if (!entry.paket().equals(text(n.get("paket"))) || !entry.versi().equals(text(n.get("versi")))) {
      throw bad("Nama file arsip tidak cocok dengan isi manifest.");
    }
    String min = text(n.get("minXentrix"));
    JsonNode fiturNode = n.get("fitur");
    JsonNode berkas = n.get("berkas");
    if (!VERSI.matcher(min).matches()
        || !fiturNode.isArray()
        || fiturNode.isEmpty()
        || !berkas.isObject()) {
      throw badManifest();
    }
    List<String> fitur = new ArrayList<>();
    for (JsonNode f : fiturNode) {
      String kode = text(f);
      if (!HqAddonCatalog.kodeSah(kode) || fitur.contains(kode)) {
        throw badManifest();
      }
      fitur.add(kode);
    }
    if (berkas.size() != files.size()) {
      throw bad("Isi paket add-on tidak cocok dengan manifest.");
    }
    for (Map.Entry<String, JsonNode> e : berkas.properties()) {
      byte[] isi = files.get(e.getKey());
      if (isi == null || !sha256(isi).equals(text(e.getValue()))) {
        throw bad("Isi paket add-on sudah diubah atau rusak.");
      }
    }
    return new Verified(min, List.copyOf(fitur), zip);
  }

  static int compareVersions(String a, String b) {
    String[] x = a.split("\\.");
    String[] y = b.split("\\.");
    for (int i = 0; i < Math.max(x.length, y.length); i++) {
      int c =
          Integer.compare(
              i < x.length ? Integer.parseInt(x[i]) : 0, i < y.length ? Integer.parseInt(y[i]) : 0);
      if (c != 0) {
        return c;
      }
    }
    return 0;
  }

  static String sha256(byte[] data) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
    } catch (NoSuchAlgorithmException ex) {
      throw new IllegalStateException(ex);
    }
  }

  private static Map<String, byte[]> open(byte[] zip) {
    Map<String, byte[]> files = new HashMap<>();
    int left = MAKS_ISI;
    try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(zip))) {
      ZipEntry e;
      while ((e = in.getNextEntry()) != null) {
        String name = e.getName();
        boolean allowed =
            name.equals("manifest.json")
                || name.equals("manifest.sig")
                || (name.length() <= 128 && PATH.matcher(name).matches());
        if (!allowed || files.size() >= MAKS_ENTRI) {
          throw bad("Paket add-on berisi file yang tidak diizinkan.");
        }
        byte[] isi = in.readNBytes(left + 1);
        if (isi.length > left) {
          throw bad("Isi paket add-on terlalu besar.");
        }
        left -= isi.length;
        files.put(name, isi);
      }
    } catch (IOException | IllegalArgumentException ex) {
      throw bad("Arsip paket add-on rusak.");
    }
    if (files.isEmpty()) {
      throw bad("Arsip paket add-on rusak.");
    }
    return files;
  }

  private static String text(JsonNode n) {
    if (n == null || !n.isTextual()) {
      throw badManifest();
    }
    return n.textValue();
  }

  private static ResponseStatusException badManifest() {
    return bad("Manifest paket add-on tidak valid.");
  }

  private static ResponseStatusException bad(String pesan) {
    return new ResponseStatusException(HttpStatus.BAD_REQUEST, pesan);
  }
}
