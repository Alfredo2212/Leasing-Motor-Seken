package com.motokredit.access.service;

import org.springframework.stereotype.Component;

/**
 * Stub no-op repository — return false.
 * Ganti implementasi nyata di Module 3 (otorisasi_requests).
 */
@Component
public class StubPendingOtorisasiChecker implements PendingOtorisasiChecker {

  @Override
  public boolean hasPendingForAssignee(Long assigneeUserId, String jenisOtorisasi) {
    // Module 3: SELECT EXISTS(... MENUNGGU, assignee_user_id, jenis)
    return false;
  }
}
