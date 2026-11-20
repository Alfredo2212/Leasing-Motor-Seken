package com.motokredit.master.pembukuan.domain;

/** Jenis mapping induk Master Pembukuan Inventaris / BDD / Persediaan. */
public enum MasterPembukuanJenis {
  INVENTARIS_BERWUJUD,
  INVENTARIS_TIDAK_BERWUJUD,
  BDD,
  PERSEDIAAN_KENDARAAN,
  PERSEDIAAN_LAINNYA;

  public static MasterPembukuanJenis fromCode(String raw) {
    if (raw == null || raw.isBlank()) {
      throw new IllegalArgumentException("Jenis master pembukuan wajib diisi.");
    }
    return MasterPembukuanJenis.valueOf(raw.trim().toUpperCase());
  }
}
