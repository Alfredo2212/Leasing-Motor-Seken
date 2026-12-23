package com.motokredit.eod.repo;

import com.motokredit.eod.domain.LoanFeeAmortStep;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LoanFeeAmortStepRepository extends JpaRepository<LoanFeeAmortStep, Long> {

  List<LoanFeeAmortStep> findByLoanContractIdAndBusinessDateAndJenisOrderByIdAsc(
      Long loanContractId, LocalDate businessDate, String jenis);

  List<LoanFeeAmortStep> findByEarlyPayoffIdOrderByIdAsc(Long earlyPayoffId);

  List<LoanFeeAmortStep> findByLoanContractIdOrderByIdAsc(Long loanContractId);
}
