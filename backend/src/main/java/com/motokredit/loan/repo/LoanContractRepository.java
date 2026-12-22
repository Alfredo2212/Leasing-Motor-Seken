package com.motokredit.loan.repo;

import com.motokredit.loan.domain.LoanContract;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LoanContractRepository extends JpaRepository<LoanContract, Long> {

  List<LoanContract> findAllByOrderByCreatedAtDesc();

  List<LoanContract> findByStatusOrderByIdAsc(String status);

  Optional<LoanContract> findByNoReferensiInternal(String noReferensiInternal);

  Optional<LoanContract> findByNomorRekeningKredit(String nomorRekeningKredit);

  Optional<LoanContract> findByNomorKontrak(String nomorKontrak);

  /** Semua kontrak milik debitur (caller memfilter status draft bila perlu). */
  List<LoanContract> findByDebtorIdOrderByIdAsc(Long debtorId);

  /** Lock baris kredit saat aktivasi dropping — cegah double Setuju paralel. */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT l FROM LoanContract l WHERE l.id = :id")
  Optional<LoanContract> findByIdForUpdate(@Param("id") Long id);

  /**
   * Lookup untuk form Agunan (Section 3.4). Semua status (termasuk DRAFT / DITOLAK).
   * q cocok No. Ref / nomor kontrak / rekening / CIF / nama nasabah.
   */
  @Query("""
      SELECT l FROM LoanContract l
      WHERE :qBlank = true
        OR LOWER(l.noReferensiInternal) LIKE LOWER(CONCAT('%', :q, '%'))
        OR LOWER(COALESCE(l.nomorKontrak, '')) LIKE LOWER(CONCAT('%', :q, '%'))
        OR LOWER(COALESCE(l.nomorRekeningKredit, '')) LIKE LOWER(CONCAT('%', :q, '%'))
        OR EXISTS (
          SELECT 1 FROM Debitur d
          WHERE d.id = l.debtorId
            AND (
              LOWER(d.cif) LIKE LOWER(CONCAT('%', :q, '%'))
              OR LOWER(d.namaLengkap) LIKE LOWER(CONCAT('%', :q, '%'))
              OR LOWER(d.nik) LIKE LOWER(CONCAT('%', :q, '%'))
            )
        )
      ORDER BY l.createdAt DESC
      """)
  List<LoanContract> lookup(@Param("q") String q, @Param("qBlank") boolean qBlank);

  /**
   * Lookup ACTIVE saja (teller transaksi picker). Wajib punya nomor rekening kredit.
   * q cocok No. Ref / kontrak / rekening / CIF / nama / NIK.
   */
  @Query("""
      SELECT l FROM LoanContract l
      WHERE l.status = :activeStatus
        AND l.nomorRekeningKredit IS NOT NULL
        AND l.nomorRekeningKredit <> ''
        AND (
          LOWER(l.noReferensiInternal) LIKE LOWER(CONCAT('%', :q, '%'))
          OR LOWER(COALESCE(l.nomorKontrak, '')) LIKE LOWER(CONCAT('%', :q, '%'))
          OR LOWER(l.nomorRekeningKredit) LIKE LOWER(CONCAT('%', :q, '%'))
          OR EXISTS (
            SELECT 1 FROM Debitur d
            WHERE d.id = l.debtorId
              AND (
                LOWER(d.cif) LIKE LOWER(CONCAT('%', :q, '%'))
                OR LOWER(d.namaLengkap) LIKE LOWER(CONCAT('%', :q, '%'))
                OR LOWER(d.nik) LIKE LOWER(CONCAT('%', :q, '%'))
              )
          )
        )
      ORDER BY l.createdAt DESC
      """)
  List<LoanContract> lookupActive(
      @Param("q") String q, @Param("activeStatus") String activeStatus);

  /** Kredit ACTIVE tanpa agunan berstatus COMPLETE (draft tidak menghapus alert). */
  @Query("""
      SELECT COUNT(l) FROM LoanContract l
      WHERE l.status = :activeStatus
        AND NOT EXISTS (
          SELECT 1 FROM Agunan a
          WHERE a.loanContractId = l.id AND a.status = :completeStatus
        )
      """)
  long countActiveWithoutCompleteAgunan(
      @Param("activeStatus") String activeStatus, @Param("completeStatus") String completeStatus);
}
