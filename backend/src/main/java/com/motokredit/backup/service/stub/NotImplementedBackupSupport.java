package com.motokredit.backup.service.stub;

/**
 * Pesan stub untuk operasi backup yang belum diimplementasikan di fase berjalan.
 */
public final class NotImplementedBackupSupport {

  private NotImplementedBackupSupport() {}

  public static UnsupportedOperationException notImplemented(
      String operation, String laterPhaseHint) {
    return new UnsupportedOperationException(
        "Fitur backup belum diimplementasikan ("
            + operation
            + "). Akan tersedia pada "
            + laterPhaseHint
            + ".");
  }
}
