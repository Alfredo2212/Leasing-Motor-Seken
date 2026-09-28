package com.motokredit.teller.repo;

import com.motokredit.teller.domain.TellerEarlyPayoff;
import java.util.Collection;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TellerEarlyPayoffRepository extends JpaRepository<TellerEarlyPayoff, Long> {

  boolean existsByLoanContractIdAndStatusIn(Long loanContractId, Collection<String> statuses);

  Optional<TellerEarlyPayoff> findByOtorisasiRequestId(Long otorisasiRequestId);
}
