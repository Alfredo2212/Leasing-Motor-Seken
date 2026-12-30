export type MenuCode =
  | 'SETTING_USER'
  | 'SETTING_MENU'
  | 'SETTING_HAK'
  | 'SETTING_LIMIT_USER'
  | 'SETTING_PENOMORAN'
  | 'SETTING_SISTEM'
  | 'SETTING_KOLOM_LAPORAN'
  | 'SETTING_LISENSI'
  | 'SETTING_JADWAL_OTOMATISASI'
  | 'SETTING_MODEL_AI_FOTO_AGUNAN'
  | 'SETTING_SMTP'
  | 'MASTER_OPERASIONAL'
  | 'MASTER_OPERASIONAL_KEHADIRAN'
  | 'MASTER_PEMBUKUAN'
  | 'MASTER_TRANSAKSI'
  | 'MASTER_KREDIT'
  | 'MASTER_PENGAJUAN_KR'
  | 'MASTER_LAINNYA'
  | 'MASTER_SCORING'
  | 'MASTER_LAPORAN'
  | 'PENGAJUAN_BAP'
  | 'PENGAJUAN_DENAH'
  | 'PENGAJUAN_CHECKLIST'
  | 'PENGAJUAN_SCORING'
  | 'PENGAJUAN_SURAT_PK'
  | 'TRANSAKSI_SETORAN'
  | 'TRANSAKSI_PENARIKAN'
  | 'TRANSAKSI_PEMINDAHBUKUAN'
  | 'TRANSAKSI_PENDAPATAN'
  | 'TRANSAKSI_BIAYA'
  | 'TRANSAKSI_KAS_KASANAH'
  | 'TRANSAKSI_LEDGER_LOKAL'
  | 'TRANSAKSI_REVERSAL'
  | 'TRANSAKSI_PELUNASAN_DIPERCEPAT'
  | 'NASABAH'
  | 'KREDIT'
  | 'DROPPING'
  | 'OTORISASI_PENDING'
  | 'OTORISASI_INBOX'
  | 'OTORISASI_OUTBOX'
  | 'AGUNAN'
  | 'JADWAL'
  | 'LAPORAN_JURNAL'
  | 'LAPORAN_BUKU_BESAR'
  | 'LAPORAN_ANGSURAN'
  | 'LAPORAN_NOMINATIF_KREDIT'
  | 'LAPORAN_NASABAH'
  | 'LAPORAN_AGUNAN'
  | 'LAPORAN_TRANSAKSI'
  | 'LAPORAN_NERACA'
  | 'LAPORAN_LABA_RUGI'
  | 'LAPORAN_INVENTARIS'
  | 'LAPORAN_BDD'
  | 'LAPORAN_PERSEDIAAN'
  | 'LAPORAN_KAS_KASANAH'
  | 'LAPORAN_KEHADIRAN'
  | 'LAPORAN_COLLECTOR'
  | 'EOD'
  | 'PEMBUKUAN_RINCIAN_ABA'
  | 'PEMBUKUAN_INVENTARIS'
  | 'PEMBUKUAN_BDD'
  | 'PEMBUKUAN_PERSEDIAAN'
  | 'BACKUP_DATABASE'
  | 'BACKUP_RESTORE_DATABASE'
  | 'BACKUP_UPLOADS'
  | 'BACKUP_RESTORE_UPLOADS'
  | 'AUDIT_LOG_INTERFACE'
  | 'AUDIT_LOG_DATABASE'
  | 'AUDIT_LOG_BACKEND'
  | 'NOTIFIKASI'
  | 'BANTUAN'

export type MenuDef = {
  code: MenuCode
  path: string
  label: string
  stubName?: string
}

