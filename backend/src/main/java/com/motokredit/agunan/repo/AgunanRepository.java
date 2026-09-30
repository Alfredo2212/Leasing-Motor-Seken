package com.motokredit.agunan.repo;

import com.motokredit.agunan.domain.Agunan;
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
}
