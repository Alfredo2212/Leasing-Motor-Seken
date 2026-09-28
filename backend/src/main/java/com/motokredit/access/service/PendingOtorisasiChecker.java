package com.motokredit.access.service;

/**
 * Hook cabut HAK — blueprint §5.2 / §0 11h.
 * Sebelum mencabut HAK jenis X dari user Y, cek apakah ada
 * otorisasi_requests berstatus MENUNGGU dengan assignee=Y & jenis=X.
 *
 * Implementasi: {@code DbPendingOtorisasiChecker} (Phase 3.2.2).
 */
public interface PendingOtorisasiChecker {

  boolean hasPendingForAssignee(Long assigneeUserId, String jenisOtorisasi);
}
