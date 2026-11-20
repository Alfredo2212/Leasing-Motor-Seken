import { readJsonOrThrow } from './http'

export type MasterCabang = {
  kodeCabang: string
  nama: string | null
  aktif: boolean
  namaTerkunci: boolean
  dapatDinonaktifkan: boolean
}

export type UpdateMasterCabangPayload = {
  nama?: string | null
  aktif?: boolean
}

async function apiJson<T>(url: string, init?: RequestInit): Promise<T> {
  const response = await fetch(url, {
    credentials: 'include',
    headers: { 'Content-Type': 'application/json', ...(init?.headers ?? {}) },
    ...init,
  })
  return readJsonOrThrow<T>(response, 'Permintaan gagal')
}

export function listMasterCabang(): Promise<MasterCabang[]> {
  return apiJson<MasterCabang[]>('/api/master/cabang')
}

export async function updateMasterCabang(
  kodeCabang: string,
  payload: UpdateMasterCabangPayload,
): Promise<{ message: string; data: MasterCabang }> {
  return apiJson(`/api/master/cabang/${encodeURIComponent(kodeCabang)}`, {
    method: 'PUT',
    body: JSON.stringify(payload),
  })
}
