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
   * Default: kontrak ACTIVE. Filter opsional: KOL rekening, KOL CIF, min MAX(hari_tunggak).
   * Agregat sisa P/B/denda dari baris jadwal ≠ PAID; saldo_berjalan dari contract_balances.
   */
  @Query(
      """
      SELECT new com.motokredit.collection.web.dto.KolekListItemResponse(
        l.id,
        l.nomorRekeningKredit,
        l.nomorKontrak,
        d.namaLengkap,
        l.kolSaatIni,
        l.kolCif,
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
        b.saldoBerjalan,
        l.kodeCabang
      )
      FROM LoanContract l, Debitur d, ContractBalance b
      WHERE l.debtorId = d.id
        AND b.loanContractId = l.id
        AND l.status = :contractStatus
        AND (:kol IS NULL OR l.kolSaatIni = :kol)
        AND (:kolCif IS NULL OR l.kolCif = :kolCif)
        AND (
          :minHariTunggak IS NULL
          OR COALESCE(
               (SELECT MAX(s2.hariTunggak) FROM InstallmentSchedule s2
                WHERE s2.loanContractId = l.id),
               0) >= :minHariTunggak
        )
        AND (:cabangBlank = true OR COALESCE(l.kodeCabang, '') IN :cabangs)
      ORDER BY COALESCE(l.kolCif, 0) DESC,
               COALESCE(l.kolSaatIni, 0) DESC,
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
      @Param("kolCif") Short kolCif,
      @Param("minHariTunggak") Integer minHariTunggak,
      @Param("cabangBlank") boolean cabangBlank,
      @Param("cabangs") java.util.Collection<String> cabangs);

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
        c.kolCifSaatItu,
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
        c.bakiDebet,
        l.kodeCabang
      )
      FROM ContractEodSnapshot c, LoanContract l, Debitur d
      WHERE c.loanContractId = l.id
        AND l.debtorId = d.id
        AND c.businessDate = :asOf
        AND (:kol IS NULL OR c.kolSaatItu = :kol)
        AND (:kolCif IS NULL OR c.kolCifSaatItu = :kolCif)
        AND (
          :minHariTunggak IS NULL
          OR COALESCE(
               (SELECT MAX(s2.hariTunggak) FROM InstallmentEodSnapshot s2
                WHERE s2.loanContractId = c.loanContractId AND s2.businessDate = :asOf),
               0) >= :minHariTunggak
        )
        AND (:cabangBlank = true OR COALESCE(l.kodeCabang, '') IN :cabangs)
      ORDER BY COALESCE(c.kolCifSaatItu, 0) DESC,
               COALESCE(c.kolSaatItu, 0) DESC,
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
      @Param("kolCif") Short kolCif,
      @Param("minHariTunggak") Integer minHariTunggak,
      @Param("cabangBlank") boolean cabangBlank,
      @Param("cabangs") java.util.Collection<String> cabangs);

  /**
   * Agregat NPL LIVE: ACTIVE dengan saldo_berjalan &gt; 0, group by kol_cif.
   *
   * <p>Kolom: [0]=kolCif (Short/null), [1]=count (Long), [2]=sumBaki (BigDecimal).
   */
  @Query(
      """
      SELECT l.kolCif, COUNT(l), SUM(b.saldoBerjalan)
      FROM LoanContract l, ContractBalance b
      WHERE b.loanContractId = l.id
        AND l.status = :contractStatus
        AND b.saldoBerjalan > 0
      GROUP BY l.kolCif
      """)
  List<Object[]> aggregateNplLive(@Param("contractStatus") String contractStatus);

  /**
   * Agregat NPL SNAPSHOT: kontrak di contract_eod_snapshots (ACTIVE saat EOD) dengan baki &gt; 0,
   * group by kol_cif_saat_itu.
   *
   * <p>Kolom: [0]=kolCif (Short/null), [1]=count (Long), [2]=sumBaki (BigDecimal).
   */
  @Query(
      """
      SELECT c.kolCifSaatItu, COUNT(c), SUM(c.bakiDebet)
      FROM ContractEodSnapshot c
      WHERE c.businessDate = :asOf
        AND c.bakiDebet > 0
      GROUP BY c.kolCifSaatItu
      """)
  List<Object[]> aggregateNplSnapshot(@Param("asOf") LocalDate asOf);
}
