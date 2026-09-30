package com.motokredit.teller.repo;

import com.motokredit.teller.domain.TellerTransfer;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TellerTransferRepository extends JpaRepository<TellerTransfer, Long> {

  @Query(
      """
      SELECT t FROM TellerTransfer t
      WHERE t.loanContractIdSumber = :loanId OR t.loanContractIdTujuan = :loanId
      ORDER BY t.createdAt DESC
      """)
  List<TellerTransfer> findByLoanInvolvedOrderByCreatedAtDesc(@Param("loanId") Long loanId);
}
