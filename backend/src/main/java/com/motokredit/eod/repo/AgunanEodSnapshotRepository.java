package com.motokredit.eod.repo;

import com.motokredit.eod.domain.AgunanEodSnapshot;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AgunanEodSnapshotRepository extends JpaRepository<AgunanEodSnapshot, Long> {

  List<AgunanEodSnapshot> findByLoanContractIdAndBusinessDateOrderByAgunanIdAsc(
      Long loanContractId, LocalDate businessDate);

  boolean existsByAgunanId(Long agunanId);
}
