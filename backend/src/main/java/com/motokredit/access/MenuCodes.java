package com.motokredit.access;

import com.motokredit.addon.AddonModules;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Katalog menu_code assignable (blueprint §7.3; EDGE §99 / playbook PHASE 2.0).
 * DASHBOARD selalu tersedia setelah login — tidak perlu di checklist.
 *
 * <p><b>Tabel nama EDGE (satu sumber — jangan hardcode string lain):</b>
 *
 * <pre>
 * CORE menus (gate lisensi EDGE §0.0 D — hide tanpa entitlement):
 *   PENGAJUAN_BAP, PENGAJUAN_DENAH,
 *   MASTER_PENGAJUAN_KR, MASTER_LAINNYA, MASTER_OPERASIONAL_KEHADIRAN,
 *   LAPORAN_KEHADIRAN, LAPORAN_COLLECTOR,
 *   SETTING_LISENSI, SETTING_JADWAL_OTOMATISASI,
 *   SETTING_MODEL_AI_FOTO_AGUNAN, SETTING_SMTP
 *
 * CORE menus (TIDAK di-gate EDGE — tetap CORE):
 *   PENGAJUAN_CHECKLIST, PENGAJUAN_SCORING, MASTER_SCORING
 *
 * Menu Edge grants (assignable user di tab Menu Edge — PHASE 2.4; bukan checklist CORE):
 *   EDGE_ABSENSI, EDGE_BAP, EDGE_COLLECTOR, EDGE_OTORISASI
 *
 * Setting keys (bukan menu_code) → {@link com.motokredit.edge.EdgeSettingKeys}
 * Flag user Akses Edge → {@link com.motokredit.edge.EdgeUserFlags}
 * </pre>
 */
public final class MenuCodes {

  public static final String DASHBOARD = "DASHBOARD";

  public static final String SETTING_USER = "SETTING_USER";
  public static final String SETTING_MENU = "SETTING_MENU";
  public static final String SETTING_HAK = "SETTING_HAK";
  public static final String SETTING_LIMIT_USER = "SETTING_LIMIT_USER";
  public static final String SETTING_PENOMORAN = "SETTING_PENOMORAN";
  public static final String SETTING_SISTEM = "SETTING_SISTEM";
  public static final String SETTING_KOLOM_LAPORAN = "SETTING_KOLOM_LAPORAN";

  /** Pengaturan → Lisensi (tab CORE|EDGE|BRANCH). */
  public static final String SETTING_LISENSI = "SETTING_LISENSI";
  /** Jadwal Otomatisasi sync Edge (bukan JADWAL angsuran). */
  public static final String SETTING_JADWAL_OTOMATISASI = "SETTING_JADWAL_OTOMATISASI";
  /** Model AI Foto Agunan (setting + train). */
  public static final String SETTING_MODEL_AI_FOTO_AGUNAN = "SETTING_MODEL_AI_FOTO_AGUNAN";
  /** Pengaturan SMTP (email Edge / notifikasi). */
  public static final String SETTING_SMTP = "SETTING_SMTP";

  public static final String MASTER_OPERASIONAL = "MASTER_OPERASIONAL";
  /** Kehadiran di bawah Master Operasional — gate EDGE terpisah dari hari libur dll. */
  public static final String MASTER_OPERASIONAL_KEHADIRAN = "MASTER_OPERASIONAL_KEHADIRAN";
  public static final String MASTER_PEMBUKUAN = "MASTER_PEMBUKUAN";
  public static final String MASTER_TRANSAKSI = "MASTER_TRANSAKSI";
  public static final String MASTER_KREDIT = "MASTER_KREDIT";
  /** Master Pengajuan Kredit (parameter BAP/denah dll.) — gate EDGE. */
  public static final String MASTER_PENGAJUAN_KR = "MASTER_PENGAJUAN_KR";
  /** Master Lainnya (Collector + Otorisasi Email Edge) — gate EDGE. */
  public static final String MASTER_LAINNYA = "MASTER_LAINNYA";
  /** Master Parameter Scoring — tetap CORE (Scoring jalan tanpa lisensi EDGE). */
  public static final String MASTER_SCORING = "MASTER_SCORING";
  /**
   * Master Laporan — scope cabang TERBATAS (Cabang §17 / PHASE 15.2). <b>SA only</b>; tidak di
   * checklist Aktifkan Menu non-SA.
   */
  public static final String MASTER_LAPORAN = "MASTER_LAPORAN";

  /** Menu yang hanya SA (bukan ASSIGNABLE checklist). */
  public static final List<String> SA_ONLY = List.of(MASTER_LAPORAN);

