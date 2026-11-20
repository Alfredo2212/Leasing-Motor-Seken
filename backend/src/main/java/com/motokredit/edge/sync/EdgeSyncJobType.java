package com.motokredit.edge.sync;

/** Slot pekerjaan sync serial CORE→Edge (otorisasi = antrian terpisah nanti). */
public enum EdgeSyncJobType {
  PUSH_USER,
  BAP,
  ABSENSI,
  DENAH,
  COLLECTOR,
  /** Manual “Jalankan sekarang” — menjalankan semua stub berurutan. */
  FULL_CYCLE
}
