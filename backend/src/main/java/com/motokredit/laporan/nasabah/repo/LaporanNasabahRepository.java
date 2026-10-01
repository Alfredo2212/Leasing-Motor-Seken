package com.motokredit.laporan.nasabah.repo;

import com.motokredit.debitur.domain.Debitur;
import com.motokredit.laporan.nasabah.web.dto.LaporanNasabahListItemResponse;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LaporanNasabahRepository extends JpaRepository<Debitur, Long> {

  /**
   * Console Layer 1: debitur status COMPLETE only (aktif=false tetap ikut).
   *
   * <p>jumlahRekening / outstandingTotal hanya menghitung kontrak status ≠ draftStatus
   * (biasanya {@code DRAFT_INPUT}).
   */
  @Query(
      """
      SELECT new com.motokredit.laporan.nasabah.web.dto.LaporanNasabahListItemResponse(
        d.id,
        d.cif,
        d.nik,
        d.namaLengkap,
        d.nomorHandphone,
        d.aktif,
        COALESCE(
          (SELECT COUNT(l.id) FROM LoanContract l
           WHERE l.debtorId = d.id AND l.status <> :draftStatus),
          0),
        COALESCE(
          (SELECT SUM(b.saldoBerjalan) FROM LoanContract l
           JOIN ContractBalance b ON b.loanContractId = l.id
           WHERE l.debtorId = d.id AND l.status <> :draftStatus),
          0)
      )
      FROM Debitur d
      WHERE d.status = 'COMPLETE'
        AND (:aktif IS NULL OR d.aktif = :aktif)
        AND (
          :qBlank = true
          OR LOWER(COALESCE(d.cif, '')) LIKE :q
          OR LOWER(COALESCE(d.nik, '')) LIKE :q
          OR LOWER(COALESCE(d.namaLengkap, '')) LIKE :q
          OR LOWER(COALESCE(d.nomorHandphone, '')) LIKE :q
        )
        AND (
          :hasRekening IS NULL
          OR (
            :hasRekening = true
            AND EXISTS (
              SELECT 1 FROM LoanContract lx
              WHERE lx.debtorId = d.id AND lx.status <> :draftStatus
            )
          )
          OR (
            :hasRekening = false
            AND NOT EXISTS (
              SELECT 1 FROM LoanContract ly
              WHERE ly.debtorId = d.id AND ly.status <> :draftStatus
            )
          )
        )
      ORDER BY d.namaLengkap ASC, d.cif ASC
      """)
  List<LaporanNasabahListItemResponse> findNasabahList(
      @Param("draftStatus") String draftStatus,
      @Param("qBlank") boolean qBlank,
      @Param("q") String q,
      @Param("aktif") Boolean aktif,
      @Param("hasRekening") Boolean hasRekening);
}
