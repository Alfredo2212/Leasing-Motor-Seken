package com.motokredit.laporan.inventaris.repo;

import com.motokredit.laporan.inventaris.web.dto.LaporanInventarisListRow;
import com.motokredit.laporan.inventaris.web.dto.LaporanInventarisProgressRow;
import com.motokredit.pembukuan.inventaris.domain.TransaksiInventaris;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Baca-saja Laporan Inventaris. Filter tanggal_set + jenis + status + user + q (keterangan /
 * nomor inventaris).
 */
public interface LaporanInventarisRepository extends JpaRepository<TransaksiInventaris, Long> {

  @Query(
      """
      SELECT new com.motokredit.laporan.inventaris.web.dto.LaporanInventarisListRow(
        t.id,
        t.nomorInventaris,
        t.jenis,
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
      FROM TransaksiInventaris t
      LEFT JOIN UserAccount u ON u.id = t.userTransaksiId
      WHERE t.jenis = :jenis
        AND t.tanggalSet BETWEEN :from AND :to
        AND (:status IS NULL OR t.status = :status)
        AND (:userId IS NULL OR t.userTransaksiId = :userId)
        AND (
          :qBlank = true
          OR LOWER(COALESCE(t.keterangan, '')) LIKE :q
          OR LOWER(COALESCE(t.nomorInventaris, '')) LIKE :q
        )
      ORDER BY t.tanggalSet DESC, t.id DESC
      """)
  List<LaporanInventarisListRow> findList(
      @Param("from") LocalDate from,
      @Param("to") LocalDate to,
      @Param("jenis") String jenis,
      @Param("status") String status,
      @Param("userId") Long userId,
      @Param("qBlank") boolean qBlank,
      @Param("q") String q);

  @Query(
      """
      SELECT new com.motokredit.laporan.inventaris.web.dto.LaporanInventarisProgressRow(
        l.transaksiInventarisId,
        MIN(l.tglJatuhTempo),
        MAX(l.tglJatuhTempo),
        COALESCE(SUM(CASE WHEN l.status = 'POSTED' THEN 1L ELSE 0L END), 0L),
        COALESCE(SUM(CASE WHEN l.status = 'POSTED' THEN l.nominal ELSE 0 END), 0)
      )
      FROM TransaksiInventarisAmorLine l
      WHERE l.transaksiInventarisId IN :ids
      GROUP BY l.transaksiInventarisId
      """)
  List<LaporanInventarisProgressRow> findProgressByInventarisIds(
      @Param("ids") Collection<Long> ids);
}
