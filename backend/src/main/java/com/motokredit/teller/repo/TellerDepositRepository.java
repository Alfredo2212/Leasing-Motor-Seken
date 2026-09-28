package com.motokredit.teller.repo;

import com.motokredit.teller.domain.TellerDeposit;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TellerDepositRepository extends JpaRepository<TellerDeposit, Long> {

  List<TellerDeposit> findByLoanContractIdOrderByCreatedAtDesc(Long loanContractId);

  List<TellerDeposit> findByUserTellerIdAndTanggalSetorAndStatusOrderByCreatedAtDesc(
      Long userTellerId, LocalDate tanggalSetor, String status);
}
