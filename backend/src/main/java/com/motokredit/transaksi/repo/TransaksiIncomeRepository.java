package com.motokredit.transaksi.repo;

import com.motokredit.transaksi.domain.TransaksiIncome;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TransaksiIncomeRepository extends JpaRepository<TransaksiIncome, Long> {

  Optional<TransaksiIncome> findByKodeTransaksi(String kodeTransaksi);

  Optional<TransaksiIncome> findByOtorisasiRequestId(Long otorisasiRequestId);

  boolean existsByKodeTransaksi(String kodeTransaksi);

  List<TransaksiIncome> findByLoanContractIdOrderByCreatedAtDesc(Long loanContractId);

  List<TransaksiIncome> findByUserTransaksiIdAndTanggalTransaksiOrderByCreatedAtDesc(
      Long userTransaksiId, LocalDate tanggalTransaksi);

  @Query(
      """
      SELECT i.status, COUNT(i)
      FROM TransaksiIncome i
      WHERE i.userTransaksiId = :userId
        AND i.createdAt >= :from
        AND i.createdAt < :to
      GROUP BY i.status
      """)
  List<Object[]> countByUserAndCreatedAtGrouped(
      @Param("userId") Long userId, @Param("from") Instant from, @Param("to") Instant to);
}
