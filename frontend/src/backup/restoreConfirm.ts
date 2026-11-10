/** Harus sama persis dengan token server (`BackupConstants.RESTORE_CONFIRM_TOKEN`). */
export const RESTORE_CONFIRM_TOKEN = 'RESTORE'

export type RestoreTarget = 'database' | 'uploads'

export const RESTORE_SQL_REQUIRED_MESSAGE =
  'File dump SQL wajib diunggah untuk restore database.'

export const RESTORE_SQL_FORMAT_MESSAGE =
  'File restore harus berformat .sql. Unggah dump PostgreSQL yang valid.'

export const RESTORE_SQL_EMPTY_MESSAGE = 'File dump SQL kosong. Unggah file .sql yang valid.'

export const RESTORE_ZIP_REQUIRED_MESSAGE =
  'File zip uploads wajib diunggah untuk restore.'

export const RESTORE_ZIP_FORMAT_MESSAGE =
  'File restore uploads harus berformat .zip. Unggah arsip uploads yang valid.'

export const RESTORE_ZIP_EMPTY_MESSAGE =
  'File zip uploads kosong. Unggah arsip uploads yang valid.'

export type RestoreSqlFileLike = {
  name: string
  size: number
}

export type RestoreZipFileLike = {
  name: string
  size: number
}

/**
 * Tombol restore boleh diklik hanya jika kotak persetujuan dicentang
 * dan teks yang diketik persis `RESTORE` (huruf besar, tanpa spasi).
 */
export function isRestoreConfirmEnabled(acknowledged: boolean, typed: string): boolean {
  return acknowledged === true && typed === RESTORE_CONFIRM_TOKEN
}

/** Nama file dump restore database. Harus berakhiran `.sql` (sama dengan server). */
export function isSqlDumpFilename(filename: string | null | undefined): boolean {
  if (filename == null) return false
  let name = filename.trim().replace(/\\/g, '/')
  const slash = name.lastIndexOf('/')
  if (slash >= 0) {
    name = name.slice(slash + 1)
  }
  if (!name || name.includes('..')) return false
  return name.toLowerCase().endsWith('.sql')
}

/** Pesan error unggahan dump, atau null jika file siap di-restore. */
export function restoreSqlFileError(file: RestoreSqlFileLike | null | undefined): string | null {
  if (file == null) return RESTORE_SQL_REQUIRED_MESSAGE
  if (!isSqlDumpFilename(file.name)) return RESTORE_SQL_FORMAT_MESSAGE
  if (!Number.isFinite(file.size) || file.size <= 0) return RESTORE_SQL_EMPTY_MESSAGE
  return null
}

/** Nama file arsip restore uploads. Harus berakhiran `.zip` (sama dengan server). */
export function isUploadsZipFilename(filename: string | null | undefined): boolean {
  if (filename == null) return false
  let name = filename.trim().replace(/\\/g, '/')
  const slash = name.lastIndexOf('/')
  if (slash >= 0) {
    name = name.slice(slash + 1)
  }
  if (!name || name.includes('..')) return false
  return name.toLowerCase().endsWith('.zip')
}

/** Pesan error unggahan zip uploads, atau null jika file siap di-restore. */
export function restoreZipFileError(file: RestoreZipFileLike | null | undefined): string | null {
  if (file == null) return RESTORE_ZIP_REQUIRED_MESSAGE
  if (!isUploadsZipFilename(file.name)) return RESTORE_ZIP_FORMAT_MESSAGE
  if (!Number.isFinite(file.size) || file.size <= 0) return RESTORE_ZIP_EMPTY_MESSAGE
  return null
}
