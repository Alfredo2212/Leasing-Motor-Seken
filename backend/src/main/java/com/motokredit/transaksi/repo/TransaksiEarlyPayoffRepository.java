package com.motokredit.transaksi.repo;

import com.motokredit.transaksi.domain.TransaksiEarlyPayoff;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TransaksiEarlyPayoffRepository extends JpaRepository<TransaksiEarlyPayoff, Long> {

  boolean existsByLoanContractIdAndStatusIn(Long loanContractId, Collection<String> statuses);

  List<TransaksiEarlyPayoff> findByLoanContractIdAndStatusIn(
      Long loanContractId, Collection<String> statuses);

  Optional<TransaksiEarlyPayoff> findByOtorisasiRequestId(Long otorisasiRequestId);

  List<TransaksiEarlyPayoff> findByNomorRekeningKreditAndStatusOrderByIdDesc(
      String nomorRekeningKredit, String status);

  List<TransaksiEarlyPayoff> findByLoanContractIdOrderByIdDesc(Long loanContractId);

  @Query(
      """
      SELECT e.status, COUNT(e)
      FROM TransaksiEarlyPayoff e
      WHERE e.userPengajuId = :userId
        AND e.createdAt >= :from
        AND e.createdAt < :to
      GROUP BY e.status
      """)
  List<Object[]> countByPengajuAndCreatedAtGrouped(
      @Param("userId") Long userId, @Param("from") Instant from, @Param("to") Instant to);
}
