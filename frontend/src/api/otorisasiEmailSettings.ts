import { readJsonOrThrow } from './http'

export type OtorisasiEmailSettings = {
  masterOn: boolean
  requestCore: boolean
  requestEdge: boolean
  statusCore: boolean
  statusEdge: boolean
  edgeEmailAvailable: boolean
  updatedAt: string | null
}

export type UpdateOtorisasiEmailSettingsBody = {
  masterOn: boolean
  requestCore: boolean
  requestEdge: boolean
  statusCore: boolean
  statusEdge: boolean
}

async function apiJson<T>(url: string, init?: RequestInit): Promise<T> {
  const response = await fetch(url, {
    credentials: 'include',
    headers: { 'Content-Type': 'application/json', ...(init?.headers ?? {}) },
    ...init,
  })
  return readJsonOrThrow<T>(response, 'Permintaan pengaturan email otorisasi gagal')
}

export function getOtorisasiEmailSettings(): Promise<OtorisasiEmailSettings> {
  return apiJson<OtorisasiEmailSettings>('/api/otorisasi/email-settings')
}

export function updateOtorisasiEmailSettings(
  body: UpdateOtorisasiEmailSettingsBody,
): Promise<OtorisasiEmailSettings> {
  return apiJson<OtorisasiEmailSettings>('/api/otorisasi/email-settings', {
    method: 'PUT',
    body: JSON.stringify(body),
  })
}
