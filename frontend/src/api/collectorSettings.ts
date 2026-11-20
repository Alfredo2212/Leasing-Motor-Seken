import { readJsonOrThrow } from './http'

export type CollectorKolFlags = {
  l: boolean
  dpk: boolean
  kl: boolean
  d: boolean
  m: boolean
}

export type CollectorSettings = {
  poolX: number
  poolKol: CollectorKolFlags
  setoranOn: boolean
  setoranX: number
  setoranKol: CollectorKolFlags
  nplOn: boolean
  nplXmin: number
  nplW: number
  updatedAt: string | null
}

export type UpdateCollectorSettingsBody = {
  poolX: number
  poolKol: CollectorKolFlags
  setoranOn: boolean
  setoranX: number
  setoranKol: CollectorKolFlags
  nplOn: boolean
  nplXmin: number
  nplW: number
}

async function apiJson<T>(url: string, init?: RequestInit): Promise<T> {
  const response = await fetch(url, {
    credentials: 'include',
    headers: { 'Content-Type': 'application/json', ...(init?.headers ?? {}) },
    ...init,
  })
  return readJsonOrThrow<T>(response, 'Permintaan pengaturan Collector gagal')
}

export function getCollectorSettings(): Promise<CollectorSettings> {
  return apiJson<CollectorSettings>('/api/collector/settings')
}

export function updateCollectorSettings(
  body: UpdateCollectorSettingsBody,
): Promise<CollectorSettings> {
  return apiJson<CollectorSettings>('/api/collector/settings', {
    method: 'PUT',
    body: JSON.stringify(body),
  })
}
