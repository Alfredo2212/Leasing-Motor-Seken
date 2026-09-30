package com.motokredit.transaksi.repo;

import com.motokredit.transaksi.domain.TransaksiLedgerLokal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TransaksiLedgerLokalRepository extends JpaRepository<TransaksiLedgerLokal, Long> {

  Optional<TransaksiLedgerLokal> findByKodeTransaksi(String kodeTransaksi);

  boolean existsByKodeTransaksi(String kodeTransaksi);

  List<TransaksiLedgerLokal> findByUserTransaksiIdAndTanggalTransaksiOrderByCreatedAtDesc(
      Long userTransaksiId, LocalDate tanggalTransaksi);
}
