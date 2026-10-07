package com.motokredit.accounting.service;

import java.util.Map;

/**
 * Label tampilan User / Otor untuk jurnal.
 *
 * <ul>
 *   <li>{@code createdByUserId == null} → User = {@code SISTEM}
 *   <li>{@code authorizedByUserId == null} → Otor = {@code -}
 *   <li>User {@code SISTEM} → Otor selalu {@code -}
 * </ul>
 */
public final class JurnalAttributionHelper {

  public static final String USER_SISTEM = "SISTEM";
  public static final String OTOR_NONE = "-";

  private JurnalAttributionHelper() {}

  public static String createdByUsername(Long createdByUserId, Map<Long, String> usernameById) {
    if (createdByUserId == null) {
      return USER_SISTEM;
    }
    String username = usernameById == null ? null : usernameById.get(createdByUserId);
    if (username == null || username.isBlank()) {
      return USER_SISTEM;
    }
    return username.trim();
  }

  /**
   * Otor label. Jika pengolah sistem ({@code createdByUserId == null}), selalu {@code -} meski
   * {@code authorizedByUserId} terisi.
   */
  public static String authorizedByUsername(
      Long createdByUserId, Long authorizedByUserId, Map<Long, String> usernameById) {
    if (createdByUserId == null || authorizedByUserId == null) {
      return OTOR_NONE;
    }
    String username = usernameById == null ? null : usernameById.get(authorizedByUserId);
    if (username == null || username.isBlank()) {
      return OTOR_NONE;
    }
    return username.trim();
  }
}
