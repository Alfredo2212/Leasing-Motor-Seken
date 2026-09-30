package com.motokredit.transaksi.repo;

import com.motokredit.transaksi.domain.TransaksiEarlyPayoff;
import java.util.Collection;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TransaksiEarlyPayoffRepository extends JpaRepository<TransaksiEarlyPayoff, Long> {

  boolean existsByLoanContractIdAndStatusIn(Long loanContractId, Collection<String> statuses);

  Optional<TransaksiEarlyPayoff> findByOtorisasiRequestId(Long otorisasiRequestId);
}