  public static final Set<String> SA_ONLY_SET = Set.copyOf(SA_ONLY);

  /**
   * Pengajuan Kredit — BAP (gate EDGE). Checklist / Scoring tetap CORE (tidak di-gate).
   * Denah Lokasi = gate EDGE.
   */
  public static final String PENGAJUAN_BAP = "PENGAJUAN_BAP";
  public static final String PENGAJUAN_DENAH = "PENGAJUAN_DENAH";
  public static final String PENGAJUAN_CHECKLIST = "PENGAJUAN_CHECKLIST";
  public static final String PENGAJUAN_SCORING = "PENGAJUAN_SCORING";
  /** Surat PK — hanya aktif bila modul add-on SURAT_PK aktif. */
  public static final String PENGAJUAN_SURAT_PK = "PENGAJUAN_SURAT_PK";

  public static final String TRANSAKSI_SETORAN = "TRANSAKSI_SETORAN";
  public static final String TRANSAKSI_PENARIKAN = "TRANSAKSI_PENARIKAN";
  public static final String TRANSAKSI_PEMINDAHBUKUAN = "TRANSAKSI_PEMINDAHBUKUAN";
  public static final String TRANSAKSI_PENDAPATAN = "TRANSAKSI_PENDAPATAN";
  public static final String TRANSAKSI_BIAYA = "TRANSAKSI_BIAYA";
  public static final String TRANSAKSI_KAS_KASANAH = "TRANSAKSI_KAS_KASANAH";
  public static final String TRANSAKSI_LEDGER_LOKAL = "TRANSAKSI_LEDGER_LOKAL";
  public static final String TRANSAKSI_REVERSAL = "TRANSAKSI_REVERSAL";
  public static final String TRANSAKSI_PELUNASAN_DIPERCEPAT = "TRANSAKSI_PELUNASAN_DIPERCEPAT";

  /**
   * @deprecated PHASE 18.1 wipe — Manual Debet dihapus dari produk (CORE §0 no.42h). Histori
   *     alokasi {@code MANUAL_DEBET} tetap dilabel di laporan.
   */
  @Deprecated
  public static final String MANUAL_DEBET_ANGSURAN = "MANUAL_DEBET_ANGSURAN";

  public static final String NASABAH = "NASABAH";
  public static final String KREDIT = "KREDIT";
  public static final String DROPPING = "DROPPING";
  /** @deprecated diganti OTORISASI_PENDING / INBOX / OUTBOX — masih dibaca untuk migrasi. */
  @Deprecated
  public static final String OTORISASI = "OTORISASI";
  public static final String OTORISASI_PENDING = "OTORISASI_PENDING";
  public static final String OTORISASI_INBOX = "OTORISASI_INBOX";
  public static final String OTORISASI_OUTBOX = "OTORISASI_OUTBOX";
  public static final String AGUNAN = "AGUNAN";
  public static final String JADWAL = "JADWAL";

  public static final String LAPORAN_JURNAL = "LAPORAN_JURNAL";
  public static final String LAPORAN_BUKU_BESAR = "LAPORAN_BUKU_BESAR";
  public static final String LAPORAN_ANGSURAN = "LAPORAN_ANGSURAN";
  public static final String LAPORAN_NOMINATIF_KREDIT = "LAPORAN_NOMINATIF_KREDIT";
  public static final String LAPORAN_NASABAH = "LAPORAN_NASABAH";
  public static final String LAPORAN_AGUNAN = "LAPORAN_AGUNAN";
  public static final String LAPORAN_TRANSAKSI = "LAPORAN_TRANSAKSI";
  public static final String LAPORAN_NERACA = "LAPORAN_NERACA";
  public static final String LAPORAN_LABA_RUGI = "LAPORAN_LABA_RUGI";
  public static final String LAPORAN_INVENTARIS = "LAPORAN_INVENTARIS";
  public static final String LAPORAN_BDD = "LAPORAN_BDD";
  /** Pelaporan / Laporan Persediaan. */
  public static final String LAPORAN_PERSEDIAAN = "LAPORAN_PERSEDIAAN";
  /** Pelaporan / Laporan Kas Kasanah (denominasi). */
  public static final String LAPORAN_KAS_KASANAH = "LAPORAN_KAS_KASANAH";
  /** Laporan Kehadiran — gate EDGE. */
  public static final String LAPORAN_KEHADIRAN = "LAPORAN_KEHADIRAN";
  /** Laporan Collector — gate EDGE. */
  public static final String LAPORAN_COLLECTOR = "LAPORAN_COLLECTOR";

  /** End of Day — menu khusus di luar parent Pelaporan. */
  public static final String EOD = "EOD";

