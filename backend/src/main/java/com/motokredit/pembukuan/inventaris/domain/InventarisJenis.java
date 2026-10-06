package com.motokredit.pembukuan.inventaris.domain;

import com.motokredit.common.web.ApiException;
import com.motokredit.master.pembukuan.domain.MasterPembukuanJenis;
import org.springframework.http.HttpStatus;

/** Jenis tab Inventaris. */
public enum InventarisJenis {
  BERWUJUD,
  TIDAK_BERWUJUD;

  public MasterPembukuanJenis toMasterJenis() {
    return switch (this) {
      case BERWUJUD -> MasterPembukuanJenis.INVENTARIS_BERWUJUD;
      case TIDAK_BERWUJUD -> MasterPembukuanJenis.INVENTARIS_TIDAK_BERWUJUD;
    };
  }

  public static InventarisJenis fromCode(String raw) {
    if (raw == null || raw.isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Jenis inventaris wajib dipilih.");
    }
    try {
      return InventarisJenis.valueOf(raw.trim().toUpperCase());
    } catch (IllegalArgumentException ex) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Jenis inventaris tidak valid. Pilih BERWUJUD atau TIDAK_BERWUJUD.");
    }
  }
}
