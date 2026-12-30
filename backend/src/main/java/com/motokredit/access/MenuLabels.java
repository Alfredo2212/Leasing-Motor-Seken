package com.motokredit.access;

import java.util.Map;

/** Label tampilan menu (Bahasa Indonesia) — terpisah dari menu_code penyimpanan. */
public final class MenuLabels {

  private static final Map<String, String> LABELS =
      Map.ofEntries(
          Map.entry(MenuCodes.SETTING_USER, "Setting / Pengguna & Akses"),
          Map.entry(MenuCodes.SETTING_MENU, "Setting / Aktifkan Menu"),
          Map.entry(MenuCodes.SETTING_HAK, "Setting / Hak Otorisasi"),
          Map.entry(MenuCodes.SETTING_LIMIT_USER, "Setting / Limit Transaksi"),
          Map.entry(MenuCodes.SETTING_PENOMORAN, "Setting / Penomoran"),
          Map.entry(MenuCodes.SETTING_SISTEM, "Setting / Pengaturan Sistem"),
          Map.entry(MenuCodes.SETTING_KOLOM_LAPORAN, "Setting / Kolom Laporan"),
          Map.entry(MenuCodes.SETTING_LISENSI, "Setting / Lisensi"),
          Map.entry(MenuCodes.SETTING_JADWAL_OTOMATISASI, "Setting / Jadwal Otomatisasi"),
          Map.entry(MenuCodes.SETTING_MODEL_AI_FOTO_AGUNAN, "Setting / Model AI Foto Agunan"),
          Map.entry(MenuCodes.SETTING_SMTP, "Setting / SMTP"),
          Map.entry(MenuCodes.MASTER_OPERASIONAL, "Master / Master Operasional"),
          Map.entry(MenuCodes.MASTER_OPERASIONAL_KEHADIRAN, "Master / Kehadiran"),
          Map.entry(MenuCodes.MASTER_PEMBUKUAN, "Master / Master Pembukuan"),
          Map.entry(MenuCodes.MASTER_TRANSAKSI, "Master / Master Transaksi"),
          Map.entry(MenuCodes.MASTER_KREDIT, "Master / Master Kredit"),
          Map.entry(MenuCodes.MASTER_PENGAJUAN_KR, "Master / Master Pengajuan Kredit"),
          Map.entry(MenuCodes.MASTER_LAINNYA, "Master / Master Lainnya"),
          Map.entry(MenuCodes.MASTER_SCORING, "Master / Parameter Scoring"),
          Map.entry(MenuCodes.MASTER_LAPORAN, "Master / Master Laporan"),
          Map.entry(MenuCodes.PENGAJUAN_BAP, "Pengajuan Kredit / BAP"),
          Map.entry(MenuCodes.PENGAJUAN_DENAH, "Pengajuan Kredit / Denah Lokasi"),
          Map.entry(MenuCodes.PENGAJUAN_CHECKLIST, "Pengajuan Kredit / Checklist Kredit"),
          Map.entry(MenuCodes.PENGAJUAN_SCORING, "Pengajuan Kredit / Scoring"),
          Map.entry(MenuCodes.PENGAJUAN_SURAT_PK, "Pengajuan Kredit / Surat PK"),
          Map.entry(MenuCodes.TRANSAKSI_SETORAN, "Transaksi / Transaksi Setoran"),
          Map.entry(MenuCodes.TRANSAKSI_PENARIKAN, "Transaksi / Transaksi Penarikan"),
          Map.entry(MenuCodes.TRANSAKSI_PEMINDAHBUKUAN, "Transaksi / Transaksi Pemindahbukuan"),
          Map.entry(MenuCodes.TRANSAKSI_PENDAPATAN, "Transaksi / Transaksi Pendapatan"),
          Map.entry(MenuCodes.TRANSAKSI_BIAYA, "Transaksi / Transaksi Biaya"),
          Map.entry(MenuCodes.TRANSAKSI_KAS_KASANAH, "Transaksi / Transaksi Kas Kasanah"),
          Map.entry(MenuCodes.TRANSAKSI_LEDGER_LOKAL, "Transaksi / Transaksi Ledger Lokal"),
          Map.entry(MenuCodes.TRANSAKSI_REVERSAL, "Transaksi / Reversal Transaksi"),
          Map.entry(MenuCodes.TRANSAKSI_PELUNASAN_DIPERCEPAT, "Admin Kredit / Pelunasan Dipercepat"),
          // Parent label UI: dulu "Proses Pinjam" → "Admin Kredit" (menu_code tidak berubah).
          Map.entry(MenuCodes.NASABAH, "Admin Kredit / Nasabah"),
          Map.entry(MenuCodes.KREDIT, "Admin Kredit / Kredit"),
          Map.entry(MenuCodes.DROPPING, "Admin Kredit / Dropping"),
          Map.entry(MenuCodes.OTORISASI_INBOX, "Otorisasi / Inbox Otorisasi"),
          Map.entry(MenuCodes.OTORISASI_OUTBOX, "Otorisasi / Outbox Otorisasi"),
          Map.entry(MenuCodes.AGUNAN, "Admin Kredit / Agunan"),
          Map.entry(MenuCodes.JADWAL, "Admin Kredit / Jadwal Angsuran"),
          Map.entry(MenuCodes.LAPORAN_JURNAL, "Pelaporan / Laporan Jurnal"),
          Map.entry(MenuCodes.LAPORAN_BUKU_BESAR, "Pelaporan / Laporan Buku Besar"),
          Map.entry(MenuCodes.LAPORAN_ANGSURAN, "Pelaporan / Laporan Angsuran"),
          Map.entry(MenuCodes.LAPORAN_NOMINATIF_KREDIT, "Pelaporan / Laporan Nominatif Kredit"),
          Map.entry(MenuCodes.LAPORAN_NASABAH, "Pelaporan / Laporan Nasabah"),
          Map.entry(MenuCodes.LAPORAN_AGUNAN, "Pelaporan / Laporan Agunan"),
          Map.entry(MenuCodes.LAPORAN_TRANSAKSI, "Pelaporan / Laporan Transaksi"),
          Map.entry(MenuCodes.LAPORAN_NERACA, "Pelaporan / Laporan Neraca"),
          Map.entry(MenuCodes.LAPORAN_LABA_RUGI, "Pelaporan / Laporan Laba Rugi"),
          Map.entry(MenuCodes.LAPORAN_INVENTARIS, "Pelaporan / Laporan Inventaris"),
          Map.entry(MenuCodes.LAPORAN_BDD, "Pelaporan / Laporan BDD"),
          Map.entry(MenuCodes.LAPORAN_PERSEDIAAN, "Pelaporan / Laporan Persediaan"),
          Map.entry(MenuCodes.LAPORAN_KAS_KASANAH, "Pelaporan / Laporan Kas Kasanah"),
          Map.entry(MenuCodes.LAPORAN_KEHADIRAN, "Pelaporan / Laporan Kehadiran"),
          Map.entry(MenuCodes.LAPORAN_COLLECTOR, "Pelaporan / Laporan Collector"),
          Map.entry(MenuCodes.EOD, "End of Day / Start of Day"),
          Map.entry(MenuCodes.EDGE_ABSENSI, "Menu Edge / Absensi"),
          Map.entry(MenuCodes.EDGE_BAP, "Menu Edge / BAP"),
          Map.entry(MenuCodes.EDGE_COLLECTOR, "Menu Edge / Collector"),
          Map.entry(MenuCodes.EDGE_OTORISASI, "Menu Edge / Otorisasi"),
          Map.entry(MenuCodes.PEMBUKUAN_RINCIAN_ABA, "Pembukuan / Rincian ABA"),
          Map.entry(MenuCodes.PEMBUKUAN_INVENTARIS, "Pembukuan / Inventaris"),
          Map.entry(MenuCodes.PEMBUKUAN_BDD, "Pembukuan / BDD"),
          Map.entry(MenuCodes.PEMBUKUAN_PERSEDIAAN, "Pembukuan / Persediaan"),
          Map.entry(MenuCodes.BACKUP_DATABASE, "Backup & Restore / Backup Database"),
          Map.entry(MenuCodes.BACKUP_RESTORE_DATABASE, "Backup & Restore / Restore Database"),
          Map.entry(MenuCodes.BACKUP_UPLOADS, "Backup & Restore / Backup Uploads"),
          Map.entry(MenuCodes.BACKUP_RESTORE_UPLOADS, "Backup & Restore / Restore Uploads"),
          Map.entry(MenuCodes.AUDIT_LOG_INTERFACE, "Audit / Log Interface"),
          Map.entry(MenuCodes.AUDIT_LOG_DATABASE, "Audit / Log Database"),
          Map.entry(MenuCodes.AUDIT_LOG_BACKEND, "Audit / Log Backend"),
          Map.entry(MenuCodes.NOTIFIKASI, "Notifikasi (header)"),
          Map.entry(MenuCodes.BANTUAN, "Bantuan"));

  private MenuLabels() {
  }

  public static String labelOf(String menuCode) {
    if (menuCode == null || menuCode.isBlank()) {
      return "";
    }
    return LABELS.getOrDefault(menuCode, menuCode);
  }
}
