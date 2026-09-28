package com.motokredit.loan.repo;

import com.motokredit.loan.domain.LoanContract;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LoanContractRepository extends JpaRepository<LoanContract, Long> {

  List<LoanContract> findAllByOrderByCreatedAtDesc();

  Optional<LoanContract> findByNoReferensiInternal(String noReferensiInternal);
}
