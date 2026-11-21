import { readJsonOrThrow } from './http'

export type KehadiranPoint = {
  kodeCabang: string
  jamMasuk: string
  jamPulang: string
  lat: number | null
  lng: number | null
  radiusM: number
  aktif: boolean
  hasCoordinates: boolean
  updatedAt: string | null
}

export type UpdateKehadiranPointPayload = {
  jamMasuk: string
  jamPulang: string
  lat: number | null
  lng: number | null
  radiusM: number
  aktif?: boolean
}

export async function listKehadiranPoints(): Promise<KehadiranPoint[]> {
  const response = await fetch('/api/master/kehadiran', { credentials: 'include' })
  return readJsonOrThrow<KehadiranPoint[]>(response, 'Gagal memuat daftar titik kehadiran')
}

export async function getKehadiranPoint(kodeCabang: string): Promise<KehadiranPoint> {
  const response = await fetch(`/api/master/kehadiran/${encodeURIComponent(kodeCabang)}`, {
    credentials: 'include',
  })
  return readJsonOrThrow<KehadiranPoint>(response, 'Gagal memuat titik kehadiran')
}

/** Alias pusat — tetap ada untuk kompatibilitas. */
export async function getKehadiranDefault(): Promise<KehadiranPoint> {
  return getKehadiranPoint('001')
}

export async function updateKehadiranPoint(
  kodeCabang: string,
  payload: UpdateKehadiranPointPayload,
): Promise<{ message: string; data: KehadiranPoint }> {
  const response = await fetch(`/api/master/kehadiran/${encodeURIComponent(kodeCabang)}`, {
    method: 'PUT',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  return readJsonOrThrow<{ message: string; data: KehadiranPoint }>(
    response,
    'Gagal menyimpan titik kehadiran',
  )
}

export async function updateKehadiranDefault(
  payload: UpdateKehadiranPointPayload,
): Promise<{ message: string; data: KehadiranPoint }> {
  return updateKehadiranPoint('001', payload)
}