/** Katalog assignable — DASHBOARD tidak perlu di checklist. */
export const MENU_CATALOG: MenuDef[] = [
  { code: 'SETTING_SISTEM', path: '/setting/sistem', label: 'Setting / Pengaturan Sistem' },
  { code: 'SETTING_USER', path: '/setting/users', label: 'Setting / Pengguna & Akses' },
  { code: 'SETTING_MENU', path: '/setting/menu', label: 'Setting / Aktifkan Menu' },
  { code: 'SETTING_HAK', path: '/setting/hak', label: 'Setting / Hak Otorisasi' },
  { code: 'SETTING_LIMIT_USER', path: '/setting/limit', label: 'Setting / Limit Transaksi' },
  { code: 'SETTING_PENOMORAN', path: '/setting/penomoran', label: 'Setting / Penomoran' },
  {
    code: 'SETTING_KOLOM_LAPORAN',
    path: '/setting/kolom-laporan',
    label: 'Setting / Kolom Laporan',
  },
  { code: 'SETTING_LISENSI', path: '/setting/lisensi', label: 'Setting / Lisensi' },
  {
    code: 'SETTING_JADWAL_OTOMATISASI',
    path: '/setting/jadwal-otomatisasi',
    label: 'Setting / Jadwal Otomatisasi',
  },
  {
    code: 'SETTING_MODEL_AI_FOTO_AGUNAN',
    path: '/setting/model-ai-foto-agunan',
    label: 'Setting / Model AI Foto Agunan',
  },
  { code: 'SETTING_SMTP', path: '/setting/smtp', label: 'Setting / SMTP' },
  {
    code: 'MASTER_OPERASIONAL',
    path: '/master/operasional',
    label: 'Master / Master Operasional',
  },
  {
    code: 'MASTER_OPERASIONAL_KEHADIRAN',
    path: '/master/operasional/kehadiran',
    label: 'Master / Kehadiran',
  },
  {
    code: 'MASTER_PEMBUKUAN',
    path: '/master/pembukuan',
    label: 'Master / Master Pembukuan',
  },
  { code: 'MASTER_TRANSAKSI', path: '/master/transaksi', label: 'Master / Master Transaksi' },
  { code: 'MASTER_KREDIT', path: '/master/kredit', label: 'Master / Master Kredit' },
  {
    code: 'MASTER_PENGAJUAN_KR',
    path: '/master/pengajuan-kredit',
    label: 'Master / Master Pengajuan Kredit',
  },
  { code: 'MASTER_LAINNYA', path: '/master/lainnya', label: 'Master / Master Lainnya' },
  { code: 'MASTER_SCORING', path: '/master/scoring', label: 'Master / Parameter Scoring' },
  {
    code: 'MASTER_LAPORAN',
    path: '/master/laporan',
    label: 'Master / Master Laporan',
  },
  { code: 'PENGAJUAN_BAP', path: '/pengajuan/bap', label: 'Pengajuan Kredit / BAP' },
  {
    code: 'PENGAJUAN_DENAH',
    path: '/pengajuan/denah',
    label: 'Pengajuan Kredit / Denah Lokasi',
  },
  {
    code: 'PENGAJUAN_CHECKLIST',
    path: '/pengajuan/checklist',
    label: 'Pengajuan Kredit / Checklist Kredit',
  },
  { code: 'PENGAJUAN_SCORING', path: '/pengajuan/scoring', label: 'Pengajuan Kredit / Scoring' },
  {
    code: 'PENGAJUAN_SURAT_PK',
    path: '/pengajuan/surat-pk',
    label: 'Pengajuan Kredit / Surat PK',
  },
  { code: 'TRANSAKSI_SETORAN', path: '/transaksi/setoran', label: 'Transaksi / Transaksi Setoran' },
  { code: 'TRANSAKSI_PENARIKAN', path: '/transaksi/penarikan', label: 'Transaksi / Transaksi Penarikan' },
  {
    code: 'TRANSAKSI_PEMINDAHBUKUAN',
    path: '/transaksi/pemindahbukuan',
    label: 'Transaksi / Transaksi Pemindahbukuan',
  },
  { code: 'TRANSAKSI_PENDAPATAN', path: '/transaksi/pendapatan', label: 'Transaksi / Transaksi Pendapatan' },
  { code: 'TRANSAKSI_BIAYA', path: '/transaksi/biaya', label: 'Transaksi / Transaksi Biaya' },
  {
    code: 'TRANSAKSI_KAS_KASANAH',
    path: '/transaksi/kas-kasanah',
    label: 'Transaksi / Transaksi Kas Kasanah',
  },
  {
    code: 'TRANSAKSI_LEDGER_LOKAL',
    path: '/transaksi/ledger-lokal',
    label: 'Transaksi / Transaksi Ledger Lokal',
  },
  { code: 'TRANSAKSI_REVERSAL', path: '/transaksi/reversal', label: 'Transaksi / Reversal Transaksi' },
  // Parent label UI: dulu "Proses Pinjam" → "Admin Kredit" (path tetap /proses/*, code tidak berubah).
  {
    code: 'TRANSAKSI_PELUNASAN_DIPERCEPAT',
    path: '/proses/pelunasan',
    label: 'Admin Kredit / Pelunasan Dipercepat',
  },
  { code: 'NASABAH', path: '/proses/nasabah', label: 'Admin Kredit / Nasabah' },
  { code: 'KREDIT', path: '/proses/kredit', label: 'Admin Kredit / Kredit' },
  { code: 'DROPPING', path: '/proses/dropping', label: 'Admin Kredit / Dropping' },
  {
    code: 'OTORISASI_INBOX',
    path: '/otorisasi/inbox',
    label: 'Otorisasi / Inbox Otorisasi',
  },
  {
    code: 'OTORISASI_OUTBOX',
    path: '/otorisasi/outbox',
    label: 'Otorisasi / Outbox Otorisasi',
  },
  // Pending tidak di checklist Setting — otomatis jika Inbox/Outbox dipilih
  {
    code: 'OTORISASI_PENDING',
    path: '/otorisasi/pending',
    label: 'Otorisasi / Otorisasi Pending',
  },
  { code: 'AGUNAN', path: '/proses/agunan', label: 'Admin Kredit / Agunan' },
  { code: 'JADWAL', path: '/proses/jadwal', label: 'Admin Kredit / Jadwal Angsuran' },
  { code: 'LAPORAN_JURNAL', path: '/pelaporan/jurnal', label: 'Pelaporan / Laporan Jurnal' },
  {
    code: 'LAPORAN_BUKU_BESAR',
    path: '/pelaporan/buku-besar',
    label: 'Pelaporan / Laporan Buku Besar',
  },
  { code: 'LAPORAN_ANGSURAN', path: '/pelaporan/angsuran', label: 'Pelaporan / Laporan Angsuran' },
  {
    code: 'LAPORAN_NOMINATIF_KREDIT',
    path: '/pelaporan/nominatif-kredit',
    label: 'Pelaporan / Laporan Nominatif Kredit',
  },
  { code: 'LAPORAN_NASABAH', path: '/pelaporan/nasabah', label: 'Pelaporan / Laporan Nasabah' },
  { code: 'LAPORAN_AGUNAN', path: '/pelaporan/agunan', label: 'Pelaporan / Laporan Agunan' },
  {
    code: 'LAPORAN_TRANSAKSI',
    path: '/pelaporan/transaksi',
    label: 'Pelaporan / Laporan Transaksi',
  },
  { code: 'LAPORAN_NERACA', path: '/pelaporan/neraca', label: 'Pelaporan / Laporan Neraca' },
  { code: 'LAPORAN_LABA_RUGI', path: '/pelaporan/laba-rugi', label: 'Pelaporan / Laporan Laba Rugi' },
  {
    code: 'LAPORAN_INVENTARIS',
    path: '/pelaporan/inventaris',
    label: 'Pelaporan / Laporan Inventaris',
  },
  { code: 'LAPORAN_BDD', path: '/pelaporan/bdd', label: 'Pelaporan / Laporan BDD' },
  {
    code: 'LAPORAN_PERSEDIAAN',
    path: '/pelaporan/persediaan',
    label: 'Pelaporan / Laporan Persediaan',
  },
  {
    code: 'LAPORAN_KAS_KASANAH',
    path: '/pelaporan/kas-kasanah',
    label: 'Pelaporan / Laporan Kas Kasanah',
  },
  {
    code: 'LAPORAN_KEHADIRAN',
    path: '/pelaporan/kehadiran',
    label: 'Pelaporan / Laporan Kehadiran',
  },
  {
    code: 'LAPORAN_COLLECTOR',
    path: '/pelaporan/collector',
    label: 'Pelaporan / Laporan Collector',
  },
  { code: 'EOD', path: '/eod', label: 'End of Day / Start of Day' },
  {
    code: 'PEMBUKUAN_RINCIAN_ABA',
    path: '/pembukuan/rincian-aba',
    label: 'Pembukuan / Rincian ABA',
  },
  {
    code: 'PEMBUKUAN_INVENTARIS',
    path: '/pembukuan/inventaris',
    label: 'Pembukuan / Inventaris',
  },
  {
    code: 'PEMBUKUAN_BDD',
    path: '/pembukuan/bdd',
    label: 'Pembukuan / BDD',
  },
  {
    code: 'PEMBUKUAN_PERSEDIAAN',
    path: '/pembukuan/persediaan',
    label: 'Pembukuan / Persediaan',
  },
  {
    code: 'BACKUP_DATABASE',
    path: '/backup/database',
    label: 'Backup & Restore / Backup Database',
  },
  {
    code: 'BACKUP_RESTORE_DATABASE',
    path: '/backup/restore-database',
    label: 'Backup & Restore / Restore Database',
  },
  {
    code: 'BACKUP_UPLOADS',
    path: '/backup/uploads',
    label: 'Backup & Restore / Backup Uploads',
  },
  {
    code: 'BACKUP_RESTORE_UPLOADS',
    path: '/backup/restore-uploads',
    label: 'Backup & Restore / Restore Uploads',
  },
  {
    code: 'AUDIT_LOG_INTERFACE',
    path: '/audit/interface',
    label: 'Audit / Log Interface',
  },
  {
    code: 'AUDIT_LOG_DATABASE',
    path: '/audit/database',
    label: 'Audit / Log Database',
  },
  {
    code: 'AUDIT_LOG_BACKEND',
    path: '/audit/backend',
    label: 'Audit / Log Backend',
  },
  // Bell header is primary UX; catalog entry kept for legacy menu grants only.
  { code: 'NOTIFIKASI', path: '/stub/notifikasi', label: 'Notifikasi (header)', stubName: 'notifikasi' },
  { code: 'BANTUAN', path: '/bantuan', label: 'Bantuan' },
]

