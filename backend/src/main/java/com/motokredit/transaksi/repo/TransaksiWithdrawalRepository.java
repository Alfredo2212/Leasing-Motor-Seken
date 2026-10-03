package com.motokredit.transaksi.repo;

import com.motokredit.transaksi.domain.TransaksiWithdrawal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TransaksiWithdrawalRepository extends JpaRepository<TransaksiWithdrawal, Long> {

  Optional<TransaksiWithdrawal> findByKodeTransaksi(String kodeTransaksi);

  Optional<TransaksiWithdrawal> findByOtorisasiRequestId(Long otorisasiRequestId);

  boolean existsByKodeTransaksi(String kodeTransaksi);

  List<TransaksiWithdrawal> findByLoanContractIdOrderByCreatedAtDesc(Long loanContractId);

  @Query(
      """
      SELECT w.status, COUNT(w)
      FROM TransaksiWithdrawal w
      WHERE w.userTransaksiId = :userId
        AND w.createdAt >= :from
        AND w.createdAt < :to
      GROUP BY w.status
      """)
  List<Object[]> countByUserAndCreatedAtGrouped(
      @Param("userId") Long userId, @Param("from") Instant from, @Param("to") Instant to);
}
