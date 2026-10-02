import { notifySessionExpired } from '../auth/sessionExpiry'

type MessageBody = {
  message?: string
}

export type SessionIdleSettings = {
  sessionIdleMinutes: number
}

async function parseJsonSafe(response: Response): Promise<MessageBody & Record<string, unknown>> {
  try {
    return await response.json()
  } catch {
    return {}
  }
}

async function api<T>(url: string, init?: RequestInit): Promise<T> {
  const response = await fetch(url, {
    credentials: 'include',
    headers: { 'Content-Type': 'application/json', ...(init?.headers ?? {}) },
    ...init,
  })
  const body = await parseJsonSafe(response)
  if (response.status === 401) {
    notifySessionExpired(
      typeof body.message === 'string' ? body.message : 'Belum login atau sesi berakhir',
    )
    throw new Error(
      typeof body.message === 'string' ? body.message : 'Belum login atau sesi berakhir',
    )
  }
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Permintaan gagal')
  }
  return body as T
}

export async function getSessionIdle(): Promise<SessionIdleSettings> {
  return api<SessionIdleSettings>('/api/security/session')
}

export async function updateSessionIdle(
  sessionIdleMinutes: number,
): Promise<{ message: string; session: SessionIdleSettings }> {
  return api('/api/security/session', {
    method: 'PUT',
    body: JSON.stringify({ sessionIdleMinutes }),
  })
}
