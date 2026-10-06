package com.motokredit.laporan.bdd.repo;

import com.motokredit.laporan.bdd.web.dto.LaporanBddListRow;
import com.motokredit.laporan.bdd.web.dto.LaporanBddProgressRow;
import com.motokredit.pembukuan.bdd.domain.TransaksiBdd;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Baca-saja Laporan BDD. Filter tanggal_set + status + user + q (keterangan). Tanpa jenis /
 * nomor inventaris.
 */
public interface LaporanBddRepository extends JpaRepository<TransaksiBdd, Long> {

  @Query(
      """
      SELECT new com.motokredit.laporan.bdd.web.dto.LaporanBddListRow(
        t.id,
        t.tanggalSet,
        t.keterangan,
        t.nominal,
        t.jangkaWaktuBulan,
        t.amorMulai,
        t.status,
        t.coaPair1DebetId,
        t.coaPair1KreditId,
        t.coaPair2DebetId,
        t.coaPair2KreditId,
        t.userTransaksiId,
        u.username,
        u.fullName
      )
      FROM TransaksiBdd t
      LEFT JOIN UserAccount u ON u.id = t.userTransaksiId
      WHERE t.tanggalSet BETWEEN :from AND :to
        AND (:status IS NULL OR t.status = :status)
        AND (:userId IS NULL OR t.userTransaksiId = :userId)
        AND (
          :qBlank = true
          OR LOWER(COALESCE(t.keterangan, '')) LIKE :q
        )
      ORDER BY t.tanggalSet DESC, t.id DESC
      """)
  List<LaporanBddListRow> findList(
      @Param("from") LocalDate from,
      @Param("to") LocalDate to,
      @Param("status") String status,
      @Param("userId") Long userId,
      @Param("qBlank") boolean qBlank,
      @Param("q") String q);

  @Query(
      """
      SELECT new com.motokredit.laporan.bdd.web.dto.LaporanBddProgressRow(
        l.transaksiBddId,
        MIN(l.tglJatuhTempo),
        MAX(l.tglJatuhTempo),
        COALESCE(SUM(CASE WHEN l.status = 'POSTED' THEN 1L ELSE 0L END), 0L),
        COALESCE(SUM(CASE WHEN l.status = 'POSTED' THEN l.nominal ELSE 0 END), 0)
      )
      FROM TransaksiBddAmorLine l
      WHERE l.transaksiBddId IN :ids
      GROUP BY l.transaksiBddId
      """)
  List<LaporanBddProgressRow> findProgressByBddIds(@Param("ids") Collection<Long> ids);
}
