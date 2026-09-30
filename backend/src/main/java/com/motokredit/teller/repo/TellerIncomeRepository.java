package com.motokredit.teller.repo;

import com.motokredit.teller.domain.TellerIncome;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TellerIncomeRepository extends JpaRepository<TellerIncome, Long> {

  Optional<TellerIncome> findByKodeTransaksi(String kodeTransaksi);

  boolean existsByKodeTransaksi(String kodeTransaksi);

  List<TellerIncome> findByLoanContractIdOrderByCreatedAtDesc(Long loanContractId);

  List<TellerIncome> findByUserTellerIdAndTanggalTransaksiOrderByCreatedAtDesc(
      Long userTellerId, LocalDate tanggalTransaksi);
}
