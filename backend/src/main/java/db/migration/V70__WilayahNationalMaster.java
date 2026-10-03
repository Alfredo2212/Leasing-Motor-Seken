package db.migration;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPInputStream;
import org.flywaydb.core.api.FlywayException;
import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

/**
 * Replace V10 undotted sample wilayah with full offline national master (Option A).
 *
 * <p>Source: classpath {@code wilayah/wilayah_master.csv.gz} (Phase 1 artifact).
 * Re-run outside Flyway via {@code scripts/import-wilayah.sh}.
 */
public class V70__WilayahNationalMaster extends BaseJavaMigration {

  private static final String CLASSPATH_GZ = "wilayah/wilayah_master.csv.gz";
  private static final int EXPECTED_TOTAL = 91_599;
  private static final int EXPECTED_L1 = 38;
  private static final int EXPECTED_L2 = 514;
  private static final int EXPECTED_L3 = 7_285;
  private static final int EXPECTED_L4 = 83_762;
  private static final int BATCH_SIZE = 2_000;

  @Override
  public void migrate(Context context) throws Exception {
    // Transaction dikelola Flyway — jangan commit/rollback manual di sini.
    Connection conn = context.getConnection();
    nullDebiturWilayahFks(conn);
    clearWilayah(conn);
    ensureKodeWidth(conn);
    createStaging(conn);
    loadStagingFromClasspath(conn);
    promoteStaging(conn);
    verify(conn);
    upsertAppMeta(conn);
  }

  private static void nullDebiturWilayahFks(Connection conn) throws Exception {
    try (Statement st = conn.createStatement()) {
      st.executeUpdate(
          """
          UPDATE debitur SET
            ktp_provinsi_id = NULL,
            ktp_kabkota_id = NULL,
            ktp_kecamatan_id = NULL,
            ktp_kelurahan_id = NULL,
            ktp_kode_pos = NULL,
            dom_provinsi_id = NULL,
            dom_kabkota_id = NULL,
            dom_kecamatan_id = NULL,
            dom_kelurahan_id = NULL,
            dom_kode_pos = NULL
          """);
    }
  }

  private static void clearWilayah(Connection conn) throws Exception {
    try (Statement st = conn.createStatement()) {
      // TRUNCATE ... CASCADE would wipe debitur; DELETE after nulling FKs is safe.
      st.executeUpdate("DELETE FROM wilayah");
      st.execute("ALTER SEQUENCE wilayah_id_seq RESTART WITH 1");
    }
  }

  private static void ensureKodeWidth(Connection conn) throws Exception {
    // Phase 1 max kode len = 13; VARCHAR(16) is enough. Widen only if somehow narrower.
    int len;
    try (Statement st = conn.createStatement();
        ResultSet rs =
            st.executeQuery(
                """
                SELECT character_maximum_length
                FROM information_schema.columns
                WHERE table_schema = 'public'
                  AND table_name = 'wilayah'
                  AND column_name = 'kode'
                """)) {
      if (!rs.next()) {
        throw new FlywayException("Kolom wilayah.kode tidak ditemukan");
      }
      len = rs.getInt(1);
    }
    if (len < 16) {
      try (Statement st = conn.createStatement()) {
        st.executeUpdate("ALTER TABLE wilayah ALTER COLUMN kode TYPE VARCHAR(16)");
      }
    }
  }

  private static void createStaging(Connection conn) throws Exception {
    try (Statement st = conn.createStatement()) {
      st.execute(
          """
          CREATE TEMP TABLE wilayah_stg (
            kode         VARCHAR(16)  NOT NULL,
            nama         VARCHAR(128) NOT NULL,
            level        SMALLINT     NOT NULL,
            parent_kode  VARCHAR(16),
            kode_pos     VARCHAR(10),
            aktif        BOOLEAN      NOT NULL
          ) ON COMMIT DROP
          """);
    }
  }

