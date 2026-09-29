export type MenuCode =
  | 'SETTING_USER'
  | 'SETTING_MENU'
  | 'SETTING_HAK'
  | 'SETTING_LIMIT_USER'
  | 'SETTING_PENOMORAN'
  | 'MASTER_PUSAT'
  | 'MASTER_PRODUK'
  | 'MASTER_PARAMETER'
  | 'MASTER_BANK_KAS'
  | 'MASTER_COA'
  | 'MASTER_TELLER'
  | 'MASTER_KREDIT'
  | 'TELLER_SETORAN'
  | 'TELLER_REVERSAL'
  | 'TELLER_PELUNASAN_DIPERCEPAT'
  | 'NASABAH'
  | 'KREDIT'
  | 'DROPPING'
  | 'OTORISASI'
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
  { code: 'SETTING_USER', path: '/setting/users', label: 'Setting / Pengguna' },
  { code: 'SETTING_MENU', path: '/setting/menu', label: 'Setting / Aktifkan Menu' },
  { code: 'SETTING_HAK', path: '/setting/hak', label: 'Setting / Hak Otorisasi' },
  { code: 'SETTING_LIMIT_USER', path: '/setting/limit', label: 'Setting / Limit Teller' },
  { code: 'SETTING_PENOMORAN', path: '/setting/penomoran', label: 'Setting / Penomoran' },
  { code: 'MASTER_PUSAT', path: '/master/pusat', label: 'Master / Pusat' },
  { code: 'MASTER_PRODUK', path: '/master/produk', label: 'Master / Produk' },
  { code: 'MASTER_PARAMETER', path: '/master/parameter', label: 'Master / Parameter' },
  { code: 'MASTER_BANK_KAS', path: '/master/bank-kas', label: 'Master / Bank & Kas' },
  { code: 'MASTER_COA', path: '/master/coa', label: 'Master / Chart of Account' },
  { code: 'MASTER_TELLER', path: '/master/teller', label: 'Master / Master Teller' },
  { code: 'MASTER_KREDIT', path: '/master/kredit', label: 'Master / Master Kredit' },
  { code: 'TELLER_SETORAN', path: '/teller/setoran', label: 'Teller / Setoran' },
  { code: 'TELLER_REVERSAL', path: '/teller/reversal', label: 'Teller / Reversal' },
  { code: 'TELLER_PELUNASAN_DIPERCEPAT', path: '/teller/pelunasan', label: 'Teller / Pelunasan Dipercepat' },
  { code: 'NASABAH', path: '/proses/nasabah', label: 'Proses Pinjam / Nasabah' },
  { code: 'KREDIT', path: '/proses/kredit', label: 'Proses Pinjam / Kredit' },
  { code: 'DROPPING', path: '/proses/dropping', label: 'Proses Pinjam / Dropping' },
  { code: 'OTORISASI', path: '/proses/otorisasi', label: 'Proses Pinjam / Otorisasi' },
  { code: 'AGUNAN', path: '/proses/agunan', label: 'Proses Pinjam / Agunan' },
  { code: 'JADWAL', path: '/stub/jadwal', label: 'Proses Pinjam / Jadwal Angsuran', stubName: 'jadwal' },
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

/** Hub Setting terlihat jika user punya minimal satu menu Setting. */
export function canAccessSettingHub(menus: string[] | undefined, sa?: boolean): boolean {
  if (sa) return true
  return SETTING_MENU_CODES.some((code) => (menus ?? []).includes(code))
}

export function menuCodeForPath(pathname: string): MenuCode | 'DASHBOARD' | 'SETTING_HUB' | null {
  if (pathname === '/' || pathname === '') {
    return 'DASHBOARD'
  }
  if (pathname === '/setting' || pathname === '/setting/') {
    return 'SETTING_HUB'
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
  if (pathname === '/master/pusat' || pathname.startsWith('/master/pusat/')) {
    return 'MASTER_PUSAT'
  }
  if (pathname === '/master/produk' || pathname.startsWith('/master/produk/')) {
    return 'MASTER_PRODUK'
  }
  if (pathname === '/master/bank-kas' || pathname.startsWith('/master/bank-kas/')) {
    return 'MASTER_BANK_KAS'
  }
  if (pathname === '/master/parameter' || pathname.startsWith('/master/parameter/')) {
    return 'MASTER_PARAMETER'
  }
  if (pathname === '/master/coa' || pathname.startsWith('/master/coa/')) {
    return 'MASTER_COA'
  }
  if (pathname === '/master/teller' || pathname.startsWith('/master/teller/')) {
    return 'MASTER_TELLER'
  }
  if (pathname === '/master/kredit' || pathname.startsWith('/master/kredit/')) {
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
  if (pathname === '/proses/otorisasi' || pathname.startsWith('/proses/otorisasi/')) {
    return 'OTORISASI'
  }
  if (pathname === '/proses/agunan' || pathname.startsWith('/proses/agunan/')) {
    return 'AGUNAN'
  }
  if (pathname === '/teller/setoran' || pathname.startsWith('/teller/setoran/')) {
    return 'TELLER_SETORAN'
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
