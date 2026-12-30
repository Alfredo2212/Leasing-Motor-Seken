package com.motokredit.license;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.motokredit.license.service.FactoryWipeService;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Tes daftar CLEAR/PRESERVE tanpa Mockito (JDK agent-safe). PHASE 18.3. */
class FactoryWipeClearTablesTest {

  private static final Path MIGRATIONS = Path.of("src/main/resources/db/migration");
  private static final Pattern VERSION = Pattern.compile("^V(\\d+)__.*\\.sql$");
  private static final Pattern CREATE =
      Pattern.compile("^create\\s+table\\s+(?:if\\s+not\\s+exists\\s+)?(\\w+)");
  private static final Pattern ALTER =
      Pattern.compile("^alter\\s+table\\s+(?:if\\s+exists\\s+)?(?:only\\s+)?(\\w+)");
  private static final Pattern DROP =
      Pattern.compile("^drop\\s+table\\s+(?:if\\s+exists\\s+)?(\\w+)");
  private static final Pattern RENAME = Pattern.compile("\\brename\\s+to\\s+(\\w+)");
  private static final Pattern REFERENCES = Pattern.compile("\\breferences\\s+(\\w+)");

  @Test
  void clearTablesDoNotIncludePreservedCabangRakCatalogs() {
    Set<String> clear = new HashSet<>(FactoryWipeService.CLEAR_TABLES);
    for (String preserved : FactoryWipeService.PRESERVE_CABANG_RAK_TABLES) {
      assertFalse(clear.contains(preserved), () -> "jangan truncate " + preserved);
    }
    assertFalse(clear.contains("users"));
    assertFalse(clear.contains("license_state"));
    assertFalse(clear.contains("chart_of_accounts"));
    assertTrue(clear.contains("journal_entries"));
    assertTrue(clear.contains("transaksi_persediaan"));
    assertTrue(clear.contains("transaksi_persediaan_foto"));
    // FK ke debitur / otorisasi_requests — wajib ikut TRUNCATE (unlock CORE 500 jika absen)
    assertTrue(clear.contains("denah_lokasi_titik"));
    assertTrue(clear.contains("otorisasi_edge_sync"));
  }

  /**
   * PostgreSQL menolak TRUNCATE bila ada tabel lain yang mereferensi tabel itu dan tidak ikut
   * di-truncate, walau kosong. Relasi dibaca dari migrasi agar tabel baru yang terlupa ketahuan di
   * sini, bukan saat aktivasi lisensi CORE.
   */
  @Test
  void semuaTabelYangMereferensiTabelTerhapusIkutDihapus() throws IOException {
    Set<String> clear = new HashSet<>(FactoryWipeService.CLEAR_TABLES);
    Map<String, Set<String>> references = referencesFromMigrations();
    // Pastikan pembacaan migrasi tidak diam-diam kosong.
    assertTrue(references.getOrDefault("journal_lines", Set.of()).contains("journal_entries"));
    assertTrue(references.getOrDefault("transaksi_deposits", Set.of()).contains("loan_contracts"));

    Set<String> terlewat = new TreeSet<>();
    references.forEach(
        (table, targets) -> {
          if (!clear.contains(table)) {
            targets.stream()
                .filter(clear::contains)
                .forEach(target -> terlewat.add(table + " -> " + target));
          }
        });
    assertTrue(terlewat.isEmpty(), () -> "belum masuk CLEAR_TABLES: " + terlewat);
  }

  /** Jurnal dikosongkan, jadi stok pecahan harus ikut agar tetap sama dengan saldo GL. */
  @Test
  void stokPecahanKasKasanahIkutDihapusTetapiDaftarPecahanTetap() {
    assertTrue(FactoryWipeService.CLEAR_TABLES.contains("kas_kasanah_denominasi_stok"));
    assertTrue(FactoryWipeService.CLEAR_TABLES.contains("kas_kasanah_denominasi_eod_snapshots"));
    assertFalse(FactoryWipeService.CLEAR_TABLES.contains("kas_kasanah_denominasi"));
  }

