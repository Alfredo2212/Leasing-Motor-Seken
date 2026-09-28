package com.motokredit.collection.repo;

import com.motokredit.collection.web.dto.KolekListItemResponse;
import com.motokredit.loan.domain.LoanContract;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CollectionKolekRepository extends JpaRepository<LoanContract, Long> {

  /**
   * Default: kontrak ACTIVE. Filter opsional: KOL kontrak, min MAX(hari_tunggak). Agregat sisa
   * P/B/denda dari baris jadwal ≠ PAID; saldo_berjalan dari contract_balances.
   */
  @Query(
      """
      SELECT new com.motokredit.collection.web.dto.KolekListItemResponse(
        l.id,
        l.nomorRekeningKredit,
        l.nomorKontrak,
        d.namaLengkap,
        l.kolSaatIni,
        COALESCE(
          (SELECT MAX(s.hariTunggak) FROM InstallmentSchedule s WHERE s.loanContractId = l.id),
          0),
        COALESCE(
          (SELECT SUM(s.sisaPokok) FROM InstallmentSchedule s
           WHERE s.loanContractId = l.id AND s.status <> :paidStatus),
          0),
        COALESCE(
          (SELECT SUM(s.sisaBunga) FROM InstallmentSchedule s
           WHERE s.loanContractId = l.id AND s.status <> :paidStatus),
          0),
        COALESCE(
          (SELECT SUM(s.denda) FROM InstallmentSchedule s
           WHERE s.loanContractId = l.id AND s.status <> :paidStatus),
          0),
        b.saldoBerjalan
      )
      FROM LoanContract l, Debitur d, ContractBalance b
      WHERE l.debtorId = d.id
        AND b.loanContractId = l.id
        AND l.status = :contractStatus
        AND (:kol IS NULL OR l.kolSaatIni = :kol)
        AND (
          :minHariTunggak IS NULL
          OR COALESCE(
               (SELECT MAX(s2.hariTunggak) FROM InstallmentSchedule s2
                WHERE s2.loanContractId = l.id),
               0) >= :minHariTunggak
        )
      ORDER BY COALESCE(l.kolSaatIni, 0) DESC,
               COALESCE(
                 (SELECT MAX(s3.hariTunggak) FROM InstallmentSchedule s3
                  WHERE s3.loanContractId = l.id),
                 0) DESC,
               COALESCE(l.nomorRekeningKredit, '') ASC
      """)
  List<KolekListItemResponse> findKolekList(
      @Param("contractStatus") String contractStatus,
      @Param("paidStatus") String paidStatus,
      @Param("kol") Short kol,
      @Param("minHariTunggak") Integer minHariTunggak);
}
