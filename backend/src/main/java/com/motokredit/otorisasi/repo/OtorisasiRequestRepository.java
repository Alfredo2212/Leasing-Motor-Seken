package com.motokredit.otorisasi.repo;

import com.motokredit.otorisasi.domain.OtorisasiRequest;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OtorisasiRequestRepository extends JpaRepository<OtorisasiRequest, Long> {

  boolean existsByAssigneeUserIdAndJenisAndStatus(
      Long assigneeUserId, String jenis, String status);

  Optional<OtorisasiRequest> findFirstByLoanContractIdAndJenisAndStatus(
      Long loanContractId, String jenis, String status);

  List<OtorisasiRequest> findByAssigneeUserIdAndStatusOrderByCreatedAtDesc(
      Long assigneeUserId, String status);

  List<OtorisasiRequest> findByUserPengajuIdOrderByCreatedAtDesc(Long userPengajuId);

  List<OtorisasiRequest> findByAssigneeUserIdOrderByCreatedAtDesc(Long assigneeUserId);
}
