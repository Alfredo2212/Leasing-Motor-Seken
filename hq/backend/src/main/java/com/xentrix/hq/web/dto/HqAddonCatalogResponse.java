package com.xentrix.hq.web.dto;

import java.util.List;

/**
 * Paket add-on yang boleh diberikan ke satu perusahaan.
 *
 * @param berlisensi nama paket yang sudah punya lisensi MODULE untuk perusahaan itu
 */
public record HqAddonCatalogResponse(List<String> berlisensi, List<Item> items) {

  /** {@code masalah} terisi bila arsip tidak lolos pemeriksaan. */
  public record Item(
      String paket,
      String versi,
      String minXentrix,
      List<String> fitur,
      String artifactName,
      String masalah) {}
}
