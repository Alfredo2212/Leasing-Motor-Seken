package com.xentrix.edge.service;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/**
 * Kill-switch: setelah Akses Edge OFF / nonaktif, tandai core_user_id agar sesi ditolak di request
 * berikutnya (invalidasi penuh menyusul saat session registry ada).
 */
@Component
public class EdgeSessionInvalidator {

  private final Set<Long> revokedCoreUserIds = ConcurrentHashMap.newKeySet();

  public void invalidateUser(Long coreUserId) {
    if (coreUserId != null) {
      revokedCoreUserIds.add(coreUserId);
    }
  }

  public boolean isRevoked(Long coreUserId) {
    return coreUserId != null && revokedCoreUserIds.contains(coreUserId);
  }

  public void clearRevocation(Long coreUserId) {
    if (coreUserId != null) {
      revokedCoreUserIds.remove(coreUserId);
    }
  }
}
