package com.motokredit.teller.repo;

import com.motokredit.teller.domain.TellerExpense;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TellerExpenseRepository extends JpaRepository<TellerExpense, Long> {

  List<TellerExpense> findByLoanContractIdOrderByCreatedAtDesc(Long loanContractId);

  List<TellerExpense> findByUserTellerIdAndTanggalTransaksiOrderByCreatedAtDesc(
      Long userTellerId, LocalDate tanggalTransaksi);
}
