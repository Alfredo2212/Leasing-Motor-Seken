package com.motokredit.laporan.nominatif.repo;

import com.motokredit.loan.domain.LoanContract;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NominatifKreditRepository extends JpaRepository<LoanContract, Long> {

  /**
   * Populasi = contract_eod_snapshots pada tanggal tutup buku. Status live tidak memfilter:
   * kontrak yang sekarang PAID_OFF tetap tampil bila snapshot-nya ada. Angka angsuran dihitung
   * di service dari installment_eod_snapshots. KOL memakai kolom snapshot.
   */
  @Query(
      """
      SELECT new com.motokredit.laporan.nominatif.repo.NominatifSnapshotRow(
        l.id,
        l.nomorRekeningKredit,
        l.nomorKontrak,
        l.noReferensiInternal,
        d.cif,
        d.namaLengkap,
        l.productId,
        p.kode,
        p.nama,
        l.plafon,
        l.tenorBulan,
        l.tanggalMulai,
        c.kolSaatItu,
        c.kolCifSaatItu,
        c.saldoTitipan,
        l.status,
        l.kodeCabang
      )
      FROM ContractEodSnapshot c
      JOIN LoanContract l ON l.id = c.loanContractId
      JOIN Debitur d ON d.id = l.debtorId
      LEFT JOIN Product p ON p.id = l.productId
      WHERE c.businessDate = :tutupBuku
        AND (
          :qBlank = true
          OR LOWER(COALESCE(l.nomorRekeningKredit, '')) LIKE :q
          OR LOWER(COALESCE(l.nomorKontrak, '')) LIKE :q
          OR LOWER(COALESCE(l.noReferensiInternal, '')) LIKE :q
          OR LOWER(COALESCE(d.cif, '')) LIKE :q
          OR LOWER(COALESCE(d.namaLengkap, '')) LIKE :q
        )
        AND (:productId IS NULL OR l.productId = :productId)
        AND (:kolBlank = true OR c.kolSaatItu IN :kols)
        AND (:kolCifBlank = true OR c.kolCifSaatItu IN :kolCifs)
        AND (:tglFrom IS NULL OR l.tanggalMulai >= :tglFrom)
        AND (:tglTo IS NULL OR l.tanggalMulai <= :tglTo)
        AND (:cabangBlank = true OR COALESCE(l.kodeCabang, '') IN :cabangs)
      ORDER BY COALESCE(l.nomorRekeningKredit, ''), l.id
      """)
  List<NominatifSnapshotRow> findNominatifSnapshotRows(
      @Param("tutupBuku") LocalDate tutupBuku,
      @Param("qBlank") boolean qBlank,
      @Param("q") String q,
      @Param("productId") Long productId,
      @Param("kolBlank") boolean kolBlank,
      @Param("kols") Collection<Short> kols,
      @Param("kolCifBlank") boolean kolCifBlank,
      @Param("kolCifs") Collection<Short> kolCifs,
      @Param("tglFrom") LocalDate tglFrom,
      @Param("tglTo") LocalDate tglTo,
      @Param("cabangBlank") boolean cabangBlank,
      @Param("cabangs") Collection<String> cabangs);
}
