package com.motokredit.pembukuan.persediaan.domain;

import com.motokredit.common.web.ApiException;
import com.motokredit.master.pembukuan.domain.MasterPembukuanJenis;
import org.springframework.http.HttpStatus;

public enum PersediaanJenis {
  KENDARAAN,
  LAINNYA;

  public static PersediaanJenis fromCode(String raw) {
    if (raw == null || raw.isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Jenis Persediaan wajib diisi.");
    }
    try {
      return PersediaanJenis.valueOf(raw.trim().toUpperCase());
    } catch (IllegalArgumentException e) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Jenis Persediaan tidak dikenal.");
    }
  }

  public MasterPembukuanJenis toMasterJenis() {
    return switch (this) {
      case KENDARAAN -> MasterPembukuanJenis.PERSEDIAAN_KENDARAAN;
      case LAINNYA -> MasterPembukuanJenis.PERSEDIAAN_LAINNYA;
    };
  }
}
