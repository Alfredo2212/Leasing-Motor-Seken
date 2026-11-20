package com.motokredit.laporan.common;

import com.motokredit.access.service.LaporanScopeService;
import com.motokredit.laporan.inventaris.service.LaporanInventarisService;
import java.util.List;

/** Slice filter cabang kontrak / scope ML (Cabang §17.3 / §19.8). */
public final class LaporanCabangSlice {

  private LaporanCabangSlice() {}

  /** Cabang konkret dalam slice filter ({@code 000} → semua dalam scope ML). */
  public static List<String> concreteBranches(String filterCabang, List<String> mlScope) {
    return LaporanInventarisService.resolveCreatorHomes(filterCabang, mlScope);
  }

  public static boolean matchesBranch(String rowKodeCabang, String filterCabang, List<String> mlScope) {
    if (mlScope == null || mlScope.isEmpty()) {
      return false;
    }
    if (rowKodeCabang == null || rowKodeCabang.isBlank()) {
      return false;
    }
    String tag = rowKodeCabang.trim();
    if (!mlScope.contains(tag)) {
      return false;
    }
    if (filterCabang == null || filterCabang.isBlank()) {
      return true;
    }
    if (LaporanScopeService.KODE_KONSOL.equals(filterCabang.trim())) {
      return true;
    }
    return filterCabang.trim().equals(tag);
  }
}