const PATH_TO_MENU = new Map<string, MenuCode>(
  MENU_CATALOG.map((m) => [m.path, m.code]),
)

const STUB_TO_MENU = new Map<string, MenuCode>(
  MENU_CATALOG.filter((m) => m.stubName).map((m) => [m.stubName!, m.code]),
)

const SETTING_MENU_CODES: MenuCode[] = [
  'SETTING_SISTEM',
  'SETTING_USER',
  'SETTING_MENU',
  'SETTING_HAK',
  'SETTING_LIMIT_USER',
  'SETTING_PENOMORAN',
  'SETTING_KOLOM_LAPORAN',
  'SETTING_LISENSI',
  'SETTING_JADWAL_OTOMATISASI',
  'SETTING_MODEL_AI_FOTO_AGUNAN',
  'SETTING_SMTP',
]

const MASTER_MENU_CODES: MenuCode[] = [
  'MASTER_OPERASIONAL',
  'MASTER_OPERASIONAL_KEHADIRAN',
  'MASTER_PEMBUKUAN',
  'MASTER_TRANSAKSI',
  'MASTER_KREDIT',
  'MASTER_PENGAJUAN_KR',
  'MASTER_LAINNYA',
  'MASTER_SCORING',
]

const PENGAJUAN_MENU_CODES: MenuCode[] = [
  'PENGAJUAN_BAP',
  'PENGAJUAN_DENAH',
  'PENGAJUAN_CHECKLIST',
  'PENGAJUAN_SCORING',
  'PENGAJUAN_SURAT_PK',
]

