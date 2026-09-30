package com.motokredit.teller.repo;

import com.motokredit.teller.domain.TellerWithdrawal;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TellerWithdrawalRepository extends JpaRepository<TellerWithdrawal, Long> {

  List<TellerWithdrawal> findByLoanContractIdOrderByCreatedAtDesc(Long loanContractId);
}
