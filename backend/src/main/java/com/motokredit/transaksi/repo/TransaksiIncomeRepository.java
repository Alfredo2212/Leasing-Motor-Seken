package com.motokredit.transaksi.repo;

import com.motokredit.transaksi.domain.TransaksiIncome;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TransaksiIncomeRepository extends JpaRepository<TransaksiIncome, Long> {

  Optional<TransaksiIncome> findByKodeTransaksi(String kodeTransaksi);

  boolean existsByKodeTransaksi(String kodeTransaksi);

  List<TransaksiIncome> findByLoanContractIdOrderByCreatedAtDesc(Long loanContractId);

  List<TransaksiIncome> findByUserTransaksiIdAndTanggalTransaksiOrderByCreatedAtDesc(
      Long userTransaksiId, LocalDate tanggalTransaksi);
}
