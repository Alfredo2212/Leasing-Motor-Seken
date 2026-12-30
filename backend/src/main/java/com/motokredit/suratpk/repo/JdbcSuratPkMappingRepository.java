package com.motokredit.suratpk.repo;

import com.motokredit.suratpk.model.SuratPkMappingTersimpan;
import com.motokredit.suratpk.model.SuratPkMappingTersimpan.Baris;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcSuratPkMappingRepository implements SuratPkMappingRepository {

  private final JdbcTemplate jdbc;

  public JdbcSuratPkMappingRepository(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public SuratPkMappingTersimpan baca() {
    // Versi dibaca lebih dulu: bila ada simpanan di antaranya, versi lama akan ditolak nanti.
    List<SuratPkMappingTersimpan> header =
        jdbc.query(
            "SELECT versi, updated_by_user_id, updated_at FROM surat_pk_mapping_versi WHERE id = 1",
            (rs, i) -> {
              long user = rs.getLong(2);
              Long penyimpan = rs.wasNull() ? null : user;
              return new SuratPkMappingTersimpan(
                  rs.getLong(1), penyimpan, rs.getTimestamp(3).toInstant(), List.of());
            });
    if (header.isEmpty()) {
      return SuratPkMappingTersimpan.KOSONG;
    }
    SuratPkMappingTersimpan h = header.get(0);
    List<Baris> baris =
        jdbc.query(
            "SELECT kode, sumber, konstanta FROM surat_pk_mapping ORDER BY kode",
            (rs, i) -> new Baris(rs.getString(1), rs.getString(2), rs.getString(3)));
    return new SuratPkMappingTersimpan(h.versi(), h.penyimpanId(), h.disimpanPada(), baris);
  }

  @Override
  public boolean simpan(SuratPkMappingTersimpan d, long versiLama) {
    Timestamp waktu = Timestamp.from(d.disimpanPada());
    int jumlah =
        versiLama == 0
            ? jdbc.update(
                """
                INSERT INTO surat_pk_mapping_versi (id, versi, updated_by_user_id, updated_at)
                VALUES (1, 1, ?, ?)
                ON CONFLICT (id) DO NOTHING
                """,
                new Object[] {d.penyimpanId(), waktu},
                new int[] {Types.BIGINT, Types.TIMESTAMP})
            : jdbc.update(
                """
                UPDATE surat_pk_mapping_versi
                   SET versi = versi + 1, updated_by_user_id = ?, updated_at = ?
                 WHERE id = 1 AND versi = ?
                """,
                new Object[] {d.penyimpanId(), waktu, versiLama},
                new int[] {Types.BIGINT, Types.TIMESTAMP, Types.BIGINT});
    if (jumlah == 0) {
      return false;
    }
    jdbc.update("DELETE FROM surat_pk_mapping");
    List<Object[]> isi =
        d.baris().stream().map(b -> new Object[] {b.kode(), b.sumber(), b.konstanta()}).toList();
    if (!isi.isEmpty()) {
      jdbc.batchUpdate(
          "INSERT INTO surat_pk_mapping (kode, sumber, konstanta) VALUES (?, ?, ?)",
          isi,
          new int[] {Types.VARCHAR, Types.VARCHAR, Types.VARCHAR});
    }
    return true;
  }
}
