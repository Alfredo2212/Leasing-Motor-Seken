import type { HelpGuide } from '../types'
import { filterVisibleGuides } from '../visibility'
import { AGUNAN_GUIDE } from './agunan'
import { AKTIFKAN_MENU_GUIDE } from './aktifkan-menu'
import { BACKUP_DATABASE_GUIDE } from './backup-database'
import { BACKUP_UPLOADS_GUIDE } from './backup-uploads'
import { BDD_GUIDE } from './bdd'
import { CARA_PAKAI_PUSAT_BANTUAN_GUIDE } from './cara-pakai-pusat-bantuan'
import { DASHBOARD_GUIDE } from './dashboard'
import { DROPPING_GUIDE } from './dropping'
import { EOD_GUIDE } from './eod'
import { RESTORE_DATABASE_GUIDE } from './restore-database'
import { RESTORE_UPLOADS_GUIDE } from './restore-uploads'
import { HAK_OTORISASI_GUIDE } from './hak-otorisasi'
import { INVENTARIS_GUIDE } from './inventaris'
import { KEAMANAN_GUIDE } from './keamanan'
import { KOLOM_LAPORAN_GUIDE } from './kolom-laporan'
import { KREDIT_GUIDE } from './kredit'
import { LIMIT_TRANSAKSI_GUIDE } from './limit-transaksi'
import { LISENSI_GUIDE } from './lisensi'
import { JADWAL_GUIDE } from './jadwal'
import { LAPORAN_PERSEDIAAN_GUIDE } from './laporan-persediaan'
import { LAPORAN_KAS_KASANAH_GUIDE } from './laporan-kas-kasanah'
import { LOG_BACKEND_GUIDE } from './log-backend'
import { LOG_DATABASE_GUIDE } from './log-database'
import { LOG_INTERFACE_GUIDE } from './log-interface'
import { LAPORAN_AGUNAN_GUIDE } from './laporan-agunan'
import { LAPORAN_ANGSURAN_GUIDE } from './laporan-angsuran'
import { LAPORAN_BDD_GUIDE } from './laporan-bdd'
import { LAPORAN_BUKU_BESAR_GUIDE } from './laporan-buku-besar'
import { LAPORAN_INVENTARIS_GUIDE } from './laporan-inventaris'
import { LAPORAN_JURNAL_GUIDE } from './laporan-jurnal'
import { LAPORAN_LABA_RUGI_GUIDE } from './laporan-laba-rugi'
import { LAPORAN_NASABAH_GUIDE } from './laporan-nasabah'
import { LAPORAN_NERACA_GUIDE } from './laporan-neraca'
import { LAPORAN_NOMINATIF_KREDIT_GUIDE } from './laporan-nominatif-kredit'
import { LAPORAN_TRANSAKSI_GUIDE } from './laporan-transaksi'
import { MASTER_KREDIT_GUIDE } from './master-kredit'
import { MASTER_OPERASIONAL_GUIDE } from './master-operasional'
import { MASTER_PEMBUKUAN_GUIDE } from './master-pembukuan'
import { MASTER_TRANSAKSI_GUIDE } from './master-transaksi'
import { NASABAH_GUIDE } from './nasabah'
import { OTORISASI_INBOX_GUIDE } from './otorisasi-inbox'
import { OTORISASI_OUTBOX_GUIDE } from './otorisasi-outbox'
import { OTORISASI_PENDING_GUIDE } from './otorisasi-pending'
import { PELUNASAN_GUIDE } from './pelunasan'
import { PERSEDIAAN_GUIDE } from './persediaan'
import { PENGATURAN_SISTEM_GUIDE } from './pengaturan-sistem'
import { PENGGUNA_AKSES_GUIDE } from './pengguna-akses'
import { PARAMETER_SCORING_GUIDE } from './parameter-scoring'
import { PENOMORAN_GUIDE } from './penomoran'
import { RINCIAN_ABA_GUIDE } from './rincian-aba'
import { SCORING_GUIDE } from './scoring'
import { SURAT_PK_GUIDE } from './surat-pk'
import { MAPPING_SURAT_PK_GUIDE } from './mapping-surat-pk'
import { TRANSAKSI_BIAYA_GUIDE } from './transaksi-biaya'
import { TRANSAKSI_KAS_KASANAH_GUIDE } from './transaksi-kas-kasanah'
import { TRANSAKSI_LEDGER_LOKAL_GUIDE } from './transaksi-ledger-lokal'
import { TRANSAKSI_PEMINDAHBUKUAN_GUIDE } from './transaksi-pemindahbukuan'
import { TRANSAKSI_PENARIKAN_GUIDE } from './transaksi-penarikan'
import { TRANSAKSI_PENDAPATAN_GUIDE } from './transaksi-pendapatan'
import { TRANSAKSI_REVERSAL_GUIDE } from './transaksi-reversal'
import { TRANSAKSI_SETORAN_GUIDE } from './transaksi-setoran'

