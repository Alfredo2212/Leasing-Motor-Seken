package com.motokredit.transaksi.repo;

import com.motokredit.transaksi.domain.TransaksiTransfer;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TransaksiTransferRepository extends JpaRepository<TransaksiTransfer, Long> {

  Optional<TransaksiTransfer> findByKodeTransaksi(String kodeTransaksi);

  boolean existsByKodeTransaksi(String kodeTransaksi);

  @Query(
      """
      SELECT t FROM TransaksiTransfer t
      WHERE t.loanContractIdSumber = :loanId OR t.loanContractIdTujuan = :loanId
      ORDER BY t.createdAt DESC
      """)
  List<TransaksiTransfer> findByLoanInvolvedOrderByCreatedAtDesc(@Param("loanId") Long loanId);
}
