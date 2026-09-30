package com.motokredit.transaksi.repo;

import com.motokredit.transaksi.domain.TransaksiWithdrawal;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TransaksiWithdrawalRepository extends JpaRepository<TransaksiWithdrawal, Long> {

  Optional<TransaksiWithdrawal> findByKodeTransaksi(String kodeTransaksi);

  boolean existsByKodeTransaksi(String kodeTransaksi);

  List<TransaksiWithdrawal> findByLoanContractIdOrderByCreatedAtDesc(Long loanContractId);
}
