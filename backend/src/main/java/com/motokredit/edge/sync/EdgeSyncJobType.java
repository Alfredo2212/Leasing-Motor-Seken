package com.motokredit.edge.sync;

/** Slot pekerjaan sync serial CORE→Edge (otorisasi = antrian terpisah nanti). */
public enum EdgeSyncJobType {
  PUSH_USER,
  PUSH_KEHADIRAN,
  BAP,
  /** Import Absensi Core←Edge (PHASE 3.3). */
  ABSENSI,
  DENAH,
  COLLECTOR,
  /** Manual “Jalankan sekarang” — menjalankan semua slot berurutan. */
  FULL_CYCLE,
  FOTO_TRAIN,
  FOTO_BACKLOG,
  FOTO_CEK_ULANG
}
