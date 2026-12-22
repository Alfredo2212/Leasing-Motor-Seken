package com.motokredit.otorisasi.repo;

import com.motokredit.otorisasi.domain.OtorisasiRequest;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OtorisasiRequestRepository extends JpaRepository<OtorisasiRequest, Long> {

  boolean existsByAssigneeUserIdAndJenisAndStatus(
      Long assigneeUserId, String jenis, String status);

  Optional<OtorisasiRequest> findFirstByLoanContractIdAndJenisAndStatus(
      Long loanContractId, String jenis, String status);

  boolean existsByDebiturIdAndJenisAndStatus(Long debiturId, String jenis, String status);

  boolean existsByAgunanIdAndJenisAndStatus(Long agunanId, String jenis, String status);

  boolean existsByAgunanId(Long agunanId);

  boolean existsByPersediaanIdAndJenisAndStatus(Long persediaanId, String jenis, String status);

  List<OtorisasiRequest> findByJenisAndStatus(String jenis, String status);

  List<OtorisasiRequest> findByAssigneeUserIdAndStatusOrderByCreatedAtDesc(
      Long assigneeUserId, String status);

  List<OtorisasiRequest> findByStatusAndJalurOrderByCreatedAtAsc(String status, String jalur);

  List<OtorisasiRequest> findByUserPengajuIdOrderByCreatedAtDesc(Long userPengajuId);

  List<OtorisasiRequest> findByAssigneeUserIdOrderByCreatedAtDesc(Long assigneeUserId);

  /** Pending bersama: pengaju atau assignee, status MENUNGGU. */
  @Query(
      """
      SELECT r FROM OtorisasiRequest r
      WHERE r.status = :status
        AND (r.assigneeUserId = :userId OR r.userPengajuId = :userId)
      ORDER BY r.createdAt DESC
      """)
  List<OtorisasiRequest> findPendingForUser(
      @Param("userId") Long userId, @Param("status") String status);

  /**
   * Pending + filter. Tanggal memakai {@code createdAt} (belum ada decidedAt). {@code dateFilter=false}
   * = tanpa batasan tanggal (dipakai popup assignee).
   */
  @Query(
      """
      SELECT DISTINCT r FROM OtorisasiRequest r
      LEFT JOIN LoanContract lc ON lc.id = r.loanContractId
      LEFT JOIN UserAccount pengaju ON pengaju.id = r.userPengajuId
      LEFT JOIN UserAccount assignee ON assignee.id = r.assigneeUserId
      WHERE r.status = :status
        AND (r.assigneeUserId = :userId OR r.userPengajuId = :userId)
        AND (:dateFilter = false OR (r.createdAt >= :from AND r.createdAt < :to))
        AND (:jenisEmpty = true OR r.jenis = :jenis)
        AND (:jalurEmpty = true OR r.jalur = :jalur)
        AND (
          :qEmpty = true
          OR LOWER(COALESCE(lc.noReferensiInternal, '')) LIKE :q
          OR LOWER(COALESCE(pengaju.fullName, '')) LIKE :q
          OR LOWER(COALESCE(assignee.fullName, '')) LIKE :q
          OR LOWER(COALESCE(r.keterangan, '')) LIKE :q
          OR LOWER(COALESCE(r.snapshotRingkas, '')) LIKE :q
          OR CAST(r.id AS string) LIKE :qRaw
        )
      ORDER BY r.createdAt DESC
      """)
  List<OtorisasiRequest> findPendingForUserFiltered(
      @Param("userId") Long userId,
      @Param("status") String status,
      @Param("dateFilter") boolean dateFilter,
      @Param("from") Instant from,
      @Param("to") Instant to,
      @Param("jenisEmpty") boolean jenisEmpty,
      @Param("jenis") String jenis,
      @Param("jalurEmpty") boolean jalurEmpty,
      @Param("jalur") String jalur,
      @Param("qEmpty") boolean qEmpty,
      @Param("q") String q,
      @Param("qRaw") String qRaw);

  /** Inbox riwayat: yang pernah saya otor (assignee), status selesai. */
  List<OtorisasiRequest> findByAssigneeUserIdAndStatusInOrderByCreatedAtDesc(
      Long assigneeUserId, Collection<String> statuses);

  /** Inbox + filter; tanggal memakai {@code decidedAt}. */
  @Query(
      """
      SELECT DISTINCT r FROM OtorisasiRequest r
      LEFT JOIN LoanContract lc ON lc.id = r.loanContractId
      LEFT JOIN UserAccount pengaju ON pengaju.id = r.userPengajuId
      LEFT JOIN UserAccount assignee ON assignee.id = r.assigneeUserId
      WHERE r.assigneeUserId = :userId
        AND r.status IN :statuses
        AND (:dateFilter = false OR (r.decidedAt IS NOT NULL AND r.decidedAt >= :from AND r.decidedAt < :to))
        AND (:jenisEmpty = true OR r.jenis = :jenis)
        AND (:jalurEmpty = true OR r.jalur = :jalur)
        AND (
          :qEmpty = true
          OR LOWER(COALESCE(lc.noReferensiInternal, '')) LIKE :q
          OR LOWER(COALESCE(pengaju.fullName, '')) LIKE :q
          OR LOWER(COALESCE(assignee.fullName, '')) LIKE :q
          OR LOWER(COALESCE(r.keterangan, '')) LIKE :q
          OR LOWER(COALESCE(r.snapshotRingkas, '')) LIKE :q
          OR CAST(r.id AS string) LIKE :qRaw
        )
      ORDER BY r.decidedAt DESC NULLS LAST, r.createdAt DESC
      """)
  List<OtorisasiRequest> findInboxFiltered(
      @Param("userId") Long userId,
      @Param("statuses") Collection<String> statuses,
      @Param("dateFilter") boolean dateFilter,
      @Param("from") Instant from,
      @Param("to") Instant to,
      @Param("jenisEmpty") boolean jenisEmpty,
      @Param("jenis") String jenis,
      @Param("jalurEmpty") boolean jalurEmpty,
      @Param("jalur") String jalur,
      @Param("qEmpty") boolean qEmpty,
      @Param("q") String q,
      @Param("qRaw") String qRaw);

  /** Outbox riwayat: yang pernah saya ajukan (pengaju), status selesai. */
  List<OtorisasiRequest> findByUserPengajuIdAndStatusInOrderByCreatedAtDesc(
      Long userPengajuId, Collection<String> statuses);

  /** Outbox + filter; tanggal memakai {@code decidedAt}. */
  @Query(
      """
      SELECT DISTINCT r FROM OtorisasiRequest r
      LEFT JOIN LoanContract lc ON lc.id = r.loanContractId
      LEFT JOIN UserAccount pengaju ON pengaju.id = r.userPengajuId
      LEFT JOIN UserAccount assignee ON assignee.id = r.assigneeUserId
      WHERE r.userPengajuId = :userId
        AND r.status IN :statuses
        AND (:dateFilter = false OR (r.decidedAt IS NOT NULL AND r.decidedAt >= :from AND r.decidedAt < :to))
        AND (:jenisEmpty = true OR r.jenis = :jenis)
        AND (:jalurEmpty = true OR r.jalur = :jalur)
        AND (
          :qEmpty = true
          OR LOWER(COALESCE(lc.noReferensiInternal, '')) LIKE :q
          OR LOWER(COALESCE(pengaju.fullName, '')) LIKE :q
          OR LOWER(COALESCE(assignee.fullName, '')) LIKE :q
          OR LOWER(COALESCE(r.keterangan, '')) LIKE :q
          OR LOWER(COALESCE(r.snapshotRingkas, '')) LIKE :q
          OR CAST(r.id AS string) LIKE :qRaw
        )
      ORDER BY r.decidedAt DESC NULLS LAST, r.createdAt DESC
      """)
  List<OtorisasiRequest> findOutboxFiltered(
      @Param("userId") Long userId,
      @Param("statuses") Collection<String> statuses,
      @Param("dateFilter") boolean dateFilter,
      @Param("from") Instant from,
      @Param("to") Instant to,
      @Param("jenisEmpty") boolean jenisEmpty,
      @Param("jenis") String jenis,
      @Param("jalurEmpty") boolean jalurEmpty,
      @Param("jalur") String jalur,
      @Param("qEmpty") boolean qEmpty,
      @Param("q") String q,
      @Param("qRaw") String qRaw);

  /** Inbox bulanan: putusan sebagai assignee. */
  @Query(
      """
      SELECT r.status, COUNT(r)
      FROM OtorisasiRequest r
      WHERE r.assigneeUserId = :userId
        AND r.status IN :statuses
        AND r.decidedAt >= :from
        AND r.decidedAt < :to
      GROUP BY r.status
      """)
  List<Object[]> countInboxByStatusInPeriod(
      @Param("userId") Long userId,
      @Param("statuses") Collection<String> statuses,
      @Param("from") Instant from,
      @Param("to") Instant to);

  /** Outbox bulanan: putusan atas pengajuan saya. */
  @Query(
      """
      SELECT r.status, COUNT(r)
      FROM OtorisasiRequest r
      WHERE r.userPengajuId = :userId
        AND r.status IN :statuses
        AND r.decidedAt >= :from
        AND r.decidedAt < :to
      GROUP BY r.status
      """)
  List<Object[]> countOutboxByStatusInPeriod(
      @Param("userId") Long userId,
      @Param("statuses") Collection<String> statuses,
      @Param("from") Instant from,
      @Param("to") Instant to);
}
