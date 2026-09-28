package com.motokredit.loan.repo;

import com.motokredit.loan.domain.LoanFeeAmortState;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LoanFeeAmortStateRepository extends JpaRepository<LoanFeeAmortState, Long> {

  List<LoanFeeAmortState> findByLoanContractIdOrderByIdAsc(Long loanContractId);

  List<LoanFeeAmortState> findByLoanContractIdAndSisaBelumDiamorGreaterThanOrderByIdAsc(
      Long loanContractId, java.math.BigDecimal sisa);

  boolean existsByLoanContractBiayaId(Long loanContractBiayaId);
}
