package com.motokredit.otorisasi.service;

import com.motokredit.access.service.PendingOtorisasiChecker;
import com.motokredit.otorisasi.domain.OtorisasiRequestStatus;
import com.motokredit.otorisasi.repo.OtorisasiRequestRepository;
import org.springframework.stereotype.Component;

/** Implementasi nyata — cabut HAK diblok jika masih ada MENUNGGU. */
@Component
public class DbPendingOtorisasiChecker implements PendingOtorisasiChecker {

  private final OtorisasiRequestRepository requestRepository;

  public DbPendingOtorisasiChecker(OtorisasiRequestRepository requestRepository) {
    this.requestRepository = requestRepository;
  }

  @Override
  public boolean hasPendingForAssignee(Long assigneeUserId, String jenisOtorisasi) {
    if (assigneeUserId == null || jenisOtorisasi == null || jenisOtorisasi.isBlank()) {
      return false;
    }
    return requestRepository.existsByAssigneeUserIdAndJenisAndStatus(
        assigneeUserId, jenisOtorisasi.trim(), OtorisasiRequestStatus.MENUNGGU);
  }
}
