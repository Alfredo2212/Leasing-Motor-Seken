import { readJsonOrThrow } from './http'

export type EdgeConnectionSettings = {
  baseUrl: string | null
  hasApiKey: boolean
  intervalMinutes: number
  lastRunAt: string | null
  lastStatus: string | null
  lastMessage: string | null
  updatedAt: string | null
}

export type UpdateEdgeConnectionBody = {
  baseUrl?: string
  apiKey?: string
  clearApiKey?: boolean
  intervalMinutes?: number
}

async function apiJson<T>(url: string, init?: RequestInit): Promise<T> {
  const response = await fetch(url, {
    credentials: 'include',
    headers: { 'Content-Type': 'application/json', ...(init?.headers ?? {}) },
    ...init,
  })
  return readJsonOrThrow<T>(response, 'Permintaan koneksi Edge gagal')
}

export function getEdgeConnection(): Promise<EdgeConnectionSettings> {
  return apiJson<EdgeConnectionSettings>('/api/edge/connection')
}

export function updateEdgeConnection(
  body: UpdateEdgeConnectionBody,
): Promise<EdgeConnectionSettings> {
  return apiJson<EdgeConnectionSettings>('/api/edge/connection', {
    method: 'PUT',
    body: JSON.stringify(body),
  })
}

export function runEdgeSyncNow(): Promise<EdgeConnectionSettings> {
  return apiJson<EdgeConnectionSettings>('/api/edge/connection/run-now', {
    method: 'POST',
    body: '{}',
  })
}
