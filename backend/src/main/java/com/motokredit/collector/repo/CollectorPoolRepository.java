package com.motokredit.collector.repo;

import com.motokredit.collector.service.CollectorNorekRow;
import com.motokredit.loan.domain.LoanContract;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CollectorPoolRepository extends JpaRepository<LoanContract, Long> {

  @Query(
      """
      SELECT new com.motokredit.collector.service.CollectorNorekRow(
        d.id,
        d.cif,
        d.namaLengkap,
        l.nomorRekeningKredit,
        COALESCE(
          (SELECT MAX(s.hariTunggak) FROM InstallmentSchedule s WHERE s.loanContractId = l.id),
          0),
        l.kolSaatIni,
        COALESCE(b.saldoTitipan, 0)
      )
      FROM LoanContract l, Debitur d, ContractBalance b
      WHERE l.debtorId = d.id
        AND b.loanContractId = l.id
        AND l.status = :activeStatus
        AND d.cif IS NOT NULL
        AND d.cif <> ''
        AND l.nomorRekeningKredit IS NOT NULL
        AND l.nomorRekeningKredit <> ''
      ORDER BY d.namaLengkap ASC, l.nomorRekeningKredit ASC
      """)
  List<CollectorNorekRow> findActiveNorek(@Param("activeStatus") String activeStatus);
}