/** Menu Edge grants (tab Menu Edge — PHASE 2.4; bukan checklist CORE). */
export type EdgeMenuCode = 'EDGE_ABSENSI' | 'EDGE_BAP' | 'EDGE_COLLECTOR' | 'EDGE_OTORISASI'

export const EDGE_MENU_CODES: EdgeMenuCode[] = [
  'EDGE_ABSENSI',
  'EDGE_BAP',
  'EDGE_COLLECTOR',
  'EDGE_OTORISASI',
]

export const EDGE_MENU_LABELS: Record<EdgeMenuCode, string> = {
  EDGE_ABSENSI: 'Absensi',
  EDGE_BAP: 'BAP',
  EDGE_COLLECTOR: 'Collector',
  EDGE_OTORISASI: 'Otorisasi',
}

/**
 * Menu CORE yang butuh lisensi EDGE (hide tanpa entitlement). Checklist, Scoring dan Parameter
 * Scoring (MASTER_SCORING) tidak termasuk.
 */
export const EDGE_LICENSED_MENU_CODES: MenuCode[] = [
  'PENGAJUAN_BAP',
  'PENGAJUAN_DENAH',
  'MASTER_PENGAJUAN_KR',
  'MASTER_LAINNYA',
  'MASTER_OPERASIONAL_KEHADIRAN',
  'LAPORAN_KEHADIRAN',
  'LAPORAN_COLLECTOR',
  'SETTING_JADWAL_OTOMATISASI',
  'SETTING_MODEL_AI_FOTO_AGUNAN',
  'SETTING_SMTP',
]

export type AddonModule = 'SURAT_PK'

/** Menu add-on → kode modul yang membukanya. Disembunyikan bila modul mati. */
export const ADDON_MENU_MODULES: Partial<Record<MenuCode, AddonModule>> = {
  PENGAJUAN_SURAT_PK: 'SURAT_PK',
}

/** False hanya untuk menu add-on yang modulnya mati. */
export function isAddonMenuAvailable(code: string, activeModules: readonly string[]): boolean {
  const module = ADDON_MENU_MODULES[code as MenuCode]
  return !module || activeModules.includes(module)
}

const TRANSAKSI_MENU_CODES: MenuCode[] = [
  'TRANSAKSI_SETORAN',
  'TRANSAKSI_PENARIKAN',
  'TRANSAKSI_PEMINDAHBUKUAN',
  'TRANSAKSI_PENDAPATAN',
  'TRANSAKSI_BIAYA',
  'TRANSAKSI_KAS_KASANAH',
  'TRANSAKSI_LEDGER_LOKAL',
  'TRANSAKSI_REVERSAL',
]

/** Submenu hub "Admin Kredit" (internal id masih PROSES_PINJAM — ex label "Proses Pinjam"). */
const PROSES_PINJAM_MENU_CODES: MenuCode[] = [
  'NASABAH',
  'KREDIT',
  'DROPPING',
  'AGUNAN',
  'JADWAL',
  'TRANSAKSI_PELUNASAN_DIPERCEPAT',
]

const OTORISASI_MENU_CODES: MenuCode[] = ['OTORISASI_PENDING', 'OTORISASI_INBOX', 'OTORISASI_OUTBOX']

const PELAPORAN_MENU_CODES: MenuCode[] = [
  'LAPORAN_JURNAL',
  'LAPORAN_BUKU_BESAR',
  'LAPORAN_ANGSURAN',
  'LAPORAN_NOMINATIF_KREDIT',
  'LAPORAN_NASABAH',
  'LAPORAN_AGUNAN',
  'LAPORAN_TRANSAKSI',
  'LAPORAN_NERACA',
  'LAPORAN_LABA_RUGI',
  'LAPORAN_INVENTARIS',
  'LAPORAN_BDD',
  'LAPORAN_PERSEDIAAN',
  'LAPORAN_KAS_KASANAH',
  'LAPORAN_KEHADIRAN',
  'LAPORAN_COLLECTOR',
]

const AUDIT_MENU_CODES: MenuCode[] = [
  'AUDIT_LOG_INTERFACE',
  'AUDIT_LOG_DATABASE',
  'AUDIT_LOG_BACKEND',
]

const PEMBUKUAN_MENU_CODES: MenuCode[] = [
  'PEMBUKUAN_RINCIAN_ABA',
  'PEMBUKUAN_INVENTARIS',
  'PEMBUKUAN_BDD',
  'PEMBUKUAN_PERSEDIAAN',
]

const BACKUP_MENU_CODES: MenuCode[] = [
  'BACKUP_DATABASE',
  'BACKUP_RESTORE_DATABASE',
  'BACKUP_UPLOADS',
  'BACKUP_RESTORE_UPLOADS',
]

/** Child Otorisasi yang boleh di checklist (Pending di-inject otomatis di backend). */
const OTORISASI_ASSIGNABLE_CODES: MenuCode[] = ['OTORISASI_INBOX', 'OTORISASI_OUTBOX']

