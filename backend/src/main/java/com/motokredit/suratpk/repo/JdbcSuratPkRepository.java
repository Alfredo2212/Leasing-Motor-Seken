package com.motokredit.suratpk.repo;

import com.motokredit.suratpk.model.SuratPkTersimpan;
import com.motokredit.suratpk.model.SuratPkTersimpan.Nilai;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class JdbcSuratPkRepository implements SuratPkRepository {

  private static final int[] TIPE_NILAI = {
    Types.BIGINT, Types.BIGINT, Types.VARCHAR, Types.VARCHAR, Types.VARCHAR
  };

  private final JdbcTemplate jdbc;

  public JdbcSuratPkRepository(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public Optional<SuratPkTersimpan> cari(long kreditId) {
    // Header dibaca lebih dulu: bila ada simpanan di antaranya, versi lama akan ditolak nanti.
    List<SuratPkTersimpan> header =
        jdbc.query(
            """
            SELECT debtor_id, agunan_id, nasabah_diganti, versi, updated_by_user_id, updated_at
              FROM surat_pk WHERE loan_contract_id = ?
            """,
            (rs, i) ->
                new SuratPkTersimpan(
                    kreditId,
                    rs.getLong(1),
                    longAtauNull(rs, 2),
                    rs.getBoolean(3),
                    rs.getLong(4),
                    longAtauNull(rs, 5),
                    rs.getTimestamp(6).toInstant(),
                    List.of()),
            kreditId);
    if (header.isEmpty()) {
      return Optional.empty();
    }
    SuratPkTersimpan h = header.get(0);
    List<Nilai> nilai =
        jdbc.query(
            """
            SELECT agunan_id, kode_field, nilai, nilai_asli
              FROM surat_pk_nilai WHERE loan_contract_id = ? ORDER BY id
            """,
            (rs, i) ->
                new Nilai(longAtauNull(rs, 1), rs.getString(2), rs.getString(3), rs.getString(4)),
            kreditId);
    return Optional.of(
        new SuratPkTersimpan(
            kreditId,
            h.nasabahId(),
            h.agunanId(),
            h.nasabahDiganti(),
            h.versi(),
            h.penyimpanId(),
            h.disimpanPada(),
            nilai));
  }

  @Override
  public boolean simpan(SuratPkTersimpan d, long versiLama) {
    Timestamp waktu = Timestamp.from(d.disimpanPada());
    int baris;
    if (versiLama == 0) {
      baris =
          jdbc.update(
              """
              INSERT INTO surat_pk
                (loan_contract_id, debtor_id, agunan_id, nasabah_diganti, versi,
                 updated_by_user_id, updated_at)
              VALUES (?, ?, ?, ?, 1, ?, ?)
              ON CONFLICT (loan_contract_id) DO NOTHING
              """,
              new Object[] {
                d.kreditId(), d.nasabahId(), d.agunanId(), d.nasabahDiganti(),
                d.penyimpanId(), waktu
              },
              new int[] {
                Types.BIGINT, Types.BIGINT, Types.BIGINT, Types.BOOLEAN, Types.BIGINT,
                Types.TIMESTAMP
              });
    } else {
      baris =
          jdbc.update(
              """
              UPDATE surat_pk
                 SET debtor_id = ?, agunan_id = ?, nasabah_diganti = ?, versi = versi + 1,
                     updated_by_user_id = ?, updated_at = ?
               WHERE loan_contract_id = ? AND versi = ?
              """,
              new Object[] {
                d.nasabahId(), d.agunanId(), d.nasabahDiganti(), d.penyimpanId(), waktu,
                d.kreditId(), versiLama
              },
              new int[] {
                Types.BIGINT, Types.BIGINT, Types.BOOLEAN, Types.BIGINT, Types.TIMESTAMP,
                Types.BIGINT, Types.BIGINT
              });
    }
    if (baris == 0) {
      return false;
    }
    jdbc.update("DELETE FROM surat_pk_nilai WHERE loan_contract_id = ?", d.kreditId());
    List<Object[]> isi =
        d.nilai().stream()
            .map(n -> new Object[] {d.kreditId(), n.agunanId(), n.kode(), n.nilai(), n.nilaiAsli()})
            .toList();
    if (!isi.isEmpty()) {
      jdbc.batchUpdate(
          """
          INSERT INTO surat_pk_nilai (loan_contract_id, agunan_id, kode_field, nilai, nilai_asli)
          VALUES (?, ?, ?, ?, ?)
          """,
          isi,
          TIPE_NILAI);
    }
    return true;
  }

  @Override
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void buangNilaiNasabah(
      long kreditId, long versiLama, long nasabahBaru, Collection<String> kode) {
    int baris =
        jdbc.update(
            """
            UPDATE surat_pk SET debtor_id = ?, nasabah_diganti = TRUE, versi = versi + 1
             WHERE loan_contract_id = ? AND versi = ?
            """,
            nasabahBaru,
            kreditId,
            versiLama);
    if (baris == 0) {
      return;
    }
    jdbc.batchUpdate(
        "DELETE FROM surat_pk_nilai WHERE loan_contract_id = ? AND kode_field = ?",
        kode.stream().map(k -> new Object[] {kreditId, k}).toList());
  }

  private static Long longAtauNull(ResultSet rs, int kolom) throws SQLException {
    long v = rs.getLong(kolom);
    return rs.wasNull() ? null : v;
  }
}
