package com.motokredit.transaksi.repo;

import com.motokredit.transaksi.domain.TransaksiExpense;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TransaksiExpenseRepository extends JpaRepository<TransaksiExpense, Long> {

  Optional<TransaksiExpense> findByKodeTransaksi(String kodeTransaksi);

  boolean existsByKodeTransaksi(String kodeTransaksi);

  List<TransaksiExpense> findByLoanContractIdOrderByCreatedAtDesc(Long loanContractId);

  List<TransaksiExpense> findByUserTransaksiIdAndTanggalTransaksiOrderByCreatedAtDesc(
      Long userTransaksiId, LocalDate tanggalTransaksi);
}
