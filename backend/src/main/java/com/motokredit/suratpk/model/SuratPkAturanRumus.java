package com.motokredit.suratpk.model;

/** Perlakuan penulis Excel bila sel tujuan berisi rumus. */
public enum SuratPkAturanRumus {
  /** Rumus tidak boleh ditimpa. */
  TOLAK,
  /** Rumus template selalu diganti nilai. */
  TIMPA,
  /** Rumus template dipertahankan, kecuali field ini diberi nilai. */
  TIMPA_JIKA_DIISI
}
