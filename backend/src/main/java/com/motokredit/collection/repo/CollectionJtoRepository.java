package com.motokredit.collection.repo;

import com.motokredit.collection.web.dto.JtoListItemResponse;
import com.motokredit.loan.domain.InstallmentSchedule;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CollectionJtoRepository extends JpaRepository<InstallmentSchedule, Long> {

  /**
   * Default: kontrak ACTIVE, tgl_jto ≤ tanggal sistem, status ≠ PAID. Filter opsional: range
   * tgl_jto, min hari tunggak, KOL rekening, KOL CIF.
   */
  @Query(
      """
      SELECT new com.motokredit.collection.web.dto.JtoListItemResponse(
        s.id,
        l.id,
        l.nomorRekeningKredit,
        l.nomorKontrak,
        d.namaLengkap,
        s.noAngsuran,
        s.tglJatuhTempo,
        s.hariTunggak,
        s.sisaPokok,
        s.sisaBunga,
        s.denda,
        l.kolSaatIni,
        l.kolCif,
        s.status,
        l.kodeCabang
      )
      FROM InstallmentSchedule s, LoanContract l, Debitur d
      WHERE s.loanContractId = l.id
        AND l.debtorId = d.id
        AND l.status = :contractStatus
        AND s.status <> :paidStatus
        AND s.tglJatuhTempo <= :asOf
        AND (:tglFrom IS NULL OR s.tglJatuhTempo >= :tglFrom)
        AND (:tglTo IS NULL OR s.tglJatuhTempo <= :tglTo)
        AND (:minHariTunggak IS NULL OR s.hariTunggak >= :minHariTunggak)
        AND (:kol IS NULL OR l.kolSaatIni = :kol)
        AND (:kolCif IS NULL OR l.kolCif = :kolCif)
        AND (:cabangBlank = true OR COALESCE(l.kodeCabang, '') IN :cabangs)
      ORDER BY s.tglJatuhTempo ASC, s.hariTunggak DESC,
               COALESCE(l.nomorRekeningKredit, ''), s.noAngsuran ASC
      """)
  List<JtoListItemResponse> findJtoList(
      @Param("contractStatus") String contractStatus,
      @Param("paidStatus") String paidStatus,
      @Param("asOf") LocalDate asOf,
      @Param("tglFrom") LocalDate tglFrom,
      @Param("tglTo") LocalDate tglTo,
      @Param("minHariTunggak") Integer minHariTunggak,
      @Param("kol") Short kol,
      @Param("kolCif") Short kolCif,
      @Param("cabangBlank") boolean cabangBlank,
      @Param("cabangs") java.util.Collection<String> cabangs);

  /**
   * List JTO dari {@code installment_eod_snapshots} untuk {@code business_date = asOf}. Exclude
   * PAID / BEFOREDUE; include kewajiban tersisa (termasuk denda-only / PARTIAL).
   */
  @Query(
      """
      SELECT new com.motokredit.collection.web.dto.JtoListItemResponse(
        s.installmentScheduleId,
        l.id,
        l.nomorRekeningKredit,
        l.nomorKontrak,
        d.namaLengkap,
        s.noAngsuran,
        s.tglJatuhTempo,
        s.hariTunggak,
        s.sisaPokok,
        s.sisaBunga,
        s.denda,
        s.kolSaatItu,
        s.kolCifSaatItu,
        s.status,
        l.kodeCabang
      )
      FROM InstallmentEodSnapshot s, LoanContract l, Debitur d
      WHERE s.loanContractId = l.id
        AND l.debtorId = d.id
        AND s.businessDate = :asOf
        AND s.status <> :paidStatus
        AND s.status <> :beforeDueStatus
        AND (s.sisaPokok > 0 OR s.sisaBunga > 0 OR s.denda > 0
             OR s.status IN ('DUE', 'OVERDUE', 'PARTIAL'))
        AND (:tglFrom IS NULL OR s.tglJatuhTempo >= :tglFrom)
        AND (:tglTo IS NULL OR s.tglJatuhTempo <= :tglTo)
        AND (:minHariTunggak IS NULL OR s.hariTunggak >= :minHariTunggak)
        AND (:kol IS NULL OR s.kolSaatItu = :kol)
        AND (:kolCif IS NULL OR s.kolCifSaatItu = :kolCif)
        AND (:cabangBlank = true OR COALESCE(l.kodeCabang, '') IN :cabangs)
      ORDER BY s.tglJatuhTempo ASC, s.hariTunggak DESC,
               COALESCE(l.nomorRekeningKredit, ''), s.noAngsuran ASC
      """)
  List<JtoListItemResponse> findJtoSnapshotList(
      @Param("asOf") LocalDate asOf,
      @Param("paidStatus") String paidStatus,
      @Param("beforeDueStatus") String beforeDueStatus,
      @Param("tglFrom") LocalDate tglFrom,
      @Param("tglTo") LocalDate tglTo,
      @Param("minHariTunggak") Integer minHariTunggak,
      @Param("kol") Short kol,
      @Param("kolCif") Short kolCif,
      @Param("cabangBlank") boolean cabangBlank,
      @Param("cabangs") java.util.Collection<String> cabangs);
}
