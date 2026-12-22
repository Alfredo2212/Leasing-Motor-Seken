package com.motokredit.transaksi.repo;

import com.motokredit.transaksi.domain.TransaksiKasKasanah;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TransaksiKasKasanahRepository extends JpaRepository<TransaksiKasKasanah, Long> {

  Optional<TransaksiKasKasanah> findByKodeTransaksi(String kodeTransaksi);

  Optional<TransaksiKasKasanah> findByOtorisasiRequestId(Long otorisasiRequestId);

  boolean existsByKodeTransaksi(String kodeTransaksi);

  List<TransaksiKasKasanah> findByUserTransaksiIdAndTanggalTransaksiOrderByCreatedAtDesc(
      Long userTransaksiId, LocalDate tanggalTransaksi);

  List<TransaksiKasKasanah> findByStatusOrderByCreatedAtAsc(String status);

  @Query(
      """
      SELECT k.status, COUNT(k)
      FROM TransaksiKasKasanah k
      WHERE k.userTransaksiId = :userId
        AND k.createdAt >= :from
        AND k.createdAt < :to
      GROUP BY k.status
      """)
  List<Object[]> countByUserAndCreatedAtGrouped(
      @Param("userId") Long userId, @Param("from") Instant from, @Param("to") Instant to);
}
