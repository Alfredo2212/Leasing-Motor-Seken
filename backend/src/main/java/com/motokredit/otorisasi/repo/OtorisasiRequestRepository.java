package com.motokredit.otorisasi.repo;

import com.motokredit.otorisasi.domain.OtorisasiRequest;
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

  List<OtorisasiRequest> findByAssigneeUserIdAndStatusOrderByCreatedAtDesc(
      Long assigneeUserId, String status);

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

  /** Inbox riwayat: yang pernah saya otor (assignee), status selesai. */
  List<OtorisasiRequest> findByAssigneeUserIdAndStatusInOrderByCreatedAtDesc(
      Long assigneeUserId, Collection<String> statuses);

  /** Outbox riwayat: yang pernah saya ajukan (pengaju), status selesai. */
  List<OtorisasiRequest> findByUserPengajuIdAndStatusInOrderByCreatedAtDesc(
      Long userPengajuId, Collection<String> statuses);
}
