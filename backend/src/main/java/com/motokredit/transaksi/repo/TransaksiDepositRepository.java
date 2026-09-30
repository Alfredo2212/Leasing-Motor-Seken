package com.motokredit.transaksi.repo;

import com.motokredit.transaksi.domain.TransaksiDeposit;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TransaksiDepositRepository extends JpaRepository<TransaksiDeposit, Long> {

  Optional<TransaksiDeposit> findByKodeTransaksi(String kodeTransaksi);

  boolean existsByKodeTransaksi(String kodeTransaksi);

  List<TransaksiDeposit> findByLoanContractIdOrderByCreatedAtDesc(Long loanContractId);

  List<TransaksiDeposit> findByUserTransaksiIdAndTanggalSetorAndStatusOrderByCreatedAtDesc(
      Long userTransaksiId, LocalDate tanggalSetor, String status);
}