  private static void loadStagingFromClasspath(Connection conn) throws Exception {
    InputStream raw = V70__WilayahNationalMaster.class.getClassLoader().getResourceAsStream(CLASSPATH_GZ);
    if (raw == null) {
      throw new FlywayException(
          "Artifact tidak ditemukan di classpath: " + CLASSPATH_GZ
              + " — jalankan scripts/wilayah/transform_wilayah.py atau gunakan scripts/import-wilayah.sh");
    }

    try (InputStream gz = new GZIPInputStream(raw);
        BufferedReader reader = new BufferedReader(new InputStreamReader(gz, StandardCharsets.UTF_8));
        PreparedStatement ps =
            conn.prepareStatement(
                """
                INSERT INTO wilayah_stg (kode, nama, level, parent_kode, kode_pos, aktif)
                VALUES (?, ?, ?, ?, ?, ?)
                """)) {
      String header = reader.readLine();
      if (header == null || !header.startsWith("kode,")) {
        throw new FlywayException("Header CSV wilayah tidak valid: " + header);
      }

      String line;
      int count = 0;
      while ((line = reader.readLine()) != null) {
        if (line.isBlank()) {
          continue;
        }
        String[] cols = parseCsvLine(line);
        if (cols.length != 6) {
          throw new FlywayException(
              "Baris CSV tidak valid (kolom=" + cols.length + "): " + line.substring(0, Math.min(80, line.length())));
        }
        String kode = cols[0].trim();
        String nama = cols[1].trim();
        short level = Short.parseShort(cols[2].trim());
        String parentKode = emptyToNull(cols[3]);
        String kodePos = emptyToNull(cols[4]);
        boolean aktif = Boolean.parseBoolean(cols[5].trim());

        ps.setString(1, kode);
        ps.setString(2, nama);
        ps.setShort(3, level);
        if (parentKode == null) {
          ps.setNull(4, java.sql.Types.VARCHAR);
        } else {
          ps.setString(4, parentKode);
        }
        if (kodePos == null) {
          ps.setNull(5, java.sql.Types.VARCHAR);
        } else {
          ps.setString(5, kodePos);
        }
        ps.setBoolean(6, aktif);
        ps.addBatch();
        count++;
        if (count % BATCH_SIZE == 0) {
          ps.executeBatch();
        }
      }
      ps.executeBatch();
      if (count != EXPECTED_TOTAL) {
        throw new FlywayException(
            "Jumlah baris staging tidak sesuai: got=" + count + " expected=" + EXPECTED_TOTAL);
      }
    }
  }

  private static void promoteStaging(Connection conn) throws Exception {
    try (Statement st = conn.createStatement()) {
      st.executeUpdate(
          """
          INSERT INTO wilayah (kode, nama, level, parent_id, kode_pos, aktif)
          SELECT s.kode, s.nama, s.level, NULL, s.kode_pos, s.aktif
          FROM wilayah_stg s
          WHERE s.level = 1
          """);
      for (int level = 2; level <= 4; level++) {
        int inserted =
            st.executeUpdate(
                """
                INSERT INTO wilayah (kode, nama, level, parent_id, kode_pos, aktif)
                SELECT s.kode, s.nama, s.level, p.id, s.kode_pos, s.aktif
                FROM wilayah_stg s
                JOIN wilayah p ON p.kode = s.parent_kode
                WHERE s.level = %d
                """
                    .formatted(level));
        int expected =
            switch (level) {
              case 2 -> EXPECTED_L2;
              case 3 -> EXPECTED_L3;
              case 4 -> EXPECTED_L4;
              default -> -1;
            };
        if (inserted != expected) {
          throw new FlywayException(
              "Insert level " + level + " gagal: inserted=" + inserted + " expected=" + expected);
        }
      }
    }
  }

