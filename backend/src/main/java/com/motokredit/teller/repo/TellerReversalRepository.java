package com.motokredit.teller.repo;

import com.motokredit.teller.domain.TellerReversal;
import java.util.Collection;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TellerReversalRepository extends JpaRepository<TellerReversal, Long> {

  boolean existsByKodeTransaksi(String kodeTransaksi);

  Optional<TellerReversal> findByKodeTransaksi(String kodeTransaksi);

  boolean existsBySourceTableAndSourceIdAndStatusIn(
      String sourceTable, Long sourceId, Collection<String> statuses);

  Optional<TellerReversal> findByOtorisasiRequestId(Long otorisasiRequestId);
}
