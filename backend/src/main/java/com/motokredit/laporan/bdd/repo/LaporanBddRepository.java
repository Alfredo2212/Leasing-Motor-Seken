package com.motokredit.laporan.bdd.repo;

import com.motokredit.laporan.bdd.web.dto.LaporanBddListRow;
import com.motokredit.pembukuan.bdd.domain.TransaksiBdd;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Baca-saja Laporan BDD. Filter {@code tanggal_set <= posisi} + user + q (keterangan). Tanpa jenis
 * / nomor inventaris.
 *
 * <p>Status filter tidak di JPQL — harus as-of {@code tanggal_selesai}/posisi, dihitung di service
 * setelah batch-load baris amor.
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
        t.tanggalSelesai,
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
      FROM TransaksiBdd t
      LEFT JOIN UserAccount u ON u.id = t.userTransaksiId
      WHERE t.tanggalSet <= :posisi
        AND u.homeBranch IN :creatorHomes
        AND (:userId IS NULL OR t.userTransaksiId = :userId)
        AND (
          :qBlank = true
          OR LOWER(COALESCE(t.keterangan, '')) LIKE :q
        )
      ORDER BY t.tanggalSet DESC, t.id DESC
      """)
  List<LaporanBddListRow> findList(
      @Param("posisi") LocalDate posisi,
      @Param("creatorHomes") List<String> creatorHomes,
      @Param("userId") Long userId,
      @Param("qBlank") boolean qBlank,
      @Param("q") String q);
}
