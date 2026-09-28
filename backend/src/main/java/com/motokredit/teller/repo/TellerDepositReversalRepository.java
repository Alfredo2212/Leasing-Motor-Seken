package com.motokredit.teller.repo;

import com.motokredit.teller.domain.TellerDepositReversal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TellerDepositReversalRepository extends JpaRepository<TellerDepositReversal, Long> {

  boolean existsByDepositIdAndStatusIn(Long depositId, Collection<String> statuses);

  Optional<TellerDepositReversal> findByOtorisasiRequestId(Long otorisasiRequestId);

  List<TellerDepositReversal> findByDepositIdOrderByCreatedAtDesc(Long depositId);
}