/** Menu tanpa parent di halaman Aktifkan Menu. */
export const MENU_ASSIGNMENT_STANDALONE: MenuCode[] = ['EOD', 'NOTIFIKASI', 'BANTUAN']

export type MenuAssignmentGroup = {
  key: string
  label: string
  /** Kode child yang di-cascade saat parent dicentang/di-uncentang. */
  childCodes: MenuCode[]
}

/**
 * Grup parent→child untuk checklist Aktifkan Menu (selaras sidebar).
 * Parent virtual — tidak disimpan ke DB; hanya mempercepat centang massal.
 */
export const MENU_ASSIGNMENT_GROUPS: MenuAssignmentGroup[] = [
  { key: 'setting', label: 'Setting', childCodes: SETTING_MENU_CODES },
  { key: 'master', label: 'Master', childCodes: MASTER_MENU_CODES },
  { key: 'pengajuan-kredit', label: 'Pengajuan Kredit', childCodes: PENGAJUAN_MENU_CODES },
  { key: 'admin-kredit', label: 'Admin Kredit', childCodes: PROSES_PINJAM_MENU_CODES },
  { key: 'transaksi', label: 'Transaksi', childCodes: TRANSAKSI_MENU_CODES },
  { key: 'otorisasi', label: 'Otorisasi', childCodes: OTORISASI_ASSIGNABLE_CODES },
  { key: 'pembukuan', label: 'Pembukuan', childCodes: PEMBUKUAN_MENU_CODES },
  { key: 'pelaporan', label: 'Pelaporan', childCodes: PELAPORAN_MENU_CODES },
  { key: 'backup-restore', label: 'Backup & Restore', childCodes: BACKUP_MENU_CODES },
  { key: 'audit', label: 'Audit', childCodes: AUDIT_MENU_CODES },
]

/** Label child tanpa prefix "Parent / ". */
export function menuChildLabel(fullLabel: string): string {
  const parts = fullLabel.split(' / ')
  return parts[parts.length - 1]?.trim() || fullLabel
}

export type HubMenuCode =
  | 'SETTING_HUB'
  | 'MASTER_HUB'
  | 'PENGAJUAN_HUB'
  | 'TRANSAKSI_HUB'
  | 'PROSES_PINJAM_HUB' // label UI: "Admin Kredit" (ex "Proses Pinjam"); route tetap /proses
  | 'OTORISASI_HUB'
  | 'PELAPORAN_HUB'
  | 'BACKUP_HUB'
  | 'AUDIT_HUB'

function canAccessAny(menus: string[] | undefined, codes: MenuCode[], sa?: boolean): boolean {
  if (sa) return true
  return codes.some((code) => (menus ?? []).includes(code))
}

/** Hub Setting terlihat jika user punya minimal satu menu Setting. */
export function canAccessSettingHub(menus: string[] | undefined, sa?: boolean): boolean {
  return canAccessAny(menus, SETTING_MENU_CODES, sa)
}

/** Hub Master terlihat jika user punya minimal satu menu Master. */
export function canAccessMasterHub(menus: string[] | undefined, sa?: boolean): boolean {
  return canAccessAny(menus, MASTER_MENU_CODES, sa)
}

/** Hub Pengajuan Kredit terlihat jika user punya minimal satu menu Pengajuan. */
export function canAccessPengajuanHub(menus: string[] | undefined, sa?: boolean): boolean {
  return canAccessAny(menus, PENGAJUAN_MENU_CODES, sa)
}

export function canAccessTransaksiHub(menus: string[] | undefined, sa?: boolean): boolean {
  return canAccessAny(menus, TRANSAKSI_MENU_CODES, sa)
}

/** Hub "Admin Kredit" — nama fungsi tetap canAccessProsesPinjamHub (ex "Proses Pinjam"). */
export function canAccessProsesPinjamHub(menus: string[] | undefined, sa?: boolean): boolean {
  return canAccessAny(menus, PROSES_PINJAM_MENU_CODES, sa)
}

export function canAccessOtorisasiHub(menus: string[] | undefined, sa?: boolean): boolean {
  return canAccessAny(menus, OTORISASI_MENU_CODES, sa)
}

export function canAccessPelaporanHub(menus: string[] | undefined, sa?: boolean): boolean {
  return canAccessAny(menus, PELAPORAN_MENU_CODES, sa)
}

export function canAccessAuditHub(menus: string[] | undefined, sa?: boolean): boolean {
  return canAccessAny(menus, AUDIT_MENU_CODES, sa)
}

/** Hub Backup & Restore terlihat jika user punya minimal satu menu Backup. */
export function canAccessBackupHub(menus: string[] | undefined, sa?: boolean): boolean {
  return canAccessAny(menus, BACKUP_MENU_CODES, sa)
}

