export type MenuCode =
  | 'SETTING_USER'
  | 'SETTING_MENU'
  | 'SETTING_HAK'
  | 'SETTING_LIMIT_USER'
  | 'SETTING_PENOMORAN'
  | 'MASTER_OPERASIONAL'
  | 'MASTER_PEMBUKUAN'
  | 'MASTER_TELLER'
  | 'MASTER_KREDIT'
  | 'TELLER_SETORAN'
  | 'TELLER_PENARIKAN'
  | 'TELLER_PEMINDAHBUKUAN'
  | 'TELLER_PENDAPATAN'
  | 'TELLER_BIAYA'
  | 'TELLER_KAS_KASANAH'
  | 'TELLER_REVERSAL'
  | 'TELLER_PELUNASAN_DIPERCEPAT'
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
  { code: 'MASTER_TELLER', path: '/master/teller', label: 'Master / Master Teller' },
  { code: 'MASTER_KREDIT', path: '/master/kredit', label: 'Master / Master Kredit' },
  { code: 'TELLER_SETORAN', path: '/teller/setoran', label: 'Transaksi / Transaksi Setoran' },
  { code: 'TELLER_PENARIKAN', path: '/teller/penarikan', label: 'Transaksi / Transaksi Penarikan' },
  {
    code: 'TELLER_PEMINDAHBUKUAN',
    path: '/teller/pemindahbukuan',
    label: 'Transaksi / Transaksi Pemindahbukuan',
  },
  { code: 'TELLER_PENDAPATAN', path: '/teller/pendapatan', label: 'Transaksi / Transaksi Pendapatan' },
  { code: 'TELLER_BIAYA', path: '/teller/biaya', label: 'Transaksi / Transaksi Biaya' },
  {
    code: 'TELLER_KAS_KASANAH',
    path: '/teller/kas-kasanah',
    label: 'Transaksi / Transaksi Kas Kasanah',
  },
  { code: 'TELLER_REVERSAL', path: '/teller/reversal', label: 'Transaksi / Reversal Transaksi' },
  { code: 'TELLER_PELUNASAN_DIPERCEPAT', path: '/teller/pelunasan', label: 'Transaksi / Pelunasan Dipercepat' },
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
  'MASTER_TELLER',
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
  if (pathname === '/master/teller' || pathname.startsWith('/master/teller/')) {
    return 'MASTER_TELLER'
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
  if (pathname === '/teller/setoran' || pathname.startsWith('/teller/setoran/')) {
    return 'TELLER_SETORAN'
  }
  if (pathname === '/teller/penarikan' || pathname.startsWith('/teller/penarikan/')) {
    return 'TELLER_PENARIKAN'
  }
  if (pathname === '/teller/pemindahbukuan' || pathname.startsWith('/teller/pemindahbukuan/')) {
    return 'TELLER_PEMINDAHBUKUAN'
  }
  if (pathname === '/teller/pendapatan' || pathname.startsWith('/teller/pendapatan/')) {
    return 'TELLER_PENDAPATAN'
  }
  if (pathname === '/teller/biaya' || pathname.startsWith('/teller/biaya/')) {
    return 'TELLER_BIAYA'
  }
  if (pathname === '/teller/kas-kasanah' || pathname.startsWith('/teller/kas-kasanah/')) {
    return 'TELLER_KAS_KASANAH'
  }
  if (pathname === '/teller/reversal' || pathname.startsWith('/teller/reversal/')) {
    return 'TELLER_REVERSAL'
  }
  if (pathname === '/teller/pelunasan' || pathname.startsWith('/teller/pelunasan/')) {
    return 'TELLER_PELUNASAN_DIPERCEPAT'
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
