package com.motokredit.collector.service;

import com.motokredit.collector.domain.CollectorSettings;
import java.math.BigDecimal;

public final class CollectorPoolFilter {

  private CollectorPoolFilter() {}

  public static boolean matchesPool(CollectorNorekRow row, CollectorSettings settings) {
    if (row == null || settings == null) {
      return false;
    }
    return row.hariTunggak() >= settings.getPoolX() && settings.poolKol().matches(row.kol());
  }

  public static boolean matchesSetoran(CollectorNorekRow row, CollectorSettings settings) {
    if (row == null || settings == null || !settings.isSetoranOn()) {
      return false;
    }
    BigDecimal titipan = row.saldoTitipan() == null ? BigDecimal.ZERO : row.saldoTitipan();
    return row.hariTunggak() >= settings.getSetoranX()
        && settings.setoranKol().matches(row.kol())
        && titipan.compareTo(BigDecimal.ZERO) > 0;
  }

  public static boolean matchesNpl(CollectorNorekRow row, CollectorSettings settings) {
    if (row == null || settings == null || !settings.isNplOn()) {
      return false;
    }
    int min = settings.getNplXmin();
    int max = min + settings.getNplW();
    return row.hariTunggak() >= min && row.hariTunggak() <= max;
  }
}
