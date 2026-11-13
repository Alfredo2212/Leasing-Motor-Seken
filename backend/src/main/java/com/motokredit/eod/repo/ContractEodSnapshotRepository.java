package com.motokredit.eod.repo;

import com.motokredit.eod.domain.ContractEodSnapshot;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContractEodSnapshotRepository extends JpaRepository<ContractEodSnapshot, Long> {

  boolean existsByBusinessDate(LocalDate businessDate);

  Optional<ContractEodSnapshot> findByLoanContractIdAndBusinessDate(
      Long loanContractId, LocalDate businessDate);
}
