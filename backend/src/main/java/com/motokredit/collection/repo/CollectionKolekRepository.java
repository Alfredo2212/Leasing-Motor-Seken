package com.motokredit.collection.repo;

import com.motokredit.collection.web.dto.KolekListItemResponse;
import com.motokredit.loan.domain.LoanContract;
import java.time.LocalDate;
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

  /**
   * List Kolek dari snapshot EOD pada {@code business_date = asOf}. Grain: 1 baris per kontrak di
   * {@code contract_eod_snapshots}. Agregat tunggakan dari {@code installment_eod_snapshots}
   * (status ≠ PAID, sama seperti LIVE).
   */
  @Query(
      """
      SELECT new com.motokredit.collection.web.dto.KolekListItemResponse(
        l.id,
        l.nomorRekeningKredit,
        l.nomorKontrak,
        d.namaLengkap,
        c.kolSaatItu,
        COALESCE(
          (SELECT MAX(s.hariTunggak) FROM InstallmentEodSnapshot s
           WHERE s.loanContractId = c.loanContractId AND s.businessDate = :asOf),
          0),
        COALESCE(
          (SELECT SUM(s.sisaPokok) FROM InstallmentEodSnapshot s
           WHERE s.loanContractId = c.loanContractId AND s.businessDate = :asOf
             AND s.status <> :paidStatus),
          0),
        COALESCE(
          (SELECT SUM(s.sisaBunga) FROM InstallmentEodSnapshot s
           WHERE s.loanContractId = c.loanContractId AND s.businessDate = :asOf
             AND s.status <> :paidStatus),
          0),
        COALESCE(
          (SELECT SUM(s.denda) FROM InstallmentEodSnapshot s
           WHERE s.loanContractId = c.loanContractId AND s.businessDate = :asOf
             AND s.status <> :paidStatus),
          0),
        c.bakiDebet
      )
      FROM ContractEodSnapshot c, LoanContract l, Debitur d
      WHERE c.loanContractId = l.id
        AND l.debtorId = d.id
        AND c.businessDate = :asOf
        AND (:kol IS NULL OR c.kolSaatItu = :kol)
        AND (
          :minHariTunggak IS NULL
          OR COALESCE(
               (SELECT MAX(s2.hariTunggak) FROM InstallmentEodSnapshot s2
                WHERE s2.loanContractId = c.loanContractId AND s2.businessDate = :asOf),
               0) >= :minHariTunggak
        )
      ORDER BY COALESCE(c.kolSaatItu, 0) DESC,
               COALESCE(
                 (SELECT MAX(s3.hariTunggak) FROM InstallmentEodSnapshot s3
                  WHERE s3.loanContractId = c.loanContractId AND s3.businessDate = :asOf),
                 0) DESC,
               COALESCE(l.nomorRekeningKredit, '') ASC
      """)
  List<KolekListItemResponse> findKolekSnapshotList(
      @Param("asOf") LocalDate asOf,
      @Param("paidStatus") String paidStatus,
      @Param("kol") Short kol,
      @Param("minHariTunggak") Integer minHariTunggak);

  /**
   * Agregat NPL LIVE: ACTIVE dengan saldo_berjalan &gt; 0, group by kol_saat_ini.
   *
   * <p>Kolom: [0]=kol (Short/null), [1]=count (Long), [2]=sumBaki (BigDecimal).
   */
  @Query(
      """
      SELECT l.kolSaatIni, COUNT(l), SUM(b.saldoBerjalan)
      FROM LoanContract l, ContractBalance b
      WHERE b.loanContractId = l.id
        AND l.status = :contractStatus
        AND b.saldoBerjalan > 0
      GROUP BY l.kolSaatIni
      """)
  List<Object[]> aggregateNplLive(@Param("contractStatus") String contractStatus);

  /**
   * Agregat NPL SNAPSHOT: kontrak di contract_eod_snapshots (ACTIVE saat EOD) dengan baki &gt; 0.
   *
   * <p>Kolom: [0]=kol (Short/null), [1]=count (Long), [2]=sumBaki (BigDecimal).
   */
  @Query(
      """
      SELECT c.kolSaatItu, COUNT(c), SUM(c.bakiDebet)
      FROM ContractEodSnapshot c
      WHERE c.businessDate = :asOf
        AND c.bakiDebet > 0
      GROUP BY c.kolSaatItu
      """)
  List<Object[]> aggregateNplSnapshot(@Param("asOf") LocalDate asOf);
}
