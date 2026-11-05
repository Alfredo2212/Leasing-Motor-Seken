package com.motokredit.agunan.repo;

import com.motokredit.agunan.domain.Agunan;
import com.motokredit.agunan.web.dto.AgunanGandaMatchResponse;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AgunanRepository extends JpaRepository<Agunan, Long> {

  List<Agunan> findAllByOrderByCreatedAtDesc();

  List<Agunan> findByLoanContractIdOrderByCreatedAtDesc(Long loanContractId);

  /** Σ taksasi hanya agunan COMPLETE (draft tidak ikut LTV / PPKA). */
  @Query("""
      SELECT COALESCE(SUM(a.nilaiTaksasi), 0)
      FROM Agunan a
      WHERE a.loanContractId = :loanId
        AND a.status = 'COMPLETE'
        AND a.nilaiTaksasi IS NOT NULL
      """)
  BigDecimal sumNilaiTaksasiByLoan(@Param("loanId") Long loanId);

  /** Jumlah agunan COMPLETE linked dengan nilai_taksasi terisi. */
  @Query("""
      SELECT COUNT(a)
      FROM Agunan a
      WHERE a.loanContractId = :loanId
        AND a.status = 'COMPLETE'
        AND a.nilaiTaksasi IS NOT NULL
      """)
  long countWithValidTaksasi(@Param("loanId") Long loanId);

  long countByLoanContractId(Long loanContractId);

  /**
   * Agunan lain dengan nomor rangka, mesin, dan BPKB sama (trim, tanpa membedakan huruf besar)
   * pada kredit ACTIVE. {@code excludeId} null tidak mengecualikan baris mana pun.
   */
  @Query("""
      SELECT new com.motokredit.agunan.web.dto.AgunanGandaMatchResponse(
        a.nomorRangka,
        a.nomorMesin,
        a.bpkbNomor,
        l.noReferensiInternal,
        l.nomorKontrak,
        d.namaLengkap)
      FROM Agunan a
      JOIN LoanContract l ON l.id = a.loanContractId
      LEFT JOIN Debitur d ON d.id = l.debtorId
      WHERE l.status = :activeStatus
        AND a.nomorRangka IS NOT NULL
        AND a.nomorMesin IS NOT NULL
        AND a.bpkbNomor IS NOT NULL
        AND TRIM(a.nomorRangka) <> ''
        AND TRIM(a.nomorMesin) <> ''
        AND TRIM(a.bpkbNomor) <> ''
        AND LOWER(TRIM(a.nomorRangka)) = LOWER(:nomorRangka)
        AND LOWER(TRIM(a.nomorMesin)) = LOWER(:nomorMesin)
        AND LOWER(TRIM(a.bpkbNomor)) = LOWER(:bpkbNomor)
        AND (:excludeId IS NULL OR a.id <> :excludeId)
      ORDER BY a.id ASC
      """)
  List<AgunanGandaMatchResponse> findGandaPadaKreditAktif(
      @Param("nomorRangka") String nomorRangka,
      @Param("nomorMesin") String nomorMesin,
      @Param("bpkbNomor") String bpkbNomor,
      @Param("excludeId") Long excludeId,
      @Param("activeStatus") String activeStatus);
}
