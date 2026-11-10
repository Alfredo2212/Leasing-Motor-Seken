/** Pesan yang sama dengan gerbang API saat lisensi bukan UNLOCKED. */
export const BACKUP_TRIAL_BLOCKED_MESSAGE = 'Tidak dapat digunakan dalam mode trial'

export type BackupHubCardKey =
  | 'database'
  | 'restore-database'
  | 'uploads'
  | 'restore-uploads'

export type BackupLicenseView = 'unlocked' | 'blocked' | 'unknown'

const WIB_OFFSET_MS = 7 * 60 * 60 * 1000

const FUNCTIONAL_CARD_DESCRIPTION: Record<BackupHubCardKey, string> = {
  database: 'Unduh dump SQL penuh, termasuk status lisensi, dan lihat cadangan otomatis.',
  'restore-database': 'Pulihkan seluruh database dari file .sql yang diunggah.',
  uploads: 'Unduh zip file unggahan nasabah, agunan, avatar, dan perusahaan.',
  'restore-uploads': 'Ganti file unggahan dari zip. Database tidak diubah.',
}

const BLOCKED_CARD_DESCRIPTION: Record<BackupHubCardKey, string> = {
  database: 'Cadangkan database aplikasi — tidak tersedia dalam mode trial.',
  'restore-database': 'Pulihkan database dari cadangan — tidak tersedia dalam mode trial.',
  uploads: 'Cadangkan file unggahan — tidak tersedia dalam mode trial.',
  'restore-uploads': 'Pulihkan file unggahan dari cadangan — tidak tersedia dalam mode trial.',
}

export function backupLicenseView(state: string | null | undefined): BackupLicenseView {
  if (state == null || state.trim() === '') return 'unknown'
  return state === 'UNLOCKED' ? 'unlocked' : 'blocked'
}

export function isBackupFeatureUnlocked(state: string | null | undefined): boolean {
  return backupLicenseView(state) === 'unlocked'
}

export function isBackupTrialBlockedMessage(message: string | null | undefined): boolean {
  return message?.trim() === BACKUP_TRIAL_BLOCKED_MESSAGE
}

export function isBackupTrialBlockedError(error: unknown): boolean {
  return error instanceof Error && isBackupTrialBlockedMessage(error.message)
}

export function backupHubCardDescription(
  key: BackupHubCardKey,
  state: string | null | undefined,
): string {
  return backupLicenseView(state) === 'blocked'
    ? BLOCKED_CARD_DESCRIPTION[key]
    : FUNCTIONAL_CARD_DESCRIPTION[key]
}

/** Baris info hub. Baris ketiga mengikuti fase lisensi. */
export function backupHubTrialInfoLine(state: string | null | undefined): string {
  const view = backupLicenseView(state)
  if (view === 'blocked') return BACKUP_TRIAL_BLOCKED_MESSAGE
  if (view === 'unlocked') {
    return 'Cadangan SQL otomatis dibuat sebelum Start of Day dan End of Day. File unggahan tidak dicadangkan otomatis.'
  }
  return 'Ketersediaan backup dan restore mengikuti status lisensi.'
}

export function backupDatabasePageDescription(blocked: boolean): string {
  if (blocked) return 'Cadangan database mengikuti status lisensi.'
  return 'Unduh dump SQL penuh ke peramban dan lihat cadangan otomatis di server.'
}

export const RESTORE_DATABASE_WARNING_TITLE =
  'Restore akan mengganti data, lisensi, dan tanggal sistem'

export const RESTORE_DATABASE_WARNING_DETAIL =
  'Seluruh database akan diganti sesuai file dump, termasuk status lisensi dan hari kerja. Restore diizinkan saat hari OPEN maupun CLOSED. Tindakan ini tidak dapat dibatalkan. Setelah berhasil, semua sesi berakhir dan Anda harus login kembali.'

export function backupRestoreDatabasePageDescription(blocked: boolean): string {
  if (blocked) return 'Restore database mengikuti status lisensi.'
  return 'Unggah dump SQL untuk mengganti seluruh database, termasuk lisensi dan tanggal sistem.'
}

export function backupUploadsPageDescription(blocked: boolean): string {
  if (blocked) return 'Cadangan file unggahan mengikuti status lisensi.'
  return 'Unduh zip file unggahan nasabah, agunan, avatar, dan perusahaan ke peramban.'
}

export const RESTORE_UPLOADS_WARNING_TITLE = 'Restore akan mengganti foto dan file unggahan'

export const RESTORE_UPLOADS_WARNING_DETAIL =
  'File unggahan nasabah, agunan, avatar, dan perusahaan akan diganti sesuai isi zip. Database tidak diubah. Anda tetap login setelah restore berhasil. Tindakan ini tidak dapat dibatalkan.'

export function backupRestoreUploadsPageDescription(blocked: boolean): string {
  if (blocked) return 'Restore file unggahan mengikuti status lisensi.'
  return 'Unggah zip untuk mengganti file unggahan saja. Database tidak diubah dan sesi tetap aktif.'
}

/** Ukuran berkas untuk tabel. Nilai tidak valid ditampilkan sebagai strip. */
export function formatBackupSize(sizeBytes: number | null | undefined): string {
  if (sizeBytes == null || !Number.isFinite(sizeBytes) || sizeBytes < 0) {
    return '—'
  }
  const units = ['B', 'KB', 'MB', 'GB'] as const
  let value = sizeBytes
  let unit = 0
  while (value >= 1024 && unit < units.length - 1) {
    value /= 1024
    unit += 1
  }
  if (unit === 0) {
    return `${Math.round(value)} B`
  }
  const digits = value >= 100 || Number.isInteger(value) ? 0 : 1
  const rounded = Number(value.toFixed(digits))
  const text = rounded.toLocaleString('id-ID', {
    minimumFractionDigits: digits,
    maximumFractionDigits: digits,
  })
  return `${text} ${units[unit]}`
}

/** Waktu berkas dalam WIB (UTC+7), format DD/MM/YYYY HH:mm:ss. */
export function formatBackupTimestamp(epochMs: number | null | undefined): string {
  if (epochMs == null || !Number.isFinite(epochMs) || epochMs <= 0) {
    return '—'
  }
  const shifted = new Date(epochMs + WIB_OFFSET_MS)
  if (Number.isNaN(shifted.getTime())) return '—'
  const dd = String(shifted.getUTCDate()).padStart(2, '0')
  const mm = String(shifted.getUTCMonth() + 1).padStart(2, '0')
  const yyyy = String(shifted.getUTCFullYear())
  const hh = String(shifted.getUTCHours()).padStart(2, '0')
  const min = String(shifted.getUTCMinutes()).padStart(2, '0')
  const ss = String(shifted.getUTCSeconds()).padStart(2, '0')
  return `${dd}/${mm}/${yyyy} ${hh}:${min}:${ss}`
}
