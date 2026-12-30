import { readJsonOrThrow } from './http'

export type AddonFitur = {
  kode: string
  label: string
  aktif: boolean
  alasan: string | null
}

export type AddonPaket = {
  nama: string
  /** Null bila lisensi belum aktif di komputer ini. */
  diaktifkanPada: string | null
  /** Null bila paket belum dipasang. */
  versi: string | null
  dipasangPada: string | null
  dipasangOleh: string | null
  fitur: AddonFitur[]
}

export type AddonRingkasan = {
  /** Hanya superadmin yang boleh mengaktifkan lisensi dan memasang paket. */
  bolehKelola: boolean
  paket: AddonPaket[]
}

export type AddonHasil = {
  pesan: string
  ringkasan: AddonRingkasan
}

const BASE = '/api/setting/addon'

export async function getAddon(): Promise<AddonRingkasan> {
  const response = await fetch(BASE, { credentials: 'include' })
  return readJsonOrThrow<AddonRingkasan>(response, 'Gagal memuat status add-on.')
}

export async function aktifkanAddon(token: string): Promise<AddonHasil> {
  const response = await fetch(`${BASE}/lisensi`, {
    method: 'POST',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ token }),
  })
  return readJsonOrThrow<AddonHasil>(response, 'Gagal mengaktifkan lisensi add-on.')
}

export const MAKS_UKURAN_PAKET = 5 * 1024 * 1024

export async function pasangAddon(file: File): Promise<AddonHasil> {
  const body = new FormData()
  body.append('file', file)
  const response = await fetch(`${BASE}/paket`, { method: 'POST', credentials: 'include', body })
  return readJsonOrThrow<AddonHasil>(response, 'Gagal memasang paket add-on.')
}