  /** ID diulang dari 1 setelah wipe, jadi data Surat PK tidak boleh tertinggal. */
  @Test
  void dataSuratPkIkutDihapus() throws IOException {
    assertTrue(FactoryWipeService.CLEAR_TABLES.contains("surat_pk"));
    assertTrue(FactoryWipeService.CLEAR_TABLES.contains("surat_pk_nilai"));
    assertTrue(FactoryWipeService.CLEAR_TABLES.contains("surat_pk_mapping"));
    assertTrue(FactoryWipeService.CLEAR_TABLES.contains("surat_pk_mapping_versi"));
    Map<String, Set<String>> references = referencesFromMigrations();
    assertTrue(references.get("surat_pk").contains("loan_contracts"));
    assertTrue(FactoryWipeService.CLEAR_TABLES.contains("surat_pk_unduhan"));
    assertTrue(references.get("surat_pk_unduhan").contains("loan_contracts"));
    assertTrue(references.get("surat_pk_nilai").contains("surat_pk"));
  }

  @Test
  void aktivasiDanPaketAddonDipertahankan() throws IOException {
    Map<String, Set<String>> references = referencesFromMigrations();
    for (String table : List.of("license_module_redeems")) {
      assertFalse(FactoryWipeService.CLEAR_TABLES.contains(table), table);
      assertTrue(references.getOrDefault(table, Set.of()).isEmpty(), table);
    }
    for (String table : List.of("addon_paket", "addon_fitur", "addon_berkas")) {
      assertFalse(FactoryWipeService.CLEAR_TABLES.contains(table), table);
      assertTrue(Set.of("addon_paket").containsAll(references.getOrDefault(table, Set.of())), table);
    }
    assertTrue(references.get("addon_berkas").contains("addon_paket"));
  }

  private static Map<String, Set<String>> referencesFromMigrations() throws IOException {
    List<Path> files;
    try (Stream<Path> stream = Files.list(MIGRATIONS)) {
      files =
          stream
              .filter(p -> VERSION.matcher(p.getFileName().toString()).matches())
              .sorted(Comparator.comparingInt(FactoryWipeClearTablesTest::version))
              .toList();
    }
    Map<String, Set<String>> references = new TreeMap<>();
    for (Path file : files) {
      String sql =
          Files.readString(file, StandardCharsets.UTF_8)
              .replaceAll("--[^\\r\\n]*", " ")
              .toLowerCase(Locale.ROOT);
      for (String raw : sql.split(";")) {
        apply(raw.strip(), references);
      }
    }
    return references;
  }

  private static void apply(String statement, Map<String, Set<String>> references) {
    Matcher drop = DROP.matcher(statement);
    if (drop.find()) {
      references.remove(drop.group(1));
      return;
    }
    Matcher create = CREATE.matcher(statement);
    Matcher alter = ALTER.matcher(statement);
    String table;
    if (create.find()) {
      table = create.group(1);
    } else if (alter.find()) {
      table = alter.group(1);
      Matcher rename = RENAME.matcher(statement);
      if (rename.find()) {
        rename(table, rename.group(1), references);
        return;
      }
    } else {
      return;
    }
    Matcher target = REFERENCES.matcher(statement);
    while (target.find()) {
      references.computeIfAbsent(table, k -> new TreeSet<>()).add(target.group(1));
    }
  }

  private static void rename(String from, String to, Map<String, Set<String>> references) {
    Set<String> own = references.remove(from);
    if (own != null) {
      references.put(to, own);
    }
    for (Set<String> targets : references.values()) {
      if (targets.remove(from)) {
        targets.add(to);
      }
    }
  }

  private static int version(Path file) {
    Matcher m = VERSION.matcher(file.getFileName().toString());
    if (!m.matches()) {
      throw new IllegalArgumentException("Nama migrasi tidak dikenal: " + file);
    }
    return Integer.parseInt(m.group(1));
  }
}
