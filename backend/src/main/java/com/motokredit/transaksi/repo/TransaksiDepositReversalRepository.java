package com.motokredit.transaksi.repo;

import com.motokredit.transaksi.domain.TransaksiDepositReversal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TransaksiDepositReversalRepository extends JpaRepository<TransaksiDepositReversal, Long> {

  boolean existsByDepositIdAndStatusIn(Long depositId, Collection<String> statuses);

  Optional<TransaksiDepositReversal> findByOtorisasiRequestId(Long otorisasiRequestId);

  List<TransaksiDepositReversal> findByDepositIdOrderByCreatedAtDesc(Long depositId);
}
