package com.motokredit.transaksi.repo;

import com.motokredit.transaksi.domain.TransaksiTransfer;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TransaksiTransferRepository extends JpaRepository<TransaksiTransfer, Long> {

  Optional<TransaksiTransfer> findByKodeTransaksi(String kodeTransaksi);

  Optional<TransaksiTransfer> findByOtorisasiRequestId(Long otorisasiRequestId);

  boolean existsByKodeTransaksi(String kodeTransaksi);

  @Query(
      """
      SELECT t FROM TransaksiTransfer t
      WHERE t.loanContractIdSumber = :loanId OR t.loanContractIdTujuan = :loanId
      ORDER BY t.createdAt DESC
      """)
  List<TransaksiTransfer> findByLoanInvolvedOrderByCreatedAtDesc(@Param("loanId") Long loanId);

  /**
   * Transfer masuk (sisi tujuan) untuk mutasi nasabah — jurnal hanya menandai kontrak sumber.
   */
  @Query(
      """
      SELECT t FROM TransaksiTransfer t
      WHERE t.loanContractIdTujuan IN :loanIds
        AND t.tanggalTransfer BETWEEN :from AND :to
        AND t.status = :status
      ORDER BY t.tanggalTransfer ASC, t.id ASC
      """)
  List<TransaksiTransfer> findPostedMasukByTujuanInAndDateBetween(
      @Param("loanIds") Collection<Long> loanIds,
      @Param("from") LocalDate from,
      @Param("to") LocalDate to,
      @Param("status") String status);

  /**
   * Transfer masuk (POSTED atau REVERSED) — untuk mutasi: Kredit pada tanggal transfer; bila
   * REVERSED, Debet reversal diisi terpisah dari jurnal/tanggal reversal.
   */
  @Query(
      """
      SELECT t FROM TransaksiTransfer t
      WHERE t.loanContractIdTujuan IN :loanIds
        AND t.tanggalTransfer BETWEEN :from AND :to
        AND t.status IN :statuses
      ORDER BY t.tanggalTransfer ASC, t.id ASC
      """)
  List<TransaksiTransfer> findMasukByTujuanInAndDateBetweenAndStatusIn(
      @Param("loanIds") Collection<Long> loanIds,
      @Param("from") LocalDate from,
      @Param("to") LocalDate to,
      @Param("statuses") Collection<String> statuses);

  @Query(
      """
      SELECT t.status, COUNT(t)
      FROM TransaksiTransfer t
      WHERE t.userTransaksiId = :userId
        AND t.createdAt >= :from
        AND t.createdAt < :to
      GROUP BY t.status
      """)
  List<Object[]> countByUserAndCreatedAtGrouped(
      @Param("userId") Long userId, @Param("from") Instant from, @Param("to") Instant to);
}
