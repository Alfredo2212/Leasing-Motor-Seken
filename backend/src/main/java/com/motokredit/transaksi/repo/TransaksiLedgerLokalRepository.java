package com.motokredit.transaksi.repo;

import com.motokredit.transaksi.domain.TransaksiLedgerLokal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TransaksiLedgerLokalRepository extends JpaRepository<TransaksiLedgerLokal, Long> {

  Optional<TransaksiLedgerLokal> findByKodeTransaksi(String kodeTransaksi);

  Optional<TransaksiLedgerLokal> findByOtorisasiRequestId(Long otorisasiRequestId);

  boolean existsByKodeTransaksi(String kodeTransaksi);

  List<TransaksiLedgerLokal> findByUserTransaksiIdAndTanggalTransaksiOrderByCreatedAtDesc(
      Long userTransaksiId, LocalDate tanggalTransaksi);

  @Query(
      """
      SELECT l.status, COUNT(l)
      FROM TransaksiLedgerLokal l
      WHERE l.userTransaksiId = :userId
        AND l.createdAt >= :from
        AND l.createdAt < :to
      GROUP BY l.status
      """)
  List<Object[]> countByUserAndCreatedAtGrouped(
      @Param("userId") Long userId, @Param("from") Instant from, @Param("to") Instant to);
}
