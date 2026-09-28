package com.motokredit.teller.repo;

import com.motokredit.teller.domain.TellerDeposit;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TellerDepositRepository extends JpaRepository<TellerDeposit, Long> {

  List<TellerDeposit> findByLoanContractIdOrderByCreatedAtDesc(Long loanContractId);
}
