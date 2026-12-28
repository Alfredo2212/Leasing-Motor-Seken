package com.motokredit.scoring.model;

public enum StatusRasio {
  OK,
  /** Salah satu angka yang dibutuhkan belum diisi. */
  DATA_BELUM_LENGKAP,
  /** Pembagi bernilai 0. */
  TIDAK_DAPAT_DIHITUNG
}
