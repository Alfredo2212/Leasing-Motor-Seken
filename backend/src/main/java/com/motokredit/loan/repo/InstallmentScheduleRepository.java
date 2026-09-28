package com.motokredit.loan.repo;

import com.motokredit.loan.domain.InstallmentSchedule;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InstallmentScheduleRepository extends JpaRepository<InstallmentSchedule, Long> {

  List<InstallmentSchedule> findByLoanContractIdOrderByNoAngsuranAsc(Long loanContractId);

  boolean existsByLoanContractId(Long loanContractId);

  long countByLoanContractId(Long loanContractId);
}
