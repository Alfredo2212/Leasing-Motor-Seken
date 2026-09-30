export type MenuCode =
  | 'SETTING_USER'
  | 'SETTING_MENU'
  | 'SETTING_HAK'
  | 'SETTING_LIMIT_USER'
  | 'SETTING_PENOMORAN'
  | 'MASTER_OPERASIONAL'
  | 'MASTER_PEMBUKUAN'
  | 'MASTER_TRANSAKSI'
  | 'MASTER_KREDIT'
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
  | 'PEMBUKUAN_COA'
  | 'PEMBUKUAN_EOD'
  | 'PEMBUKUAN_JURNAL'
  | 'PEMBUKUAN_GL'
  | 'COLLECTION_JTO'
  | 'COLLECTION_KOLEK'
  | 'LAPORAN'
  | 'NOTIFIKASI'
  | 'BANTUAN'
  | 'LOG_AKTIVITAS'

export type MenuDef = {
  code: MenuCode
  path: string
  label: string
  stubName?: string
}

/** Katalog assignable — DASHBOARD tidak perlu di checklist. */
export const MENU_CATALOG: MenuDef[] = [
  { code: 'SETTING_USER', path: '/setting/users', label: 'Setting / Pengguna & Akses' },
  { code: 'SETTING_MENU', path: '/setting/menu', label: 'Setting / Aktifkan Menu' },
  { code: 'SETTING_HAK', path: '/setting/hak', label: 'Setting / Hak Otorisasi' },
  { code: 'SETTING_LIMIT_USER', path: '/setting/limit', label: 'Setting / Limit Transaksi' },
  { code: 'SETTING_PENOMORAN', path: '/setting/penomoran', label: 'Setting / Penomoran' },
  {
    code: 'MASTER_OPERASIONAL',
    path: '/master/operasional',
    label: 'Master / Master Operasional',
  },
  {
    code: 'MASTER_PEMBUKUAN',
    path: '/master/pembukuan',
    label: 'Master / Master Pembukuan',
  },
  { code: 'MASTER_TRANSAKSI', path: '/master/transaksi', label: 'Master / Master Transaksi' },
  { code: 'MASTER_KREDIT', path: '/master/kredit', label: 'Master / Master Kredit' },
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
  { code: 'TRANSAKSI_PELUNASAN_DIPERCEPAT', path: '/transaksi/pelunasan', label: 'Transaksi / Pelunasan Dipercepat' },
  { code: 'NASABAH', path: '/proses/nasabah', label: 'Proses Pinjam / Nasabah' },
  { code: 'KREDIT', path: '/proses/kredit', label: 'Proses Pinjam / Kredit' },
  { code: 'DROPPING', path: '/proses/dropping', label: 'Proses Pinjam / Dropping' },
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
  { code: 'AGUNAN', path: '/proses/agunan', label: 'Proses Pinjam / Agunan' },
  { code: 'JADWAL', path: '/proses/jadwal', label: 'Proses Pinjam / Jadwal Angsuran' },
  { code: 'PEMBUKUAN_COA', path: '/pembukuan/coa', label: 'Pembukuan / COA' },
  { code: 'PEMBUKUAN_EOD', path: '/pembukuan/eod', label: 'Pembukuan / EOD' },
  { code: 'PEMBUKUAN_JURNAL', path: '/pembukuan/jurnal', label: 'Pembukuan / Jurnal' },
  { code: 'PEMBUKUAN_GL', path: '/pembukuan/gl', label: 'Pembukuan / GL' },
  { code: 'COLLECTION_JTO', path: '/collection/jto', label: 'Collection / JTO' },
  { code: 'COLLECTION_KOLEK', path: '/collection/kolek', label: 'Collection / Kolek' },
  { code: 'LAPORAN', path: '/stub/laporan', label: 'Segera hadir / Laporan', stubName: 'laporan' },
  { code: 'NOTIFIKASI', path: '/stub/notifikasi', label: 'Segera hadir / Notifikasi', stubName: 'notifikasi' },
  { code: 'BANTUAN', path: '/stub/bantuan', label: 'Segera hadir / Bantuan', stubName: 'bantuan' },
  { code: 'LOG_AKTIVITAS', path: '/stub/log', label: 'Segera hadir / Log Aktivitas', stubName: 'log' },
]

const PATH_TO_MENU = new Map<string, MenuCode>(
  MENU_CATALOG.map((m) => [m.path, m.code]),
)

const STUB_TO_MENU = new Map<string, MenuCode>(
  MENU_CATALOG.filter((m) => m.stubName).map((m) => [m.stubName!, m.code]),
)

const SETTING_MENU_CODES: MenuCode[] = [
  'SETTING_USER',
  'SETTING_MENU',
  'SETTING_HAK',
  'SETTING_LIMIT_USER',
  'SETTING_PENOMORAN',
]

const MASTER_MENU_CODES: MenuCode[] = [
  'MASTER_OPERASIONAL',
  'MASTER_PEMBUKUAN',
  'MASTER_TRANSAKSI',
  'MASTER_KREDIT',
]

/** Hub Setting terlihat jika user punya minimal satu menu Setting. */
export function canAccessSettingHub(menus: string[] | undefined, sa?: boolean): boolean {
  if (sa) return true
  return SETTING_MENU_CODES.some((code) => (menus ?? []).includes(code))
}

/** Hub Master terlihat jika user punya minimal satu menu Master. */
export function canAccessMasterHub(menus: string[] | undefined, sa?: boolean): boolean {
  if (sa) return true
  return MASTER_MENU_CODES.some((code) => (menus ?? []).includes(code))
}

export function menuCodeForPath(pathname: string): MenuCode | 'DASHBOARD' | 'SETTING_HUB' | 'MASTER_HUB' | null {
  if (pathname === '/' || pathname === '') {
    return 'DASHBOARD'
  }
  if (pathname === '/setting' || pathname === '/setting/') {
    return 'SETTING_HUB'
  }
  if (pathname === '/master' || pathname === '/master/') {
    return 'MASTER_HUB'
  }
  if (pathname.startsWith('/setting/users')) {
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
  if (pathname === '/master/operasional' || pathname.startsWith('/master/operasional/')) {
    return 'MASTER_OPERASIONAL'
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
  if (pathname === '/pembukuan/coa' || pathname.startsWith('/pembukuan/coa/')) {
    return 'PEMBUKUAN_COA'
  }
  if (pathname === '/pembukuan/eod' || pathname.startsWith('/pembukuan/eod/')) {
    return 'PEMBUKUAN_EOD'
  }
  if (pathname === '/pembukuan/jurnal' || pathname.startsWith('/pembukuan/jurnal/')) {
    return 'PEMBUKUAN_JURNAL'
  }
  if (pathname === '/pembukuan/gl' || pathname.startsWith('/pembukuan/gl/')) {
    return 'PEMBUKUAN_GL'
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
  if (pathname === '/collection/jto' || pathname.startsWith('/collection/jto/')) {
    return 'COLLECTION_JTO'
  }
  if (pathname === '/collection/kolek' || pathname.startsWith('/collection/kolek/')) {
    return 'COLLECTION_KOLEK'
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
  if (code === 'DASHBOARD') {
    return true
  }
  if (sa) {
    return true
  }
  return (menus ?? []).includes(code)
}
