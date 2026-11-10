import { RESTORE_CONFIRM_TOKEN } from '../backup/restoreConfirm'
import { readJsonOrThrow } from './http'

export type { RestoreTarget } from '../backup/restoreConfirm'
export { RESTORE_CONFIRM_TOKEN } from '../backup/restoreConfirm'

/** Hasil restore. `forceLogout` true setelah restore database: klien harus ke login. */
export type BackupRestoreResponse = {
  message: string
  forceLogout: boolean
}

/** Satu file auto-backup SQL di server. */
export type AutoBackupItem = {
  filename: string
  sizeBytes: number
  lastModifiedEpochMs: number
}

/** Daftar auto-backup (terbaru dulu). Restore tetap lewat unggah Restore Database. */
export type AutoBackupListResponse = {
  items: AutoBackupItem[]
}

export type BackupDownloadMethod = 'GET' | 'POST'

export type BackupDownloadResult = {
  filename: string
}

const DATABASE_FALLBACK_NAME = 'xentrix-database.sql'
const UPLOADS_FALLBACK_NAME = 'xentrix-uploads.zip'

const INVALID_CONFIRM_MESSAGE =
  'Konfirmasi restore tidak valid. Ketik persis RESTORE untuk melanjutkan.'

/**
 * Unduh dump SQL manual (GET atau POST `/api/backup/database`).
 * Tidak memakai slot retensi auto-backup.
 */
export function downloadDatabaseBackup(
  method: BackupDownloadMethod = 'GET',
): Promise<BackupDownloadResult> {
  return downloadAttachment(
    '/api/backup/database',
    method,
    DATABASE_FALLBACK_NAME,
    'Gagal mengunduh cadangan database.',
  )
}

/** Unggah dump `.sql` dan ganti seluruh database. Wajib token persis `RESTORE`. */
export function restoreDatabase(file: File, confirmToken: string): Promise<BackupRestoreResponse> {
  requireUpload(file, 'File dump SQL wajib diunggah untuk restore database.')
  assertConfirmToken(confirmToken)
  return postRestore(
    '/api/backup/database/restore',
    file,
    confirmToken,
    'Gagal memulihkan database.',
    'Restore database berhasil. Silakan login kembali.',
  )
}

/** Daftar cadangan SQL otomatis di server. */
export async function listAutoDatabaseBackups(): Promise<AutoBackupListResponse> {
  const response = await fetch('/api/backup/database/auto', { credentials: 'include' })
  const body = await readJsonOrThrow<AutoBackupListResponse>(
    response,
    'Gagal memuat daftar cadangan otomatis.',
  )
  return { items: Array.isArray(body.items) ? body.items : [] }
}

/** Unduh satu file auto-backup. Bukan restore. */
export function downloadAutoDatabaseBackup(filename: string): Promise<BackupDownloadResult> {
  const safeName = requireAutoBackupFilename(filename)
  return downloadAttachment(
    `/api/backup/database/auto/${encodeURIComponent(safeName)}`,
    'GET',
    safeName,
    'Gagal mengunduh cadangan otomatis.',
  )
}

/**
 * Unduh zip uploads manual (GET atau POST `/api/backup/uploads`).
 * Isi: nasabah, agunan, avatar, perusahaan. Bukan audit.
 */
export function downloadUploadsBackup(
  method: BackupDownloadMethod = 'GET',
): Promise<BackupDownloadResult> {
  return downloadAttachment(
    '/api/backup/uploads',
    method,
    UPLOADS_FALLBACK_NAME,
    'Gagal mengunduh cadangan uploads.',
  )
}

/** Unggah zip dan ganti file uploads saja. Database tidak diubah. Wajib token persis `RESTORE`. */
export function restoreUploads(file: File, confirmToken: string): Promise<BackupRestoreResponse> {
  requireUpload(file, 'File zip uploads wajib diunggah untuk restore.')
  assertConfirmToken(confirmToken)
  return postRestore(
    '/api/backup/uploads/restore',
    file,
    confirmToken,
    'Gagal memulihkan file unggahan.',
    'Restore uploads berhasil.',
  )
}

async function downloadAttachment(
  path: string,
  method: BackupDownloadMethod,
  fallbackFilename: string,
  fallbackMessage: string,
): Promise<BackupDownloadResult> {
  const response = await fetch(path, { method, credentials: 'include' })
  if (!response.ok) {
    await readJsonOrThrow(response, fallbackMessage)
    throw new Error(fallbackMessage)
  }
  const blob = await response.blob()
  const filename = filenameFromContentDisposition(
    response.headers.get('Content-Disposition'),
    fallbackFilename,
  )
  triggerBrowserDownload(blob, filename)
  return { filename }
}

async function postRestore(
  path: string,
  file: File,
  confirmToken: string,
  fallbackMessage: string,
  successFallback: string,
): Promise<BackupRestoreResponse> {
  const form = new FormData()
  form.append('file', file)
  form.append('confirmToken', confirmToken)
  const response = await fetch(path, {
    method: 'POST',
    credentials: 'include',
    body: form,
  })
  const body = await readJsonOrThrow<Partial<BackupRestoreResponse>>(response, fallbackMessage)
  const message =
    typeof body.message === 'string' && body.message.trim() ? body.message.trim() : successFallback
  return { message, forceLogout: body.forceLogout === true }
}

function requireUpload(file: File | null | undefined, emptyMessage: string): asserts file is File {
  if (!file || file.size <= 0) {
    throw new Error(emptyMessage)
  }
}

function assertConfirmToken(confirmToken: string): void {
  if (confirmToken !== RESTORE_CONFIRM_TOKEN) {
    throw new Error(INVALID_CONFIRM_MESSAGE)
  }
}

function requireAutoBackupFilename(filename: string): string {
  const name = filename.trim()
  const valid =
    name.endsWith('.sql') &&
    !name.includes('/') &&
    !name.includes('\\') &&
    !name.includes('..') &&
    (name.startsWith('backup-sod-') || name.startsWith('backup-eod-'))
  if (!valid) {
    throw new Error(
      'Nama file cadangan otomatis tidak valid. Hanya file backup-sod-*.sql atau backup-eod-*.sql.',
    )
  }
  return name
}

function filenameFromContentDisposition(header: string | null, fallback: string): string {
  if (!header) return fallback
  const encoded = /filename\*=(?:UTF-8''|utf-8'')([^;]+)/i.exec(header)
  if (encoded?.[1]) {
    try {
      const decoded = decodeURIComponent(encoded[1].trim().replace(/^"|"$/g, ''))
      return sanitizeDownloadFilename(decoded, fallback)
    } catch {
      // lanjut ke filename biasa
    }
  }
  const quoted = /filename="([^"]+)"/i.exec(header)
  if (quoted?.[1]) return sanitizeDownloadFilename(quoted[1], fallback)
  const plain = /filename=([^;]+)/i.exec(header)
  if (plain?.[1]) return sanitizeDownloadFilename(plain[1].trim().replace(/^"|"$/g, ''), fallback)
  return fallback
}

function sanitizeDownloadFilename(name: string, fallback: string): string {
  const base = name.trim().replace(/[/\\]/g, '')
  if (!base || base === '.' || base === '..') return fallback
  return base
}

function triggerBrowserDownload(blob: Blob, filename: string): void {
  const url = URL.createObjectURL(blob)
  const anchor = document.createElement('a')
  anchor.href = url
  anchor.download = filename
  anchor.rel = 'noopener'
  document.body.appendChild(anchor)
  anchor.click()
  anchor.remove()
  URL.revokeObjectURL(url)
}