/** Full help catalog. Only published guides live here; grow one-by-one with the checklist. */
export const HELP_CATALOG: HelpGuide[] = [
  DASHBOARD_GUIDE,
  PENGATURAN_SISTEM_GUIDE,
  PENGGUNA_AKSES_GUIDE,
  AKTIFKAN_MENU_GUIDE,
  HAK_OTORISASI_GUIDE,
  LIMIT_TRANSAKSI_GUIDE,
  KEAMANAN_GUIDE,
  PENOMORAN_GUIDE,
  LISENSI_GUIDE,
  KOLOM_LAPORAN_GUIDE,
  MASTER_OPERASIONAL_GUIDE,
  MASTER_PEMBUKUAN_GUIDE,
  MASTER_TRANSAKSI_GUIDE,
  MASTER_KREDIT_GUIDE,
  PARAMETER_SCORING_GUIDE,
  TRANSAKSI_SETORAN_GUIDE,
  TRANSAKSI_PENARIKAN_GUIDE,
  TRANSAKSI_PEMINDAHBUKUAN_GUIDE,
  TRANSAKSI_PENDAPATAN_GUIDE,
  TRANSAKSI_BIAYA_GUIDE,
  TRANSAKSI_KAS_KASANAH_GUIDE,
  TRANSAKSI_LEDGER_LOKAL_GUIDE,
  TRANSAKSI_REVERSAL_GUIDE,
  NASABAH_GUIDE,
  KREDIT_GUIDE,
  DROPPING_GUIDE,
  AGUNAN_GUIDE,
  JADWAL_GUIDE,
  PELUNASAN_GUIDE,
  SCORING_GUIDE,
  SURAT_PK_GUIDE,
  MAPPING_SURAT_PK_GUIDE,
  OTORISASI_PENDING_GUIDE,
  OTORISASI_INBOX_GUIDE,
  OTORISASI_OUTBOX_GUIDE,
  RINCIAN_ABA_GUIDE,
  INVENTARIS_GUIDE,
  BDD_GUIDE,
  PERSEDIAAN_GUIDE,
  LAPORAN_PERSEDIAAN_GUIDE,
  LAPORAN_KAS_KASANAH_GUIDE,
  LAPORAN_JURNAL_GUIDE,
  LAPORAN_BUKU_BESAR_GUIDE,
  LAPORAN_ANGSURAN_GUIDE,
  LAPORAN_NOMINATIF_KREDIT_GUIDE,
  LAPORAN_NASABAH_GUIDE,
  LAPORAN_AGUNAN_GUIDE,
  LAPORAN_TRANSAKSI_GUIDE,
  LAPORAN_NERACA_GUIDE,
  LAPORAN_LABA_RUGI_GUIDE,
  LAPORAN_INVENTARIS_GUIDE,
  LAPORAN_BDD_GUIDE,
  LOG_INTERFACE_GUIDE,
  LOG_DATABASE_GUIDE,
  LOG_BACKEND_GUIDE,
  EOD_GUIDE,
  BACKUP_DATABASE_GUIDE,
  RESTORE_DATABASE_GUIDE,
  BACKUP_UPLOADS_GUIDE,
  RESTORE_UPLOADS_GUIDE,
  CARA_PAKAI_PUSAT_BANTUAN_GUIDE,
].sort((a, b) => a.order - b.order)

export function getHelpGuide(id: string): HelpGuide | undefined {
  return HELP_CATALOG.find((g) => g.id === id)
}

/** Guides visible to the current user. See `filterVisibleGuides`. */
export function listVisibleGuides(
  menus: string[] | undefined,
  sa: boolean | undefined,
  activeModules: readonly string[],
): HelpGuide[] {
  return filterVisibleGuides(HELP_CATALOG, menus, sa, activeModules)
}
