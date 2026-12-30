package com.motokredit.addon.paket;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.addon.AddonModules;
import com.motokredit.common.web.ApiException;
import com.motokredit.license.LicenseTokenVerifier;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Membaca zip paket add-on di memori. Isinya {@code manifest.json}, {@code manifest.sig}, dan
 * berkas yang tercantum di manifest. Tanda tangan RSA-SHA256 dihitung atas {@link #AWALAN} diikuti
 * byte manifest, supaya tidak tertukar dengan tanda tangan token lisensi.
 */
@Component
public class AddonArsip {

  public static final String MANIFEST = "manifest.json";
  public static final String TANDA_TANGAN = "manifest.sig";
  public static final String AWALAN = "XENTRIX-ADDON-V1\n";
  public static final int MAKS_ZIP = 5 * 1024 * 1024;
  static final int MAKS_ISI = 20 * 1024 * 1024;
  static final int MAKS_MANIFEST = 64 * 1024;
  static final int MAKS_ENTRI = 100;
  static final String MSG_RUSAK = "File paket add-on rusak atau bukan zip yang valid.";

  private static final int FORMAT = 1;
  private static final Set<String> FIELD =
      Set.of("format", "paket", "versi", "minXentrix", "fitur", "berkas");
  private static final Pattern PATH = Pattern.compile("^[a-z0-9_]+/[a-z0-9_-]+\\.[a-z0-9]+$");
  private static final Pattern SHA256 = Pattern.compile("^[0-9a-f]{64}$");
  private static final ObjectMapper JSON =
      new ObjectMapper()
          .enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION)
          .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);

  /** Paket yang tanda tangan dan checksum-nya sudah cocok. */
  public record Isi(
      AddonManifest manifest, byte[] manifestMentah, byte[] tandaTangan, Map<String, byte[]> berkas) {}

  private final LicenseTokenVerifier verifier;

  public AddonArsip(LicenseTokenVerifier verifier) {
    this.verifier = verifier;
  }

  public Isi baca(byte[] zip) {
    if (zip == null || zip.length == 0) {
      throw salah("Pilih file paket add-on terlebih dahulu.");
    }
    if (zip.length > MAKS_ZIP) {
      throw salah("Ukuran paket add-on maksimal 5 MB.");
    }
    Map<String, byte[]> entri = buka(zip);
    byte[] mentah = entri.remove(MANIFEST);
    byte[] sig = entri.remove(TANDA_TANGAN);
    if (mentah == null || sig == null) {
      throw salah("File ini bukan paket add-on Xentrix yang bertanda tangan.");
    }
    byte[] tandaTangan = decode(sig);
    AddonManifest manifest = manifest(mentah, tandaTangan);
    for (String path : entri.keySet()) {
      if (!manifest.berkas().containsKey(path)) {
        throw salah("Paket add-on berisi file yang tidak tercantum di manifest.");
      }
    }
    manifest
        .berkas()
        .forEach(
            (path, hash) -> {
              byte[] isi = entri.get(path);
              if (isi == null) {
                throw salah("File " + path + " tidak ada di paket add-on.");
              }
              if (!sha256(isi).equals(hash)) {
                throw salah("Isi file " + path + " di paket add-on sudah diubah atau rusak.");
              }
            });
    return new Isi(manifest, mentah, tandaTangan, entri);
  }

  /** Memeriksa tanda tangan lalu membaca manifest. */
  public AddonManifest manifest(byte[] mentah, byte[] tandaTangan) {
    if (mentah == null || mentah.length == 0 || mentah.length > MAKS_MANIFEST) {
      throw salah("Manifest paket add-on tidak valid.");
    }
    byte[] awalan = AWALAN.getBytes(StandardCharsets.US_ASCII);
    byte[] data = new byte[awalan.length + mentah.length];
    System.arraycopy(awalan, 0, data, 0, awalan.length);
    System.arraycopy(mentah, 0, data, awalan.length, mentah.length);
    if (!verifier.signatureMatches(data, tandaTangan)) {
      throw salah("Tanda tangan paket add-on tidak valid. Paket mungkin sudah diubah.");
    }
    return urai(mentah);
  }

  public static String sha256(byte[] isi) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(isi));
    } catch (NoSuchAlgorithmException ex) {
      throw new IllegalStateException(ex);
    }
  }

  private static Map<String, byte[]> buka(byte[] zip) {
    Map<String, byte[]> entri = new LinkedHashMap<>();
    int sisa = MAKS_ISI;
    try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(zip))) {
      ZipEntry e;
      while ((e = in.getNextEntry()) != null) {
        if (entri.size() >= MAKS_ENTRI) {
          throw salah("Paket add-on berisi terlalu banyak file.");
        }
        String nama = e.getName();
        if (!MANIFEST.equals(nama) && !TANDA_TANGAN.equals(nama) && !pathSah(nama)) {
          throw salah("Paket add-on berisi file yang tidak diizinkan.");
        }
        byte[] isi = in.readNBytes(sisa + 1);
        if (isi.length > sisa) {
          throw salah("Isi paket add-on terlalu besar.");
        }
        sisa -= isi.length;
        if (entri.put(nama, isi) != null) {
          throw salah("Paket add-on berisi file ganda.");
        }
      }
    } catch (IOException | IllegalArgumentException ex) {
      throw salah(MSG_RUSAK);
    }
    if (entri.isEmpty()) {
      throw salah(MSG_RUSAK);
    }
    return entri;
  }

  private static boolean pathSah(String path) {
    return path.length() <= 128 && PATH.matcher(path).matches();
  }

  private static byte[] decode(byte[] sig) {
    try {
      if (sig.length <= 1024) {
        return Base64.getDecoder().decode(new String(sig, StandardCharsets.US_ASCII).strip());
      }
    } catch (IllegalArgumentException ignored) {
      // ditolak di bawah
    }
    throw salah("Tanda tangan paket add-on tidak valid. Paket mungkin sudah diubah.");
  }

  private static AddonManifest urai(byte[] mentah) {
    JsonNode n;
    try {
      n = JSON.readTree(mentah);
    } catch (IOException ex) {
      throw manifestSalah();
    }
    if (n == null || !n.isObject()) {
      throw manifestSalah();
    }
    JsonNode format = n.get("format");
    if (format == null || !format.isInt() || format.intValue() != FORMAT) {
      throw salah("Format paket add-on tidak didukung. Perbarui Xentrix terlebih dahulu.");
    }
    Set<String> nama = new HashSet<>();
    n.fieldNames().forEachRemaining(nama::add);
    if (!nama.equals(FIELD)) {
      throw manifestSalah();
    }
    String paket = teks(n.get("paket"));
    String versi = teks(n.get("versi"));
    String min = teks(n.get("minXentrix"));
    JsonNode fiturNode = n.get("fitur");
    JsonNode berkasNode = n.get("berkas");
    if (!AddonModules.kodeSah(paket)
        || !AddonVersi.sah(versi)
        || !AddonVersi.sah(min)
        || !fiturNode.isArray()
        || fiturNode.isEmpty()
        || fiturNode.size() > AddonModules.MAKS_FITUR
        || !berkasNode.isObject()) {
      throw manifestSalah();
    }
    List<String> fitur = new ArrayList<>();
    for (JsonNode f : fiturNode) {
      String kode = teks(f);
      if (!AddonModules.kodeSah(kode) || fitur.contains(kode)) {
        throw manifestSalah();
      }
      fitur.add(kode);
    }
    Map<String, String> berkas = new LinkedHashMap<>();
    berkasNode
        .properties()
        .forEach(
            e -> {
              String hash = teks(e.getValue());
              if (!pathSah(e.getKey()) || !SHA256.matcher(hash).matches()) {
                throw manifestSalah();
              }
              berkas.put(e.getKey(), hash);
            });
    return new AddonManifest(paket, versi, min, List.copyOf(fitur), Map.copyOf(berkas));
  }

  private static String teks(JsonNode n) {
    if (n == null || !n.isTextual()) {
      throw manifestSalah();
    }
    return n.textValue();
  }

  private static ApiException manifestSalah() {
    return salah("Manifest paket add-on tidak valid.");
  }

  private static ApiException salah(String pesan) {
    return new ApiException(HttpStatus.BAD_REQUEST, pesan);
  }
}
