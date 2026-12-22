package com.motokredit.eod.repo;

import com.motokredit.eod.domain.AutoDebetAllocation;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AutoDebetAllocationRepository extends JpaRepository<AutoDebetAllocation, Long> {

  List<AutoDebetAllocation> findByEodRunIdOrderByIdAsc(Long eodRunId);

  List<AutoDebetAllocation> findByLoanContractIdOrderByBusinessDateAscIdAsc(Long loanContractId);

  List<AutoDebetAllocation> findByLoanContractIdAndSumberAndBusinessDate(
      Long loanContractId, String sumber, java.time.LocalDate businessDate);

  @Query(
      """
      SELECT a FROM AutoDebetAllocation a
      WHERE a.loanContractId IN :loanIds
        AND a.businessDate BETWEEN :from AND :to
      ORDER BY a.businessDate ASC, a.id ASC
      """)
  List<AutoDebetAllocation> findByLoanContractIdInAndBusinessDateBetweenOrderByBusinessDateAscIdAsc(
      @Param("loanIds") Collection<Long> loanIds,
      @Param("from") LocalDate from,
      @Param("to") LocalDate to);
}
