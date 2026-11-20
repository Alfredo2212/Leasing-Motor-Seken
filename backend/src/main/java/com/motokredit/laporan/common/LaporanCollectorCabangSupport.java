package com.motokredit.laporan.common;

import com.motokredit.access.service.LaporanScopeService;
import com.motokredit.access.service.OperasionalListCabangSupport;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/** Dimensi cabang kontrak Laporan Collector CORE (Cabang §17.3 / §19.12). */
public final class LaporanCollectorCabangSupport {

  private LaporanCollectorCabangSupport() {}

  /** CIF lolos filter bila punya ≥1 kontrak yang dimensi cabangnya match filter + scope ML. */
  public static boolean cifMatchesFilter(
      String cif, String filterCabang, List<String> mlScope, Set<String> kontrakCabangs) {
    if (mlScope == null || mlScope.isEmpty() || cif == null || cif.isBlank()) {
      return false;
    }
    if (kontrakCabangs == null || kontrakCabangs.isEmpty()) {
      return false;
    }
    for (String dim : kontrakCabangs) {
      if (OperasionalListCabangSupport.matchesCabangFilter(dim, filterCabang, mlScope)) {
        return true;
      }
    }
    return false;
  }

  /** Kolom gabung cabang kontrak saat mode {@code 000} (urut naik). */
  public static String listCabangForCif(Set<String> kontrakCabangs, List<String> mlScope) {
    if (kontrakCabangs == null || kontrakCabangs.isEmpty() || mlScope == null) {
      return "";
    }
    TreeSet<String> sorted = new TreeSet<>();
    for (String dim : kontrakCabangs) {
      if (dim != null && !dim.isBlank() && mlScope.contains(dim.trim())) {
        sorted.add(dim.trim());
      }
    }
    return sorted.stream().collect(Collectors.joining(", "));
  }

  public static boolean showKonsolColumn(String filterCabang) {
    return LaporanScopeService.KODE_KONSOL.equals(
        filterCabang == null ? "" : filterCabang.trim());
  }
}