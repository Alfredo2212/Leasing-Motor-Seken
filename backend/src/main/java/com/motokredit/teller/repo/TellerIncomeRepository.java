package com.motokredit.teller.repo;

import com.motokredit.teller.domain.TellerIncome;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TellerIncomeRepository extends JpaRepository<TellerIncome, Long> {

  List<TellerIncome> findByLoanContractIdOrderByCreatedAtDesc(Long loanContractId);

  List<TellerIncome> findByUserTellerIdAndTanggalTransaksiOrderByCreatedAtDesc(
      Long userTellerId, LocalDate tanggalTransaksi);
}
