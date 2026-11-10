package com.motokredit.backup.service.stub;

/**
 * Pesan stub Phase 1 — implementasi dump/restore/zip/auto menyusul di fase berikutnya.
 */
final class NotImplementedBackupSupport {

  private NotImplementedBackupSupport() {}

  static UnsupportedOperationException notImplemented(String operation, String laterPhaseHint) {
    return new UnsupportedOperationException(
        "Fitur backup belum diimplementasikan ("
            + operation
            + "). Akan tersedia pada "
            + laterPhaseHint
            + ".");
  }
}
