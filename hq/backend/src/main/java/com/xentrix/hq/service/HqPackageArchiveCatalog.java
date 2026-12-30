package com.xentrix.hq.service;

import com.xentrix.hq.config.HqProperties;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.springframework.stereotype.Component;

/**
 * Katalog arsip permanen — tidak melakukan git-diff per request (HQ §6).
 *
 * <p>Delta: {@code archive/Xentrix-update-{ver}.zip} atau folder {@code staging/{ver}/} dengan
 * manifest. Full: {@code archive/Xentrix-full-{ver}.zip}.
 */
@Component
public class HqPackageArchiveCatalog {

  public static final Pattern DELTA_ZIP = Pattern.compile("^Xentrix-update-(.+)\\.zip$", Pattern.CASE_INSENSITIVE);
  public static final Pattern FULL_ZIP = Pattern.compile("^Xentrix-full-(.+)\\.zip$", Pattern.CASE_INSENSITIVE);

  public static final Pattern ADDON_ZIP =
      Pattern.compile(
          "^Xentrix-addon-([A-Za-z][A-Za-z0-9_]{1,31})-(\\d{1,6}(?:\\.\\d{1,6}){1,3})\\.zip$",
          Pattern.CASE_INSENSITIVE);

  private final HqProperties properties;

  public HqPackageArchiveCatalog(HqProperties properties) {
    this.properties = properties;
  }

  public record ArchiveEntry(
      String kind, String versionLabel, String source, Path path, String fromHint) {}

  public Path rootDir() {
    return resolveRoot();
  }

  public List<ArchiveEntry> listDelta() {
    Map<String, ArchiveEntry> byVer = new LinkedHashMap<>();
    Path root = resolveRoot();
    Path archive = root.resolve("archive");
    if (Files.isDirectory(archive)) {
      try (DirectoryStream<Path> stream = Files.newDirectoryStream(archive, "*.zip")) {
        for (Path zip : stream) {
          Matcher m = DELTA_ZIP.matcher(zip.getFileName().toString());
          if (m.matches()) {
            String ver = m.group(1);
            byVer.put(
                ver, new ArchiveEntry("DELTA", ver, "archive-zip", zip, readFromHintFromZip(zip)));
          }
        }
      } catch (IOException ignored) {
        // katalog kosong
      }
    }
    Path staging = root.resolve("staging");
    if (Files.isDirectory(staging)) {
      try (DirectoryStream<Path> stream = Files.newDirectoryStream(staging)) {
        for (Path dir : stream) {
          if (!Files.isDirectory(dir)) {
            continue;
          }
          Path manifest = dir.resolve("manifest.json");
          if (!Files.isRegularFile(manifest)) {
            continue;
          }
          String ver = dir.getFileName().toString();
          String fromHint = readFromHint(manifest);
          // zip arsip menang atas staging
          byVer.putIfAbsent(ver, new ArchiveEntry("DELTA", ver, "staging", dir, fromHint));
        }
      } catch (IOException ignored) {
        // ignore
      }
    }
    return byVer.values().stream()
        .sorted(Comparator.comparing(ArchiveEntry::versionLabel).reversed())
        .toList();
  }

  public List<ArchiveEntry> listFull() {
    List<ArchiveEntry> out = new ArrayList<>();
    Path archive = resolveRoot().resolve("archive");
    if (!Files.isDirectory(archive)) {
      return out;
    }
    try (DirectoryStream<Path> stream = Files.newDirectoryStream(archive, "*.zip")) {
      for (Path zip : stream) {
        Matcher m = FULL_ZIP.matcher(zip.getFileName().toString());
        if (m.matches()) {
          out.add(new ArchiveEntry("FULL", m.group(1), "archive-zip", zip, null));
        }
      }
    } catch (IOException ignored) {
      // empty
    }
    out.sort(Comparator.comparing(ArchiveEntry::versionLabel).reversed());
    return out;
  }

  public record AddonEntry(String paket, String versi, Path path) {
    public String filename() {
      return "Xentrix-addon-" + paket.toLowerCase(Locale.ROOT) + "-" + versi + ".zip";
    }
  }

