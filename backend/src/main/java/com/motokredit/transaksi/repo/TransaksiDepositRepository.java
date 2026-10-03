package com.motokredit.transaksi.repo;

import com.motokredit.transaksi.domain.TransaksiDeposit;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TransaksiDepositRepository extends JpaRepository<TransaksiDeposit, Long> {

  Optional<TransaksiDeposit> findByKodeTransaksi(String kodeTransaksi);

  Optional<TransaksiDeposit> findByOtorisasiRequestId(Long otorisasiRequestId);

  boolean existsByKodeTransaksi(String kodeTransaksi);

  List<TransaksiDeposit> findByLoanContractIdOrderByCreatedAtDesc(Long loanContractId);

  List<TransaksiDeposit> findByUserTransaksiIdAndTanggalSetorAndStatusOrderByCreatedAtDesc(
      Long userTransaksiId, LocalDate tanggalSetor, String status);

  @Query(
      """
      SELECT d.status, COUNT(d)
      FROM TransaksiDeposit d
      WHERE d.userTransaksiId = :userId
        AND d.createdAt >= :from
        AND d.createdAt < :to
      GROUP BY d.status
      """)
  List<Object[]> countByUserAndCreatedAtGrouped(
      @Param("userId") Long userId, @Param("from") Instant from, @Param("to") Instant to);
}
