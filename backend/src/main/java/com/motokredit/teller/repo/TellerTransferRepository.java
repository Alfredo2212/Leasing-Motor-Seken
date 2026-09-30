package com.motokredit.teller.repo;

import com.motokredit.teller.domain.TellerTransfer;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TellerTransferRepository extends JpaRepository<TellerTransfer, Long> {

  Optional<TellerTransfer> findByKodeTransaksi(String kodeTransaksi);

  boolean existsByKodeTransaksi(String kodeTransaksi);

  @Query(
      """
      SELECT t FROM TellerTransfer t
      WHERE t.loanContractIdSumber = :loanId OR t.loanContractIdTujuan = :loanId
      ORDER BY t.createdAt DESC
      """)
  List<TellerTransfer> findByLoanInvolvedOrderByCreatedAtDesc(@Param("loanId") Long loanId);
}