  /** Paket add-on {@code archive/Xentrix-addon-{nama}-{versi}.zip}, terpisah dari rantai patch. */
  public List<AddonEntry> listAddon() {
    List<AddonEntry> out = new ArrayList<>();
    Path archive = resolveRoot().resolve("archive");
    if (!Files.isDirectory(archive)) {
      return out;
    }
    try (DirectoryStream<Path> stream = Files.newDirectoryStream(archive)) {
      for (Path zip : stream) {
        Matcher m = ADDON_ZIP.matcher(zip.getFileName().toString());
        if (m.matches() && Files.isRegularFile(zip)) {
          out.add(new AddonEntry(m.group(1).toUpperCase(Locale.ROOT), m.group(2), zip));
        }
      }
    } catch (IOException ignored) {
      // katalog kosong
    }
    out.sort(
        Comparator.comparing(AddonEntry::paket)
            .thenComparing((a, b) -> HqAddonArchive.compareVersions(b.versi(), a.versi())));
    return out;
  }

  public AddonEntry findAddon(String paket, String versi) {
    return listAddon().stream()
        .filter(e -> e.paket().equals(paket) && e.versi().equals(versi))
        .findFirst()
        .orElse(null);
  }

  public ArchiveEntry findDelta(String versionLabel) {
    return listDelta().stream()
        .filter(e -> e.versionLabel().equals(versionLabel))
        .findFirst()
        .orElse(null);
  }

  public ArchiveEntry findFull(String versionLabel) {
    return listFull().stream()
        .filter(e -> e.versionLabel().equals(versionLabel))
        .findFirst()
        .orElse(null);
  }

  static String readFromHint(Path manifest) {
    try {
      return parseFromHint(Files.readString(manifest, StandardCharsets.UTF_8));
    } catch (IOException ex) {
      return null;
    }
  }

  static String readFromHintFromZip(Path zip) {
    try (ZipFile zf = new ZipFile(zip.toFile())) {
      ZipEntry entry = zf.getEntry("manifest.json");
      if (entry == null) {
        return null;
      }
      try (InputStream in = zf.getInputStream(entry)) {
        String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        return parseFromHint(text);
      }
    } catch (IOException ex) {
      return null;
    }
  }

  /** True jika {@code fromVersion} termasuk daftar izin di hint manifest. */
  public static boolean fromHintAllows(String fromHint, String fromVersion) {
    if (fromHint == null || fromVersion == null) {
      return false;
    }
    String want = fromVersion.trim();
    if (want.isEmpty()) {
      return false;
    }
    return Arrays.stream(fromHint.split(","))
        .map(String::trim)
        .filter(s -> !s.isEmpty())
        .anyMatch(want::equals);
  }

  static String parseFromHint(String text) {
    if (text == null) {
      return null;
    }
    int idx = text.indexOf("\"from\"");
    if (idx < 0) {
      return null;
    }
    int colon = text.indexOf(':', idx);
    if (colon < 0) {
      return null;
    }
    int i = colon + 1;
    while (i < text.length() && Character.isWhitespace(text.charAt(i))) {
      i++;
    }
    if (i >= text.length()) {
      return null;
    }
    if (text.charAt(i) == '[') {
      int end = text.indexOf(']', i);
      if (end < 0) {
        return null;
      }
      String inner = text.substring(i + 1, end).replace("\"", "").trim();
      return inner.isEmpty() ? null : inner;
    }
    if (text.charAt(i) == '"') {
      int end = text.indexOf('"', i + 1);
      if (end < 0) {
        return null;
      }
      String inner = text.substring(i + 1, end).trim();
      return inner.isEmpty() ? null : inner;
    }
    return null;
  }

  private Path resolveRoot() {
    Path configured = Path.of(properties.getPackageArchiveDir());
    if (configured.isAbsolute()) {
      return configured.normalize();
    }
    Path cwd = Path.of("").toAbsolutePath().normalize();
    Path[] candidates =
        new Path[] {
          cwd.resolve(configured).normalize(),
          cwd.resolve("../../releases/patches").normalize(),
          cwd.resolve("../releases/patches").normalize(),
        };
    for (Path c : candidates) {
      if (Files.isDirectory(c)) {
        return c;
      }
    }
    return cwd.resolve(configured).normalize();
  }
}
