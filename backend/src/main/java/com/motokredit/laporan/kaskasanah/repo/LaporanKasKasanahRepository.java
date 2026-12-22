package com.motokredit.laporan.kaskasanah.repo;

import com.motokredit.laporan.kaskasanah.web.dto.LaporanKasKasanahListRow;
import com.motokredit.transaksi.domain.TransaksiKasKasanah;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LaporanKasKasanahRepository extends JpaRepository<TransaksiKasKasanah, Long> {

  @Query(
      """
      SELECT new com.motokredit.laporan.kaskasanah.web.dto.LaporanKasKasanahListRow(
        t.id,
        t.kodeTransaksi,
        t.tanggalTransaksi,
        t.createdAt,
        t.jenis,
        t.txnCode,
        t.nominal,
        t.keterangan,
        t.status,
        u.homeBranch,
        t.userTransaksiId,
        u.username,
        u.fullName,
        t.otorisasiRequestId
      )
      FROM TransaksiKasKasanah t
      LEFT JOIN UserAccount u ON u.id = t.userTransaksiId
      WHERE t.tanggalTransaksi >= :from
        AND t.tanggalTransaksi <= :to
        AND t.status IN :statuses
        AND u.homeBranch IN :creatorHomes
      ORDER BY t.tanggalTransaksi DESC, t.createdAt DESC, t.id DESC
      """)
  List<LaporanKasKasanahListRow> findList(
      @Param("from") LocalDate from,
      @Param("to") LocalDate to,
      @Param("statuses") List<String> statuses,
      @Param("creatorHomes") List<String> creatorHomes);
}
