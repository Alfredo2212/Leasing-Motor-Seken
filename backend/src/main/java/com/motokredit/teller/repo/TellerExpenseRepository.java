package com.motokredit.teller.repo;

import com.motokredit.teller.domain.TellerExpense;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TellerExpenseRepository extends JpaRepository<TellerExpense, Long> {

  Optional<TellerExpense> findByKodeTransaksi(String kodeTransaksi);

  boolean existsByKodeTransaksi(String kodeTransaksi);

  List<TellerExpense> findByLoanContractIdOrderByCreatedAtDesc(Long loanContractId);

  List<TellerExpense> findByUserTellerIdAndTanggalTransaksiOrderByCreatedAtDesc(
      Long userTellerId, LocalDate tanggalTransaksi);
}
