package com.motokredit.transaksi.repo;

import com.motokredit.transaksi.domain.TransaksiReversal;
import java.util.Collection;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TransaksiReversalRepository extends JpaRepository<TransaksiReversal, Long> {

  boolean existsByKodeTransaksi(String kodeTransaksi);

  Optional<TransaksiReversal> findByKodeTransaksi(String kodeTransaksi);

  boolean existsBySourceTableAndSourceIdAndStatusIn(
      String sourceTable, Long sourceId, Collection<String> statuses);

  Optional<TransaksiReversal> findFirstBySourceTableAndSourceIdAndStatusOrderByIdDesc(
      String sourceTable, Long sourceId, String status);

  Optional<TransaksiReversal> findByOtorisasiRequestId(Long otorisasiRequestId);
}
