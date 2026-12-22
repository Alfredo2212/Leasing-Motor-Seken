package com.motokredit.access;

import java.util.Set;

/**
 * Kelas laporan Master Laporan (Cabang §17.3 / playbook PHASE 15.2).
 *
 * <p>Scope DB = satu set cabang per user (bukan matrix per key). Kunci di sini = klasifikasi
 * laporan/list yang wajib memakai scope tersebut.
 */
public final class LaporanScopeKeys {

  /** Pesan UI §18.2 saat scope kosong. */
  public static final String MSG_SCOPE_KOSONG =
      "Scope laporan belum diatur. Minta Super Admin mengaktifkan cabang di Master → Master Laporan.";

  /** BEBAS — tidak dipotong Master Laporan (semua CIF). */
  public static final String BEBAS_LAPORAN_NASABAH = MenuCodes.LAPORAN_NASABAH;

  /**
   * TERBATAS — short keys spek §17.3 (+ Collector full menu_code). Dipakai dokumentasi/resolver
   * helper; persistensi tetap hanya {@code user_laporan_scope(user_id, kode_cabang)}.
   */
  public static final Set<String> TERBATAS =
      Set.of(
          "NERACA",
          "LABA_RUGI",
          "BUKU_BESAR",
          "JURNAL",
          "NOMINATIF_KREDIT",
          "ANGSURAN",
          "TRANSAKSI",
          "INVENTARIS",
          "BDD",
          "AGUNAN",
          "KEHADIRAN",
          "PERSEDIAAN",
          "KAS_KASANAH",
          "LAPORAN_COLLECTOR");

  /** Menu codes runtime yang masuk kelas TERBATAS. */
  public static final Set<String> TERBATAS_MENU_CODES =
      Set.of(
          MenuCodes.LAPORAN_NERACA,
          MenuCodes.LAPORAN_LABA_RUGI,
          MenuCodes.LAPORAN_BUKU_BESAR,
          MenuCodes.LAPORAN_JURNAL,
          MenuCodes.LAPORAN_NOMINATIF_KREDIT,
          MenuCodes.LAPORAN_ANGSURAN,
          MenuCodes.LAPORAN_TRANSAKSI,
          MenuCodes.LAPORAN_INVENTARIS,
          MenuCodes.LAPORAN_BDD,
          MenuCodes.LAPORAN_AGUNAN,
          MenuCodes.LAPORAN_KEHADIRAN,
          MenuCodes.LAPORAN_PERSEDIAAN,
          MenuCodes.LAPORAN_KAS_KASANAH,
          MenuCodes.LAPORAN_COLLECTOR,
          MenuCodes.KREDIT,
          MenuCodes.DROPPING,
          MenuCodes.AGUNAN,
          MenuCodes.PEMBUKUAN_RINCIAN_ABA);

  private LaporanScopeKeys() {}

  public static boolean isBebas(String menuCode) {
    return BEBAS_LAPORAN_NASABAH.equals(menuCode) || MenuCodes.NASABAH.equals(menuCode);
  }

  public static boolean isTerbatasMenu(String menuCode) {
    return menuCode != null && TERBATAS_MENU_CODES.contains(menuCode);
  }
}
