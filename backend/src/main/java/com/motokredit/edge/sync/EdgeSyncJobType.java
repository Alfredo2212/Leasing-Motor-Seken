package com.motokredit.edge.sync;

/** Slot pekerjaan sync serial CORE→Edge (otorisasi = {@code OtorisasiEdgeWorker}, bukan di sini). */
public enum EdgeSyncJobType {
  PUSH_USER,
  PUSH_KEHADIRAN,
  BAP,
  /** Import Absensi Core←Edge (PHASE 3.3). */
  ABSENSI,
  DENAH,
  /** Push pool Collector Core→Edge (PHASE 7.2). */
  COLLECTOR_POOL,
  /** Tarik feedback Collector Core←Edge (PHASE 7.3). */
  COLLECTOR_FEEDBACK,
  /** Push snapshot angsuran JTO Collector (PHASE 7.5). */
  COLLECTOR_ANGSURAN,
  /** Push snapshot Pantau Collector (PHASE 7.6). */
  COLLECTOR_PANTAU,
  /** Manual “Jalankan sekarang” — menjalankan semua slot berurutan. */
  FULL_CYCLE,
  FOTO_TRAIN,
  FOTO_BACKLOG,
  FOTO_CEK_ULANG
}
