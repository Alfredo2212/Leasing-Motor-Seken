package com.motokredit.loan.repo;

import com.motokredit.loan.domain.InstallmentSchedule;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InstallmentScheduleRepository extends JpaRepository<InstallmentSchedule, Long> {

  List<InstallmentSchedule> findByLoanContractIdOrderByNoAngsuranAsc(Long loanContractId);

  List<InstallmentSchedule> findByLoanContractIdAndTglJatuhTempo(
      Long loanContractId, LocalDate tglJatuhTempo);

  boolean existsByLoanContractId(Long loanContractId);

  long countByLoanContractId(Long loanContractId);
}
