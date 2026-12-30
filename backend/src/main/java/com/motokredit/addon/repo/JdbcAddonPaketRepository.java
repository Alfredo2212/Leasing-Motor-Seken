package com.motokredit.addon.repo;

import com.motokredit.addon.paket.AddonArsip;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcAddonPaketRepository implements AddonPaketRepository {

  private final JdbcTemplate jdbc;

  public JdbcAddonPaketRepository(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public void kunci() {
    jdbc.execute("LOCK TABLE addon_paket IN EXCLUSIVE MODE");
  }

  @Override
  public List<Terpasang> semua() {
    List<Terpasang> paket =
        jdbc.query(
            """
            SELECT nama, versi, manifest, tanda_tangan, dipasang_pada, dipasang_oleh
              FROM addon_paket ORDER BY nama
            """,
            (rs, i) ->
                new Terpasang(
                    rs.getString(1),
                    rs.getString(2),
                    rs.getBytes(3),
                    rs.getBytes(4),
                    rs.getTimestamp(5).toInstant(),
                    rs.getString(6),
                    new ArrayList<>(),
                    new HashMap<>()));
    if (paket.isEmpty()) {
      return paket;
    }
    Map<String, Terpasang> perNama = new HashMap<>();
    paket.forEach(p -> perNama.put(p.nama(), p));
    jdbc.query(
        "SELECT paket, fitur FROM addon_fitur ORDER BY fitur",
        rs -> {
          Terpasang p = perNama.get(rs.getString(1));
          if (p != null) {
            p.fitur().add(rs.getString(2));
          }
        });
    jdbc.query(
        "SELECT paket, path, encode(sha256(isi), 'hex') FROM addon_berkas",
        rs -> {
          Terpasang p = perNama.get(rs.getString(1));
          if (p != null) {
            p.hashBerkas().put(rs.getString(2), rs.getString(3));
          }
        });
    return paket;
  }

  @Override
  public Map<String, byte[]> berkas(String paket, String fitur) {
    Map<String, byte[]> hasil = new HashMap<>();
    jdbc.query(
        "SELECT path, isi FROM addon_berkas WHERE paket = ? AND fitur = ?",
        rs -> {
          hasil.put(rs.getString(1), rs.getBytes(2));
        },
        paket,
        fitur);
    return hasil;
  }

  @Override
  public void simpan(Baru b) {
    jdbc.update("DELETE FROM addon_paket WHERE nama = ?", b.nama());
    jdbc.update(
        """
        INSERT INTO addon_paket
          (nama, versi, min_xentrix, manifest, tanda_tangan, dipasang_pada, dipasang_oleh)
        VALUES (?, ?, ?, ?, ?, ?, ?)
        """,
        b.nama(),
        b.versi(),
        b.minXentrix(),
        b.manifest(),
        b.tandaTangan(),
        Timestamp.from(b.dipasangPada()),
        b.dipasangOleh());
    b.berkasPerFitur()
        .forEach(
            (fitur, berkas) -> {
              jdbc.update("INSERT INTO addon_fitur (fitur, paket) VALUES (?, ?)", fitur, b.nama());
              berkas.forEach(
                  (path, isi) ->
                      jdbc.update(
                          """
                          INSERT INTO addon_berkas (paket, path, fitur, sha256, isi)
                          VALUES (?, ?, ?, ?, ?)
                          """,
                          b.nama(),
                          path,
                          fitur,
                          AddonArsip.sha256(isi),
                          isi));
            });
  }
}
