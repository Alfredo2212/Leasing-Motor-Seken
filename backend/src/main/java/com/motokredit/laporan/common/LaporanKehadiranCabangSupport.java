package com.motokredit.laporan.common;

import com.motokredit.access.service.LaporanScopeService;
import com.motokredit.kehadiran.domain.AbsensiRecord;
import java.util.List;

/** Dimensi filter titik absen Laporan Kehadiran (Cabang §17.3 / §19.10). */
public final class LaporanKehadiranCabangSupport {

  private LaporanKehadiranCabangSupport() {}

  public static boolean matchesTitikAbsen(
      AbsensiRecord record, String filterCabang, List<String> mlScope) {
    if (mlScope == null || mlScope.isEmpty()) {
      return false;
    }
    boolean noRecord = record == null;
    String filter =
        filterCabang == null || filterCabang.isBlank()
            ? null
            : filterCabang.trim();
    if (LaporanScopeService.KODE_KONSOL.equals(filter)) {
      if (noRecord) {
        return true;
      }
      return inScope(record.getKodeCabangMasuk(), mlScope)
          || inScope(record.getKodeCabangPulang(), mlScope);
    }
    if (filter == null) {
      return true;
    }
    if (!mlScope.contains(filter)) {
      return false;
    }
    if (noRecord) {
      return false;
    }
    return filter.equals(trim(record.getKodeCabangMasuk()))
        || filter.equals(trim(record.getKodeCabangPulang()));
  }

  private static boolean inScope(String kode, List<String> mlScope) {
    if (kode == null || kode.isBlank()) {
      return false;
    }
    return mlScope.contains(kode.trim());
  }

  private static String trim(String value) {
    return value == null ? "" : value.trim();
  }
}