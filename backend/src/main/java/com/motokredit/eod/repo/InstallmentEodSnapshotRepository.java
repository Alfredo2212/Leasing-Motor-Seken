package com.motokredit.eod.repo;

import com.motokredit.eod.domain.InstallmentEodSnapshot;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InstallmentEodSnapshotRepository
    extends JpaRepository<InstallmentEodSnapshot, Long> {

  boolean existsByBusinessDate(LocalDate businessDate);

  List<InstallmentEodSnapshot> findByBusinessDateAndLoanContractIdIn(
      LocalDate businessDate, Collection<Long> loanContractIds);

  List<InstallmentEodSnapshot> findByLoanContractIdAndBusinessDateOrderByNoAngsuranAsc(
      Long loanContractId, LocalDate businessDate);
}
