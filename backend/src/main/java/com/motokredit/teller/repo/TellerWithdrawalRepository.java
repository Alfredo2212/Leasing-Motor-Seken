package com.motokredit.teller.repo;

import com.motokredit.teller.domain.TellerWithdrawal;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TellerWithdrawalRepository extends JpaRepository<TellerWithdrawal, Long> {

  Optional<TellerWithdrawal> findByKodeTransaksi(String kodeTransaksi);

  boolean existsByKodeTransaksi(String kodeTransaksi);

  List<TellerWithdrawal> findByLoanContractIdOrderByCreatedAtDesc(Long loanContractId);
}
