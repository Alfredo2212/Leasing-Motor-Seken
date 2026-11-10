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
  public static final String SETTING_SISTEM = "SETTING_SISTEM";
  public static final String SETTING_KOLOM_LAPORAN = "SETTING_KOLOM_LAPORAN";

  public static final String MASTER_OPERASIONAL = "MASTER_OPERASIONAL";
  public static final String MASTER_PEMBUKUAN = "MASTER_PEMBUKUAN";
  public static final String MASTER_TRANSAKSI = "MASTER_TRANSAKSI";
  public static final String MASTER_KREDIT = "MASTER_KREDIT";

  /** Pengajuan Kredit — placeholder menu (BAP / Checklist / Scoring). */
  public static final String PENGAJUAN_BAP = "PENGAJUAN_BAP";
  public static final String PENGAJUAN_CHECKLIST = "PENGAJUAN_CHECKLIST";
  public static final String PENGAJUAN_SCORING = "PENGAJUAN_SCORING";

  public static final String TRANSAKSI_SETORAN = "TRANSAKSI_SETORAN";
  public static final String TRANSAKSI_PENARIKAN = "TRANSAKSI_PENARIKAN";
  public static final String TRANSAKSI_PEMINDAHBUKUAN = "TRANSAKSI_PEMINDAHBUKUAN";
  public static final String TRANSAKSI_PENDAPATAN = "TRANSAKSI_PENDAPATAN";
  public static final String TRANSAKSI_BIAYA = "TRANSAKSI_BIAYA";
  public static final String TRANSAKSI_KAS_KASANAH = "TRANSAKSI_KAS_KASANAH";
  public static final String TRANSAKSI_LEDGER_LOKAL = "TRANSAKSI_LEDGER_LOKAL";
  public static final String TRANSAKSI_REVERSAL = "TRANSAKSI_REVERSAL";
  public static final String TRANSAKSI_PELUNASAN_DIPERCEPAT = "TRANSAKSI_PELUNASAN_DIPERCEPAT";

  /** Admin Kredit — Manual Debet Angsuran (tanpa otorisasi). */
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

  /** End of Day — menu khusus di luar parent Pelaporan. */
  public static final String EOD = "EOD";

  /** Pembukuan / Rincian ABA (Tabungan v1). */
  public static final String PEMBUKUAN_RINCIAN_ABA = "PEMBUKUAN_RINCIAN_ABA";

  /** Pembukuan / Transaksi Inventaris. */
  public static final String PEMBUKUAN_INVENTARIS = "PEMBUKUAN_INVENTARIS";

  /** Pembukuan / Transaksi BDD. */
  public static final String PEMBUKUAN_BDD = "PEMBUKUAN_BDD";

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
      MASTER_OPERASIONAL,
      MASTER_PEMBUKUAN,
      MASTER_TRANSAKSI,
      MASTER_KREDIT,
      PENGAJUAN_BAP,
      PENGAJUAN_CHECKLIST,
      PENGAJUAN_SCORING,
      TRANSAKSI_SETORAN,
      TRANSAKSI_PENARIKAN,
      TRANSAKSI_PEMINDAHBUKUAN,
      TRANSAKSI_PENDAPATAN,
      TRANSAKSI_BIAYA,
      TRANSAKSI_KAS_KASANAH,
      TRANSAKSI_LEDGER_LOKAL,
      TRANSAKSI_REVERSAL,
      TRANSAKSI_PELUNASAN_DIPERCEPAT,
      MANUAL_DEBET_ANGSURAN,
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
      EOD,
      PEMBUKUAN_RINCIAN_ABA,
      PEMBUKUAN_INVENTARIS,
      PEMBUKUAN_BDD,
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
}