  private static void verify(Connection conn) throws Exception {
    try (Statement st = conn.createStatement()) {
      assertCount(st, "SELECT COUNT(*) FROM wilayah WHERE level = 1", EXPECTED_L1, "level=1");
      assertCount(st, "SELECT COUNT(*) FROM wilayah WHERE level = 2", EXPECTED_L2, "level=2");
      assertCount(st, "SELECT COUNT(*) FROM wilayah WHERE level = 3", EXPECTED_L3, "level=3");
      assertCount(st, "SELECT COUNT(*) FROM wilayah WHERE level = 4", EXPECTED_L4, "level=4");
      assertCount(st, "SELECT COUNT(*) FROM wilayah", EXPECTED_TOTAL, "total");

      assertCount(
          st,
          """
          SELECT COUNT(*) FROM wilayah w
          WHERE w.parent_id IS NOT NULL
            AND NOT EXISTS (SELECT 1 FROM wilayah p WHERE p.id = w.parent_id)
          """,
          0,
          "orphan parent_id");

      assertCount(
          st,
          "SELECT COUNT(*) FROM (SELECT kode FROM wilayah GROUP BY kode HAVING COUNT(*) > 1) d",
          0,
          "duplicate kode");

      assertCount(
          st,
          "SELECT COUNT(*) FROM wilayah WHERE level = 4 AND kode_pos IS NOT NULL AND kode_pos <> ''",
          EXPECTED_L4,
          "kelurahan with kode_pos");

      // Spot-check undotted sample is gone and dotted DKI chain exists.
      assertCount(st, "SELECT COUNT(*) FROM wilayah WHERE kode = '3171'", 0, "old undotted sample");
      assertCount(
          st,
          "SELECT COUNT(*) FROM wilayah WHERE kode = '31.71.01.1001' AND kode_pos = '10110'",
          1,
          "DKI Gambir dotted + kode_pos");
    }
  }

  private static void assertCount(Statement st, String sql, int expected, String label)
      throws Exception {
    try (ResultSet rs = st.executeQuery(sql)) {
      rs.next();
      int got = rs.getInt(1);
      if (got != expected) {
        throw new FlywayException("Verifikasi " + label + " gagal: got=" + got + " expected=" + expected);
      }
    }
  }

  private static void upsertAppMeta(Connection conn) throws Exception {
    try (Statement st = conn.createStatement()) {
      st.executeUpdate(
          """
          INSERT INTO app_meta (meta_key, meta_value)
          VALUES ('schema_wilayah_national', '2.1.3-national')
          ON CONFLICT (meta_key) DO UPDATE
          SET meta_value = EXCLUDED.meta_value,
              updated_at = NOW()
          """);
      st.executeUpdate(
          """
          INSERT INTO app_meta (meta_key, meta_value)
          VALUES ('schema_wilayah_sample', 'replaced-by-national')
          ON CONFLICT (meta_key) DO UPDATE
          SET meta_value = EXCLUDED.meta_value,
              updated_at = NOW()
          """);
    }
  }

  static String emptyToNull(String value) {
    if (value == null) {
      return null;
    }
    String trimmed = value.trim();
    return trimmed.isEmpty() ? null : trimmed;
  }

  /** Minimal RFC4180 CSV parser (handles quoted fields with commas). */
  static String[] parseCsvLine(String line) {
    List<String> fields = new ArrayList<>(6);
    StringBuilder cur = new StringBuilder();
    boolean inQuotes = false;
    for (int i = 0; i < line.length(); i++) {
      char c = line.charAt(i);
      if (inQuotes) {
        if (c == '"') {
          if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
            cur.append('"');
            i++;
          } else {
            inQuotes = false;
          }
        } else {
          cur.append(c);
        }
      } else if (c == '"') {
        inQuotes = true;
      } else if (c == ',') {
        fields.add(cur.toString());
        cur.setLength(0);
      } else {
        cur.append(c);
      }
    }
    fields.add(cur.toString());
    return fields.toArray(new String[0]);
  }
}
