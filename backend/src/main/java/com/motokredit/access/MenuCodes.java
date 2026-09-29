package com.motokredit.access;

import java.util.List;
import java.util.Set;

/**
 * Katalog menu_code assignable (blueprint §7.3).
 * DASHBOARD selalu tersedia setelah login — tidak perlu di checklist.
 */
public final class MenuCodes {

  public static final String DASHBOARD = "DASHBOARD";

  public static final String SETTING_USER = "SETTING_USER";
  public static final String SETTING_MENU = "SETTING_MENU";
  public static final String SETTING_HAK = "SETTING_HAK";
  public static final String SETTING_LIMIT_USER = "SETTING_LIMIT_USER";
  public static final String SETTING_PENOMORAN = "SETTING_PENOMORAN";

  public static final String MASTER_AUTO_DEBET = "MASTER_AUTO_DEBET";
  public static final String MASTER_JADWAL_KREDIT = "MASTER_JADWAL_KREDIT";
  public static final String MASTER_HARI_LIBUR = "MASTER_HARI_LIBUR";
  public static final String MASTER_KOLEKTIBILITAS = "MASTER_KOLEKTIBILITAS";
  public static final String MASTER_PELUNASAN = "MASTER_PELUNASAN";
  public static final String MASTER_PRODUK = "MASTER_PRODUK";
  public static final String MASTER_COA = "MASTER_COA";
  public static final String MASTER_TELLER = "MASTER_TELLER";
  public static final String MASTER_KREDIT = "MASTER_KREDIT";

  public static final String TELLER_SETORAN = "TELLER_SETORAN";
  public static final String TELLER_REVERSAL = "TELLER_REVERSAL";
  public static final String TELLER_PELUNASAN_DIPERCEPAT = "TELLER_PELUNASAN_DIPERCEPAT";

  public static final String NASABAH = "NASABAH";
  public static final String KREDIT = "KREDIT";
  public static final String DROPPING = "DROPPING";
  public static final String OTORISASI = "OTORISASI";
  public static final String AGUNAN = "AGUNAN";
  public static final String JADWAL = "JADWAL";

  public static final String PEMBUKUAN_COA = "PEMBUKUAN_COA";
  public static final String PEMBUKUAN_EOD = "PEMBUKUAN_EOD";
  public static final String PEMBUKUAN_JURNAL = "PEMBUKUAN_JURNAL";
  public static final String PEMBUKUAN_GL = "PEMBUKUAN_GL";

  public static final String COLLECTION_JTO = "COLLECTION_JTO";
  public static final String COLLECTION_KOLEK = "COLLECTION_KOLEK";
  /** @deprecated PTP dibatalkan — bayar via Teller; tidak lagi di ASSIGNABLE. */
  @Deprecated
  public static final String COLLECTION_PTP = "COLLECTION_PTP";

  public static final String LAPORAN = "LAPORAN";
  public static final String NOTIFIKASI = "NOTIFIKASI";
  public static final String BANTUAN = "BANTUAN";
  public static final String LOG_AKTIVITAS = "LOG_AKTIVITAS";

  public static final List<String> ASSIGNABLE = List.of(
      SETTING_USER,
      SETTING_MENU,
      SETTING_HAK,
      SETTING_LIMIT_USER,
      SETTING_PENOMORAN,
      MASTER_AUTO_DEBET,
      MASTER_JADWAL_KREDIT,
      MASTER_HARI_LIBUR,
      MASTER_KOLEKTIBILITAS,
      MASTER_PELUNASAN,
      MASTER_PRODUK,
      MASTER_COA,
      MASTER_TELLER,
      MASTER_KREDIT,
      TELLER_SETORAN,
      TELLER_REVERSAL,
      TELLER_PELUNASAN_DIPERCEPAT,
      NASABAH,
      KREDIT,
      DROPPING,
      OTORISASI,
      AGUNAN,
      JADWAL,
      PEMBUKUAN_COA,
      PEMBUKUAN_EOD,
      PEMBUKUAN_JURNAL,
      PEMBUKUAN_GL,
      COLLECTION_JTO,
      COLLECTION_KOLEK,
      LAPORAN,
      NOTIFIKASI,
      BANTUAN,
      LOG_AKTIVITAS);

  public static final Set<String> ASSIGNABLE_SET = Set.copyOf(ASSIGNABLE);

  private MenuCodes() {
  }

  public static boolean isAssignable(String menuCode) {
    return menuCode != null && ASSIGNABLE_SET.contains(menuCode);
  }
}
