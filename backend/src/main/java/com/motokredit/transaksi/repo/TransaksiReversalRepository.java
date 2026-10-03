package com.motokredit.transaksi.repo;

import com.motokredit.transaksi.domain.TransaksiReversal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TransaksiReversalRepository extends JpaRepository<TransaksiReversal, Long> {

  boolean existsByKodeTransaksi(String kodeTransaksi);

  Optional<TransaksiReversal> findByKodeTransaksi(String kodeTransaksi);

  boolean existsBySourceTableAndSourceIdAndStatusIn(
      String sourceTable, Long sourceId, Collection<String> statuses);

  /** Sama seperti {@link #existsBySourceTableAndSourceIdAndStatusIn}, tapi abaikan satu id (pending otor yang sedang di-Setuju). */
  boolean existsBySourceTableAndSourceIdAndStatusInAndIdNot(
      String sourceTable, Long sourceId, Collection<String> statuses, Long id);

  Optional<TransaksiReversal> findFirstBySourceTableAndSourceIdAndStatusOrderByIdDesc(
      String sourceTable, Long sourceId, String status);

  Optional<TransaksiReversal> findByOtorisasiRequestId(Long otorisasiRequestId);

  @Query(
      """
      SELECT r.status, COUNT(r)
      FROM TransaksiReversal r
      WHERE r.userPengajuId = :userId
        AND r.createdAt >= :from
        AND r.createdAt < :to
      GROUP BY r.status
      """)
  List<Object[]> countByPengajuAndCreatedAtGrouped(
      @Param("userId") Long userId, @Param("from") Instant from, @Param("to") Instant to);
}
