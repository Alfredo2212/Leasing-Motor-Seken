package com.motokredit.laporan.inventaris.repo;

import com.motokredit.laporan.inventaris.web.dto.LaporanInventarisListRow;
import com.motokredit.pembukuan.inventaris.domain.TransaksiInventaris;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Baca-saja Laporan Inventaris. Filter {@code tanggal_set <= posisi} + jenis + user + q.
 *
 * <p>Status filter tidak di JPQL — harus as-of {@code tanggal_penyelesaian}/posisi, dihitung di
 * service setelah batch-load baris amor.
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
        t.tanggalPenyelesaian,
        t.coaPair1DebetId,
        t.coaPair1KreditId,
        t.coaPair2DebetId,
        t.coaPair2KreditId,
        t.userTransaksiId,
        u.username,
        u.fullName,
        u.homeBranch,
        t.otorisasiRequestId
      )
      FROM TransaksiInventaris t
      LEFT JOIN UserAccount u ON u.id = t.userTransaksiId
      WHERE t.jenis = :jenis
        AND t.tanggalSet <= :posisi
        AND u.homeBranch IN :creatorHomes
        AND (:userId IS NULL OR t.userTransaksiId = :userId)
        AND (
          :qBlank = true
          OR LOWER(COALESCE(t.keterangan, '')) LIKE :q
          OR LOWER(COALESCE(t.nomorInventaris, '')) LIKE :q
        )
      ORDER BY t.tanggalSet DESC, t.id DESC
      """)
  List<LaporanInventarisListRow> findList(
      @Param("posisi") LocalDate posisi,
      @Param("jenis") String jenis,
      @Param("creatorHomes") List<String> creatorHomes,
      @Param("userId") Long userId,
      @Param("qBlank") boolean qBlank,
      @Param("q") String q);
}