  /**
   * Menu Edge grants (push ke Edge; checklist di tab Menu Edge — PHASE 2.4).
   * Bukan bagian {@link #ASSIGNABLE} CORE.
   */
  public static final String EDGE_ABSENSI = "EDGE_ABSENSI";
  public static final String EDGE_BAP = "EDGE_BAP";
  public static final String EDGE_COLLECTOR = "EDGE_COLLECTOR";
  public static final String EDGE_OTORISASI = "EDGE_OTORISASI";

  /** Kode Menu Edge yang boleh di-assign ke user (default OFF saat seed 2.4). */
  public static final List<String> EDGE_ASSIGNABLE =
      List.of(EDGE_ABSENSI, EDGE_BAP, EDGE_COLLECTOR, EDGE_OTORISASI);

  public static final Set<String> EDGE_ASSIGNABLE_SET = Set.copyOf(EDGE_ASSIGNABLE);

  /**
   * Menu CORE yang di-hide + API ditolak tanpa lisensi EDGE (EDGE §0.0 D). Checklist/Scoring
   * sengaja tidak termasuk.
   */
  public static final List<String> EDGE_LICENSED_MENUS =
      List.of(
          PENGAJUAN_BAP,
          PENGAJUAN_DENAH,
          MASTER_PENGAJUAN_KR,
          MASTER_LAINNYA,
          MASTER_OPERASIONAL_KEHADIRAN,
          LAPORAN_KEHADIRAN,
          LAPORAN_COLLECTOR,
          SETTING_JADWAL_OTOMATISASI,
          SETTING_MODEL_AI_FOTO_AGUNAN,
          SETTING_SMTP);

  public static final Set<String> EDGE_LICENSED_MENUS_SET = Set.copyOf(EDGE_LICENSED_MENUS);

  /** Menu add-on → kode modul yang membukanya. Disembunyikan bila modul mati. */
  public static final Map<String, String> ADDON_MENUS =
      Map.of(PENGAJUAN_SURAT_PK, AddonModules.SURAT_PK);

  /** Pembukuan / Rincian ABA (Tabungan v1). */
  public static final String PEMBUKUAN_RINCIAN_ABA = "PEMBUKUAN_RINCIAN_ABA";

  /** Pembukuan / Transaksi Inventaris. */
  public static final String PEMBUKUAN_INVENTARIS = "PEMBUKUAN_INVENTARIS";

  /** Pembukuan / Transaksi BDD. */
  public static final String PEMBUKUAN_BDD = "PEMBUKUAN_BDD";

  /** Pembukuan / Persediaan (Kendaraan | Lainnya). */
  public static final String PEMBUKUAN_PERSEDIAAN = "PEMBUKUAN_PERSEDIAAN";

  /** @deprecated diganti LAPORAN_* / EOD — masih dibaca untuk migrasi. */
  @Deprecated
  public static final String PEMBUKUAN_COA = "PEMBUKUAN_COA";
  /** @deprecated diganti {@link #EOD}. */
  @Deprecated
  public static final String PEMBUKUAN_EOD = "PEMBUKUAN_EOD";
  /** @deprecated diganti {@link #LAPORAN_JURNAL}. */
  @Deprecated
  public static final String PEMBUKUAN_JURNAL = "PEMBUKUAN_JURNAL";
  /** @deprecated diganti {@link #LAPORAN_BUKU_BESAR}. */
  @Deprecated
  public static final String PEMBUKUAN_GL = "PEMBUKUAN_GL";

  /** @deprecated diganti {@link #LAPORAN_ANGSURAN}. */
  @Deprecated
  public static final String COLLECTION_JTO = "COLLECTION_JTO";
  /** @deprecated diganti {@link #LAPORAN_ANGSURAN}. */
  @Deprecated
  public static final String COLLECTION_KOLEK = "COLLECTION_KOLEK";
  /** @deprecated PTP dibatalkan — bayar via Transaksi; tidak lagi di ASSIGNABLE. */
  @Deprecated
  public static final String COLLECTION_PTP = "COLLECTION_PTP";

  /** @deprecated diganti menu Pelaporan granular. */
  @Deprecated
  public static final String LAPORAN = "LAPORAN";

  public static final String NOTIFIKASI = "NOTIFIKASI";
  public static final String BANTUAN = "BANTUAN";
  /** @deprecated diganti AUDIT_LOG_INTERFACE / DATABASE / BACKEND — masih dibaca untuk migrasi. */
  @Deprecated
  public static final String LOG_AKTIVITAS = "LOG_AKTIVITAS";