export function menuCodeForPath(pathname: string): MenuCode | 'DASHBOARD' | HubMenuCode | null {
  if (pathname === '/' || pathname === '') {
    return 'DASHBOARD'
  }
  if (pathname === '/bantuan' || pathname.startsWith('/bantuan/')) {
    return 'BANTUAN'
  }
  if (pathname === '/setting' || pathname === '/setting/') {
    return 'SETTING_HUB'
  }
  if (pathname === '/master' || pathname === '/master/') {
    return 'MASTER_HUB'
  }
  if (pathname === '/pengajuan' || pathname === '/pengajuan/') {
    return 'PENGAJUAN_HUB'
  }
  if (pathname === '/transaksi' || pathname === '/transaksi/') {
    return 'TRANSAKSI_HUB'
  }
  if (pathname === '/backup' || pathname === '/backup/') {
    return 'BACKUP_HUB'
  }
  if (pathname === '/proses' || pathname === '/proses/') {
    return 'PROSES_PINJAM_HUB'
  }
  if (pathname === '/otorisasi' || pathname === '/otorisasi/') {
    return 'OTORISASI_HUB'
  }
  if (pathname === '/pelaporan' || pathname === '/pelaporan/') {
    return 'PELAPORAN_HUB'
  }
  if (pathname === '/audit' || pathname === '/audit/') {
    return 'AUDIT_HUB'
  }
  if (pathname.startsWith('/setting/users')) {
    return 'SETTING_USER'
  }
  if (pathname === '/setting/keamanan' || pathname.startsWith('/setting/keamanan/')) {
    // Reuse SETTING_USER — no SETTING_KEAMANAN menu seed
    return 'SETTING_USER'
  }
  if (pathname === '/setting/menu' || pathname.startsWith('/setting/menu/')) {
    return 'SETTING_MENU'
  }
  if (pathname === '/setting/hak' || pathname.startsWith('/setting/hak/')) {
    return 'SETTING_HAK'
  }
  if (pathname === '/setting/limit' || pathname.startsWith('/setting/limit/')) {
    return 'SETTING_LIMIT_USER'
  }
  if (pathname === '/setting/penomoran' || pathname.startsWith('/setting/penomoran/')) {
    return 'SETTING_PENOMORAN'
  }
  if (pathname === '/setting/sistem' || pathname.startsWith('/setting/sistem/')) {
    return 'SETTING_SISTEM'
  }
  if (pathname === '/setting/kolom-laporan' || pathname.startsWith('/setting/kolom-laporan/')) {
    return 'SETTING_KOLOM_LAPORAN'
  }
  if (pathname === '/setting/lisensi' || pathname.startsWith('/setting/lisensi/')) {
    return 'SETTING_LISENSI'
  }
  if (
    pathname === '/setting/jadwal-otomatisasi' ||
    pathname.startsWith('/setting/jadwal-otomatisasi/')
  ) {
    return 'SETTING_JADWAL_OTOMATISASI'
  }
  if (
    pathname === '/setting/model-ai-foto-agunan' ||
    pathname.startsWith('/setting/model-ai-foto-agunan/')
  ) {
    return 'SETTING_MODEL_AI_FOTO_AGUNAN'
  }
  if (pathname === '/setting/smtp' || pathname.startsWith('/setting/smtp/')) {
    return 'SETTING_SMTP'
  }
  if (
    pathname === '/master/operasional/kehadiran' ||
    pathname.startsWith('/master/operasional/kehadiran/')
  ) {
    return 'MASTER_OPERASIONAL_KEHADIRAN'
  }
  if (
    pathname === '/master/operasional/cabang' ||
    pathname.startsWith('/master/operasional/cabang/')
  ) {
    return 'MASTER_OPERASIONAL'
  }
  if (pathname === '/master/operasional' || pathname.startsWith('/master/operasional/')) {
    return 'MASTER_OPERASIONAL'
  }
  if (pathname === '/master/pengajuan-kredit' || pathname.startsWith('/master/pengajuan-kredit/')) {
    return 'MASTER_PENGAJUAN_KR'
  }
  if (pathname === '/master/lainnya' || pathname.startsWith('/master/lainnya/')) {
    return 'MASTER_LAINNYA'
  }
  if (pathname === '/master/scoring' || pathname.startsWith('/master/scoring/')) {
    return 'MASTER_SCORING'
  }
  if (pathname === '/master/laporan' || pathname.startsWith('/master/laporan/')) {
    return 'MASTER_LAPORAN'
  }
  if (pathname === '/master/pembukuan' || pathname.startsWith('/master/pembukuan/')) {
    return 'MASTER_PEMBUKUAN'
  }
  if (pathname === '/master/transaksi' || pathname.startsWith('/master/transaksi/')) {
    return 'MASTER_TRANSAKSI'
  }
  if (pathname === '/master/kredit' || pathname.startsWith('/master/kredit/')) {
    return 'MASTER_KREDIT'
  }
  if (pathname === '/pengajuan/bap' || pathname.startsWith('/pengajuan/bap/')) {
    return 'PENGAJUAN_BAP'
  }
  if (pathname === '/pengajuan/denah' || pathname.startsWith('/pengajuan/denah/')) {
    return 'PENGAJUAN_DENAH'
  }
  if (pathname === '/pengajuan/checklist' || pathname.startsWith('/pengajuan/checklist/')) {
    return 'PENGAJUAN_CHECKLIST'
  }
  if (pathname === '/pengajuan/scoring' || pathname.startsWith('/pengajuan/scoring/')) {
    return 'PENGAJUAN_SCORING'
  }
  if (pathname === '/pengajuan/surat-pk' || pathname.startsWith('/pengajuan/surat-pk/')) {
    return 'PENGAJUAN_SURAT_PK'
  }
  if (pathname === '/backup/database' || pathname.startsWith('/backup/database/')) {
    return 'BACKUP_DATABASE'
  }
  if (pathname === '/backup/restore-database' || pathname.startsWith('/backup/restore-database/')) {
    return 'BACKUP_RESTORE_DATABASE'
  }
  if (pathname === '/backup/uploads' || pathname.startsWith('/backup/uploads/')) {
    return 'BACKUP_UPLOADS'
  }
  if (pathname === '/backup/restore-uploads' || pathname.startsWith('/backup/restore-uploads/')) {
    return 'BACKUP_RESTORE_UPLOADS'
  }
  // Alias path lama → group menu (untuk redirect / deep-link sebelum Navigate)
  if (pathname === '/master/hari-libur' || pathname.startsWith('/master/hari-libur/')) {
    return 'MASTER_OPERASIONAL'
  }
  if (pathname === '/master/coa' || pathname.startsWith('/master/coa/')) {
    return 'MASTER_PEMBUKUAN'
  }
  if (
    pathname === '/master/auto-debet' ||
    pathname.startsWith('/master/auto-debet/') ||
    pathname === '/master/jadwal-kredit' ||
    pathname.startsWith('/master/jadwal-kredit/') ||
    pathname === '/master/kolektibilitas' ||
    pathname.startsWith('/master/kolektibilitas/') ||
    pathname === '/master/pelunasan' ||
    pathname.startsWith('/master/pelunasan/') ||
    pathname === '/master/produk' ||
    pathname.startsWith('/master/produk/')
  ) {
    return 'MASTER_KREDIT'
  }
  // Alias path lama Pembukuan / Collection → Pelaporan / EOD
  if (pathname === '/pembukuan/rincian-aba' || pathname.startsWith('/pembukuan/rincian-aba/')) {
    return 'PEMBUKUAN_RINCIAN_ABA'
  }
  if (pathname === '/pembukuan/inventaris' || pathname.startsWith('/pembukuan/inventaris/')) {
    return 'PEMBUKUAN_INVENTARIS'
  }
  if (pathname === '/pembukuan/bdd' || pathname.startsWith('/pembukuan/bdd/')) {
    return 'PEMBUKUAN_BDD'
  }
  if (pathname === '/pembukuan/persediaan' || pathname.startsWith('/pembukuan/persediaan/')) {
    return 'PEMBUKUAN_PERSEDIAAN'
  }
  if (pathname === '/pembukuan/coa' || pathname.startsWith('/pembukuan/coa/')) {
    return 'MASTER_PEMBUKUAN'
  }
  if (pathname === '/pembukuan/eod' || pathname.startsWith('/pembukuan/eod/') || pathname === '/eod' || pathname.startsWith('/eod/')) {
    return 'EOD'
  }
  if (
    pathname === '/pembukuan/jurnal' ||
    pathname.startsWith('/pembukuan/jurnal/') ||
    pathname === '/pelaporan/jurnal' ||
    pathname.startsWith('/pelaporan/jurnal/')
  ) {
    return 'LAPORAN_JURNAL'
  }
  if (
    pathname === '/pembukuan/gl' ||
    pathname.startsWith('/pembukuan/gl/') ||
    pathname === '/pelaporan/buku-besar' ||
    pathname.startsWith('/pelaporan/buku-besar/')
  ) {
    return 'LAPORAN_BUKU_BESAR'
  }
  if (
    pathname === '/collection/jto' ||
    pathname.startsWith('/collection/jto/') ||
    pathname === '/collection/kolek' ||
    pathname.startsWith('/collection/kolek/') ||
    pathname === '/pelaporan/angsuran' ||
    pathname.startsWith('/pelaporan/angsuran/')
  ) {
    return 'LAPORAN_ANGSURAN'
  }
  if (pathname === '/pelaporan/nominatif-kredit' || pathname.startsWith('/pelaporan/nominatif-kredit/')) {
    return 'LAPORAN_NOMINATIF_KREDIT'
  }
  if (pathname === '/pelaporan/nasabah' || pathname.startsWith('/pelaporan/nasabah/')) {
    return 'LAPORAN_NASABAH'
  }
  if (pathname === '/pelaporan/agunan' || pathname.startsWith('/pelaporan/agunan/')) {
    return 'LAPORAN_AGUNAN'
  }
  if (
    pathname === '/pelaporan/transaksi' ||
    pathname.startsWith('/pelaporan/transaksi/')
  ) {
    return 'LAPORAN_TRANSAKSI'
  }
  if (pathname === '/pelaporan/neraca' || pathname.startsWith('/pelaporan/neraca/')) {
    return 'LAPORAN_NERACA'
  }
  if (pathname === '/pelaporan/laba-rugi' || pathname.startsWith('/pelaporan/laba-rugi/')) {
    return 'LAPORAN_LABA_RUGI'
  }
  if (pathname === '/pelaporan/inventaris' || pathname.startsWith('/pelaporan/inventaris/')) {
    return 'LAPORAN_INVENTARIS'
  }
  if (pathname === '/pelaporan/bdd' || pathname.startsWith('/pelaporan/bdd/')) {
    return 'LAPORAN_BDD'
  }
  if (pathname === '/pelaporan/persediaan' || pathname.startsWith('/pelaporan/persediaan/')) {
    return 'LAPORAN_PERSEDIAAN'
  }
  if (pathname === '/pelaporan/kas-kasanah' || pathname.startsWith('/pelaporan/kas-kasanah/')) {
    return 'LAPORAN_KAS_KASANAH'
  }
  if (pathname === '/pelaporan/kehadiran' || pathname.startsWith('/pelaporan/kehadiran/')) {
    return 'LAPORAN_KEHADIRAN'
  }
  if (pathname === '/pelaporan/collector' || pathname.startsWith('/pelaporan/collector/')) {
    return 'LAPORAN_COLLECTOR'
  }
  if (pathname === '/audit/interface' || pathname.startsWith('/audit/interface/')) {
    return 'AUDIT_LOG_INTERFACE'
  }
  if (pathname === '/audit/database' || pathname.startsWith('/audit/database/')) {
    return 'AUDIT_LOG_DATABASE'
  }
  if (pathname === '/audit/backend' || pathname.startsWith('/audit/backend/')) {
    return 'AUDIT_LOG_BACKEND'
  }
  if (pathname === '/proses/nasabah' || pathname.startsWith('/proses/nasabah/')) {
    return 'NASABAH'
  }
  if (pathname === '/proses/kredit' || pathname.startsWith('/proses/kredit/')) {
    return 'KREDIT'
  }
  if (pathname === '/proses/dropping' || pathname.startsWith('/proses/dropping/')) {
    return 'DROPPING'
  }
  if (
    pathname === '/otorisasi/pending' ||
    pathname.startsWith('/otorisasi/pending/') ||
    pathname === '/proses/otorisasi' ||
    pathname.startsWith('/proses/otorisasi/')
  ) {
    return 'OTORISASI_PENDING'
  }
  if (pathname === '/otorisasi/inbox' || pathname.startsWith('/otorisasi/inbox/')) {
    return 'OTORISASI_INBOX'
  }
  if (pathname === '/otorisasi/outbox' || pathname.startsWith('/otorisasi/outbox/')) {
    return 'OTORISASI_OUTBOX'
  }
  if (pathname === '/proses/agunan' || pathname.startsWith('/proses/agunan/')) {
    return 'AGUNAN'
  }
  if (pathname === '/proses/jadwal' || pathname.startsWith('/proses/jadwal/')) {
    return 'JADWAL'
  }
  if (pathname === '/proses/pelunasan' || pathname.startsWith('/proses/pelunasan/')) {
    return 'TRANSAKSI_PELUNASAN_DIPERCEPAT'
  }
  if (pathname === '/transaksi/setoran' || pathname.startsWith('/transaksi/setoran/')) {
    return 'TRANSAKSI_SETORAN'
  }
  if (pathname === '/transaksi/penarikan' || pathname.startsWith('/transaksi/penarikan/')) {
    return 'TRANSAKSI_PENARIKAN'
  }
  if (pathname === '/transaksi/pemindahbukuan' || pathname.startsWith('/transaksi/pemindahbukuan/')) {
    return 'TRANSAKSI_PEMINDAHBUKUAN'
  }
  if (pathname === '/transaksi/pendapatan' || pathname.startsWith('/transaksi/pendapatan/')) {
    return 'TRANSAKSI_PENDAPATAN'
  }
  if (pathname === '/transaksi/biaya' || pathname.startsWith('/transaksi/biaya/')) {
    return 'TRANSAKSI_BIAYA'
  }
  if (pathname === '/transaksi/kas-kasanah' || pathname.startsWith('/transaksi/kas-kasanah/')) {
    return 'TRANSAKSI_KAS_KASANAH'
  }
  if (pathname === '/transaksi/ledger-lokal' || pathname.startsWith('/transaksi/ledger-lokal/')) {
    return 'TRANSAKSI_LEDGER_LOKAL'
  }
  if (pathname === '/transaksi/reversal' || pathname.startsWith('/transaksi/reversal/')) {
    return 'TRANSAKSI_REVERSAL'
  }
  if (pathname === '/transaksi/pelunasan' || pathname.startsWith('/transaksi/pelunasan/')) {
    return 'TRANSAKSI_PELUNASAN_DIPERCEPAT'
  }
  const direct = PATH_TO_MENU.get(pathname)
  if (direct) {
    return direct
  }
  const stubMatch = pathname.match(/^\/stub\/([^/]+)/)
  if (stubMatch) {
    return STUB_TO_MENU.get(stubMatch[1]) ?? null
  }
  return null
}

export function hasMenu(menus: string[] | undefined, code: string, sa?: boolean): boolean {
  if (code === 'DASHBOARD' || code === 'BANTUAN') {
    return true
  }
  // Menu EDGE: hormati strip BE (resolveMenus) meskipun SA — tanpa lisensi tidak di daftar.
  if ((EDGE_LICENSED_MENU_CODES as string[]).includes(code)) {
    return (menus ?? []).includes(code)
  }
  // Menu add-on: sama, hormati strip BE meskipun SA.
  if (code in ADDON_MENU_MODULES) {
    return (menus ?? []).includes(code)
  }
  if (sa) {
    return true
  }
  return (menus ?? []).includes(code)
}
