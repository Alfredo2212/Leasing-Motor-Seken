package com.motokredit.laporan.agunan.repo;

import com.motokredit.agunan.domain.Agunan;
import com.motokredit.laporan.agunan.web.dto.LaporanAgunanListItemResponse;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LaporanAgunanRepository extends JpaRepository<Agunan, Long> {

  /**
   * Console: hanya agunan status COMPLETE. LEFT JOIN kredit/debitur agar COMPLETE tanpa loan
   * tetap ikut (norek/CIF/nama null).
   *
   * <p>{@code q} mencari nopol / norek / CIF / nama / merk / tipe / rangka / mesin.
   */
  @Query(
      """
      SELECT new com.motokredit.laporan.agunan.web.dto.LaporanAgunanListItemResponse(
        a.id,
        a.nomorPolisi,
        a.merk,
        a.tipe,
        l.nomorRekeningKredit,
        l.nomorKontrak,
        d.cif,
        d.namaLengkap,
        a.nilaiTaksasi,
        COALESCE(
          (SELECT COUNT(f.id) FROM AgunanFoto f WHERE f.agunanId = a.id),
          0),
        l.kodeCabang
      )
      FROM Agunan a
      LEFT JOIN LoanContract l ON l.id = a.loanContractId
      LEFT JOIN Debitur d ON d.id = l.debtorId
      WHERE a.status = 'COMPLETE'
        AND (
          :qBlank = true
          OR LOWER(COALESCE(a.nomorPolisi, '')) LIKE :q
          OR LOWER(COALESCE(l.nomorRekeningKredit, '')) LIKE :q
          OR LOWER(COALESCE(d.cif, '')) LIKE :q
          OR LOWER(COALESCE(d.namaLengkap, '')) LIKE :q
          OR LOWER(COALESCE(a.merk, '')) LIKE :q
          OR LOWER(COALESCE(a.tipe, '')) LIKE :q
          OR LOWER(COALESCE(a.nomorRangka, '')) LIKE :q
          OR LOWER(COALESCE(a.nomorMesin, '')) LIKE :q
        )
        AND (
          :cabangBlank = true
          OR (
            l.id IS NOT NULL
            AND COALESCE(l.kodeCabang, '') IN :cabangs
          )
        )
      ORDER BY COALESCE(a.nomorPolisi, ''), a.id
      """)
  List<LaporanAgunanListItemResponse> findAgunanList(
      @Param("qBlank") boolean qBlank,
      @Param("q") String q,
      @Param("cabangBlank") boolean cabangBlank,
      @Param("cabangs") java.util.Collection<String> cabangs);
}
