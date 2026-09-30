package com.motokredit.teller.repo;

import com.motokredit.teller.domain.TellerDeposit;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TellerDepositRepository extends JpaRepository<TellerDeposit, Long> {

  Optional<TellerDeposit> findByKodeTransaksi(String kodeTransaksi);

  boolean existsByKodeTransaksi(String kodeTransaksi);

  List<TellerDeposit> findByLoanContractIdOrderByCreatedAtDesc(Long loanContractId);

  List<TellerDeposit> findByUserTellerIdAndTanggalSetorAndStatusOrderByCreatedAtDesc(
      Long userTellerId, LocalDate tanggalSetor, String status);
}
