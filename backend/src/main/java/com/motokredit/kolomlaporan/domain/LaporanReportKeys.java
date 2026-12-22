package com.motokredit.kolomlaporan.domain;

import java.util.Set;

/** reportKey yang didukung preferensi kolom laporan (company-wide). */
public final class LaporanReportKeys {

  public static final String JURNAL = "JURNAL";
  public static final String BUKU_BESAR = "BUKU_BESAR";
  public static final String ANGSURAN = "ANGSURAN";
  public static final String NOMINATIF_KREDIT = "NOMINATIF_KREDIT";
  public static final String NASABAH = "NASABAH";
  public static final String AGUNAN = "AGUNAN";
  public static final String TRANSAKSI = "TRANSAKSI";
  public static final String INVENTARIS = "INVENTARIS";
  public static final String BDD = "BDD";
  public static final String PERSEDIAAN = "PERSEDIAAN";
  public static final String KAS_KASANAH = "KAS_KASANAH";

  public static final Set<String> ALL =
      Set.of(
          JURNAL,
          BUKU_BESAR,
          ANGSURAN,
          NOMINATIF_KREDIT,
          NASABAH,
          AGUNAN,
          TRANSAKSI,
          INVENTARIS,
          BDD,
          PERSEDIAAN,
          KAS_KASANAH);

  private LaporanReportKeys() {}

  public static boolean isValid(String reportKey) {
    return reportKey != null && ALL.contains(reportKey);
  }
}
