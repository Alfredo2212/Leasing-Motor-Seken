package com.motokredit.laporan.nominatif.repo;

import com.motokredit.laporan.nominatif.web.dto.NominatifListItemResponse;
import com.motokredit.loan.domain.LoanContract;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NominatifKreditRepository extends JpaRepository<LoanContract, Long> {

  /**
   * Sisa Pokok Ef. = SUM(sisa_pokok) baris unpaid (status ≠ PAID) dengan tgl_jatuh_tempo &gt; asOf
   * (JTO hari ini tidak dihitung). Sisa Pokok = SUM(sisa_pokok) status ≠ PAID.
   */
  @Query(
      """
      SELECT new com.motokredit.laporan.nominatif.web.dto.NominatifListItemResponse(
        l.id,
        l.nomorRekeningKredit,
        l.nomorKontrak,
        l.noReferensiInternal,
        d.cif,
        d.namaLengkap,
        l.productId,
        p.kode,
        p.nama,
        l.status,
        l.plafon,
        COALESCE(
          (SELECT SUM(s.sisaPokok) FROM InstallmentSchedule s
           WHERE s.loanContractId = l.id
             AND s.status <> :paidStatus
             AND s.tglJatuhTempo > :asOf),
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
        COALESCE(b.saldoTitipan, 0),
        l.kolSaatIni,
        l.kolCif,
        COALESCE(
          (SELECT MAX(s.hariTunggak) FROM InstallmentSchedule s WHERE s.loanContractId = l.id),
          0),
        l.tenorBulan,
        l.tanggalMulai
      )
      FROM LoanContract l
      JOIN Debitur d ON d.id = l.debtorId
      LEFT JOIN ContractBalance b ON b.loanContractId = l.id
      LEFT JOIN Product p ON p.id = l.productId
      WHERE l.status IN :statuses
        AND (
          :qBlank = true
          OR LOWER(COALESCE(l.nomorRekeningKredit, '')) LIKE :q
          OR LOWER(COALESCE(l.nomorKontrak, '')) LIKE :q
          OR LOWER(COALESCE(l.noReferensiInternal, '')) LIKE :q
          OR LOWER(COALESCE(d.cif, '')) LIKE :q
          OR LOWER(COALESCE(d.namaLengkap, '')) LIKE :q
        )
        AND (:productId IS NULL OR l.productId = :productId)
        AND (:kolBlank = true OR l.kolSaatIni IN :kols)
        AND (:kolCifBlank = true OR l.kolCif IN :kolCifs)
        AND (:tglFrom IS NULL OR l.tanggalMulai >= :tglFrom)
        AND (:tglTo IS NULL OR l.tanggalMulai <= :tglTo)
        AND (
          :outstandingOnly = false
          OR COALESCE(
            (SELECT SUM(s.sisaPokok) FROM InstallmentSchedule s
             WHERE s.loanContractId = l.id AND s.status <> :paidStatus),
            0) > 0
        )
      ORDER BY COALESCE(l.nomorRekeningKredit, ''), l.id
      """)
  List<NominatifListItemResponse> findNominatifList(
      @Param("statuses") Collection<String> statuses,
      @Param("paidStatus") String paidStatus,
      @Param("asOf") LocalDate asOf,
      @Param("qBlank") boolean qBlank,
      @Param("q") String q,
      @Param("productId") Long productId,
      @Param("kolBlank") boolean kolBlank,
      @Param("kols") Collection<Short> kols,
      @Param("kolCifBlank") boolean kolCifBlank,
      @Param("kolCifs") Collection<Short> kolCifs,
      @Param("tglFrom") LocalDate tglFrom,
      @Param("tglTo") LocalDate tglTo,
      @Param("outstandingOnly") boolean outstandingOnly);
}
