import { readJsonOrThrow } from './http'

export type SessionIdleSettings = {
  sessionIdleMinutes: number
}

async function api<T>(url: string, init?: RequestInit): Promise<T> {
  const response = await fetch(url, {
    credentials: 'include',
    headers: { 'Content-Type': 'application/json', ...(init?.headers ?? {}) },
    ...init,
  })
  return readJsonOrThrow<T>(response, 'Permintaan gagal')
}

export async function getSessionIdle(): Promise<SessionIdleSettings> {
  return api<SessionIdleSettings>('/api/security/session')
}

export async function updateSessionIdle(
  sessionIdleMinutes: number,
): Promise<{ message: string; session: SessionIdleSettings }> {
  if (
    sessionIdleMinutes == null ||
    !Number.isFinite(sessionIdleMinutes) ||
    sessionIdleMinutes < 1
  ) {
    throw new Error('Waktu Session Autokick harus lebih dari 0 menit')
  }
  return api('/api/security/session', {
    method: 'PUT',
    body: JSON.stringify({ sessionIdleMinutes: Math.floor(sessionIdleMinutes) }),
  })
}
