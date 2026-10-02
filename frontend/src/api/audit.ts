import { notifySessionExpired } from '../auth/sessionExpiry'
import { logInterface } from '../audit/interfaceAudit'
import { parseJsonSafe, readJsonOrThrow } from './http'

export type AuditLogKind = 'interface' | 'database' | 'backend'

export type AuditLogContent = {
  kind: AuditLogKind | string
  date: string
  exists: boolean
  sizeBytes: number
  truncated: boolean
  content: string
  note: string | null
}

export async function fetchAuditLog(
  kind: AuditLogKind,
  date: string,
): Promise<AuditLogContent> {
  const qs = new URLSearchParams({ kind, date })
  const response = await fetch(`/api/audit/logs?${qs.toString()}`, {
    credentials: 'include',
  })
  return readJsonOrThrow<AuditLogContent>(response, 'Gagal memuat audit log')
}

/** Unduh file .txt harian; melempar Error jika gagal. */
export async function downloadAuditLog(kind: AuditLogKind, date: string): Promise<void> {
  const qs = new URLSearchParams({ kind, date })
  const response = await fetch(`/api/audit/logs/download?${qs.toString()}`, {
    credentials: 'include',
  })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    const message =
      typeof body.message === 'string' && body.message.trim()
        ? body.message
        : 'Gagal mengunduh audit log'
    if (response.status === 401) {
      notifySessionExpired(message)
    }
    throw new Error(message)
  }
  const blob = await response.blob()
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = `${kind}-${date}.txt`
  document.body.appendChild(a)
  a.click()
  a.remove()
  URL.revokeObjectURL(url)
  logInterface({
    action: 'EXPORT',
    page: typeof window !== 'undefined' ? window.location.pathname : `/audit/${kind}`,
    detail: `download ${kind} ${date}`,
  })
}
