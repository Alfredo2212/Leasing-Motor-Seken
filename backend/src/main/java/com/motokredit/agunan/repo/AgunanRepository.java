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

  @Query("""
      SELECT COALESCE(SUM(a.nilaiTaksasi), 0)
      FROM Agunan a
      WHERE a.loanContractId = :loanId
        AND a.nilaiTaksasi IS NOT NULL
      """)
  BigDecimal sumNilaiTaksasiByLoan(@Param("loanId") Long loanId);

  long countByLoanContractId(Long loanContractId);
}
