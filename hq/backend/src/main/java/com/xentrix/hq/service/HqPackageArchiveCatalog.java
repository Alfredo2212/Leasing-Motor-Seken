package com.xentrix.hq.service;

import com.xentrix.hq.config.HqProperties;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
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
            byVer.put(ver, new ArchiveEntry("DELTA", ver, "archive-zip", zip, null));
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
      String text = Files.readString(manifest, StandardCharsets.UTF_8);
      // sangat sederhana: cari "from": ["x"]
      int idx = text.indexOf("\"from\"");
      if (idx < 0) {
        return null;
      }
      int bracket = text.indexOf('[', idx);
      int end = text.indexOf(']', bracket);
      if (bracket < 0 || end < 0) {
        return null;
      }
      String inner = text.substring(bracket + 1, end).replace("\"", "").trim();
      return inner.isEmpty() ? null : inner;
    } catch (IOException ex) {
      return null;
    }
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
