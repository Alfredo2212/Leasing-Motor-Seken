package com.motokredit.backup.service;

/**
 * Hook setelah restore database sukses: invalidate sesi agar semua pengguna wajib login ulang.
 *
 * <p>Controller API (fase berikutnya) boleh memanggil ini juga / invalidate sesi request saat ini.
 */
public interface PostDatabaseRestoreSessionInvalidator {

  /** Invalidate semua sesi yang sedang dilacak. Aman dipanggil berulang. */
  void invalidateAllSessions();
}