  /** Backup & Restore — placeholder menu (trial mode message only). */
  public static final String BACKUP_DATABASE = "BACKUP_DATABASE";
  public static final String BACKUP_RESTORE_DATABASE = "BACKUP_RESTORE_DATABASE";
  public static final String BACKUP_UPLOADS = "BACKUP_UPLOADS";
  public static final String BACKUP_RESTORE_UPLOADS = "BACKUP_RESTORE_UPLOADS";

  /** Hub non-assignable (seperti parent Setting/Otorisasi) — tidak di checklist. */
  public static final String AUDIT = "AUDIT";
  public static final String AUDIT_LOG_INTERFACE = "AUDIT_LOG_INTERFACE";
  public static final String AUDIT_LOG_DATABASE = "AUDIT_LOG_DATABASE";
  public static final String AUDIT_LOG_BACKEND = "AUDIT_LOG_BACKEND";

  public static final List<String> ASSIGNABLE = List.of(
      SETTING_SISTEM,
      SETTING_USER,
      SETTING_MENU,
      SETTING_HAK,
      SETTING_LIMIT_USER,
      SETTING_PENOMORAN,
      SETTING_KOLOM_LAPORAN,
      SETTING_LISENSI,
      SETTING_JADWAL_OTOMATISASI,
      SETTING_MODEL_AI_FOTO_AGUNAN,
      SETTING_SMTP,
      MASTER_OPERASIONAL,
      MASTER_OPERASIONAL_KEHADIRAN,
      MASTER_PEMBUKUAN,
      MASTER_TRANSAKSI,
      MASTER_KREDIT,
      MASTER_PENGAJUAN_KR,
      MASTER_LAINNYA,
      MASTER_SCORING,
      PENGAJUAN_BAP,
      PENGAJUAN_DENAH,
      PENGAJUAN_CHECKLIST,
      PENGAJUAN_SCORING,
      PENGAJUAN_SURAT_PK,
      TRANSAKSI_SETORAN,
      TRANSAKSI_PENARIKAN,
      TRANSAKSI_PEMINDAHBUKUAN,
      TRANSAKSI_PENDAPATAN,
      TRANSAKSI_BIAYA,
      TRANSAKSI_KAS_KASANAH,
      TRANSAKSI_LEDGER_LOKAL,
      TRANSAKSI_REVERSAL,
      TRANSAKSI_PELUNASAN_DIPERCEPAT,
      NASABAH,
      KREDIT,
      DROPPING,
      OTORISASI_PENDING,
      OTORISASI_INBOX,
      OTORISASI_OUTBOX,
      AGUNAN,
      JADWAL,
      LAPORAN_JURNAL,
      LAPORAN_BUKU_BESAR,
      LAPORAN_ANGSURAN,
      LAPORAN_NOMINATIF_KREDIT,
      LAPORAN_NASABAH,
      LAPORAN_AGUNAN,
      LAPORAN_TRANSAKSI,
      LAPORAN_NERACA,
      LAPORAN_LABA_RUGI,
      LAPORAN_INVENTARIS,
      LAPORAN_BDD,
      LAPORAN_PERSEDIAAN,
      LAPORAN_KAS_KASANAH,
      LAPORAN_KEHADIRAN,
      LAPORAN_COLLECTOR,
      EOD,
      PEMBUKUAN_RINCIAN_ABA,
      PEMBUKUAN_INVENTARIS,
      PEMBUKUAN_BDD,
      PEMBUKUAN_PERSEDIAAN,
      BACKUP_DATABASE,
      BACKUP_RESTORE_DATABASE,
      BACKUP_UPLOADS,
      BACKUP_RESTORE_UPLOADS,
      AUDIT_LOG_INTERFACE,
      AUDIT_LOG_DATABASE,
      AUDIT_LOG_BACKEND,
      NOTIFIKASI,
      BANTUAN);

  public static final Set<String> ASSIGNABLE_SET = Set.copyOf(ASSIGNABLE);

  private MenuCodes() {
  }

  public static boolean isAssignable(String menuCode) {
    return menuCode != null && ASSIGNABLE_SET.contains(menuCode);
  }

  public static boolean isSaOnly(String menuCode) {
    return menuCode != null && SA_ONLY_SET.contains(menuCode);
  }

  public static boolean isEdgeAssignable(String menuCode) {
    return menuCode != null && EDGE_ASSIGNABLE_SET.contains(menuCode);
  }

  /** Kode modul add-on untuk menu ini, atau null bila menu biasa. */
  public static String addonModuleOf(String menuCode) {
    return menuCode == null ? null : ADDON_MENUS.get(menuCode);
  }

  public static boolean requiresEdgeLicense(String menuCode) {
    return menuCode != null && EDGE_LICENSED_MENUS_SET.contains(menuCode);
  }
}
