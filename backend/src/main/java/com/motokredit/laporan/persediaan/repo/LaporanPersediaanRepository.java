package com.motokredit.laporan.persediaan.repo;

import com.motokredit.laporan.persediaan.web.dto.LaporanPersediaanListRow;
import com.motokredit.pembukuan.persediaan.domain.TransaksiPersediaan;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LaporanPersediaanRepository extends JpaRepository<TransaksiPersediaan, Long> {

  @Query(
      """
      SELECT new com.motokredit.laporan.persediaan.web.dto.LaporanPersediaanListRow(
        t.id,
        t.jenis,
        t.status,
        t.harga,
        t.tanggalSet,
        t.jenisKendaraan,
        t.merk,
        t.tipe,
        t.nomorPolisi,
        t.nama,
        t.kuantitas,
        t.coaDebetId,
        t.coaKreditId,
        t.userTransaksiId,
        u.username,
        u.fullName,
        u.homeBranch
      )
      FROM TransaksiPersediaan t
      LEFT JOIN UserAccount u ON u.id = t.userTransaksiId
      WHERE t.jenis = :jenis
        AND u.homeBranch IN :creatorHomes
        AND (:statusFilter IS NULL OR t.status = :statusFilter)
      ORDER BY t.id DESC
      """)
  List<LaporanPersediaanListRow> findList(
      @Param("jenis") String jenis,
      @Param("creatorHomes") List<String> creatorHomes,
      @Param("statusFilter") String statusFilter);
}