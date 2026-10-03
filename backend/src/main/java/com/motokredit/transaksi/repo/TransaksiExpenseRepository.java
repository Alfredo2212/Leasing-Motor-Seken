package com.motokredit.transaksi.repo;

import com.motokredit.transaksi.domain.TransaksiExpense;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TransaksiExpenseRepository extends JpaRepository<TransaksiExpense, Long> {

  Optional<TransaksiExpense> findByKodeTransaksi(String kodeTransaksi);

  Optional<TransaksiExpense> findByOtorisasiRequestId(Long otorisasiRequestId);

  boolean existsByKodeTransaksi(String kodeTransaksi);

  List<TransaksiExpense> findByLoanContractIdOrderByCreatedAtDesc(Long loanContractId);

  List<TransaksiExpense> findByUserTransaksiIdAndTanggalTransaksiOrderByCreatedAtDesc(
      Long userTransaksiId, LocalDate tanggalTransaksi);

  @Query(
      """
      SELECT e.status, COUNT(e)
      FROM TransaksiExpense e
      WHERE e.userTransaksiId = :userId
        AND e.createdAt >= :from
        AND e.createdAt < :to
      GROUP BY e.status
      """)
  List<Object[]> countByUserAndCreatedAtGrouped(
      @Param("userId") Long userId, @Param("from") Instant from, @Param("to") Instant to);
}
