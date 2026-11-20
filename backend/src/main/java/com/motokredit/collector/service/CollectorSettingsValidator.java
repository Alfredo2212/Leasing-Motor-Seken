package com.motokredit.collector.service;

import com.motokredit.collector.web.dto.CollectorKolFlagsDto;
import com.motokredit.collector.web.dto.UpdateCollectorSettingsRequest;
import com.motokredit.common.web.ApiException;
import org.springframework.http.HttpStatus;

public final class CollectorSettingsValidator {

  static final String MSG_POOL_KOL = "Centang minimal satu KOL untuk Pool Edge.";
  static final String MSG_SETORAN_KOL = "Centang minimal satu KOL untuk Cek Setoran.";
  static final String MSG_NEG = "Nilai tidak boleh negatif.";

  private CollectorSettingsValidator() {}

  public static void validate(UpdateCollectorSettingsRequest request) {
    if (request == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Data pengaturan Collector tidak lengkap.");
    }
    requireNonNegative(request.poolX(), "Hari tunggak Pool");
    requireNonNegative(request.setoranX(), "Hari tunggak Cek Setoran");
    requireNonNegative(request.nplXmin(), "X min Cek NPL");
    requireNonNegative(request.nplW(), "Jendela Cek NPL");
    if (!anyKol(request.poolKol())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_POOL_KOL);
    }
    if (Boolean.TRUE.equals(request.setoranOn()) && !anyKol(request.setoranKol())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_SETORAN_KOL);
    }
  }

  static boolean anyKol(CollectorKolFlagsDto flags) {
    return flags != null && (flags.l() || flags.dpk() || flags.kl() || flags.d() || flags.m());
  }

  private static void requireNonNegative(Integer value, String label) {
    if (value == null || value < 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, label + " " + MSG_NEG.toLowerCase());
    }
  }
}
