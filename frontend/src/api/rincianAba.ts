import { readJsonOrThrow } from './http'

export type RincianAbaRow = {
  id: number
  coaId: number
  jenis: string
  nomorRekening: string
  nominal: number
  bungaPa: number
  tanggalBuka: string
  keteranganSistem: string | null
  keteranganUser: string | null
  status: 'AKTIF' | 'NONAKTIF' | string
  sourceTxnType: string | null
  sourceTxnId: number | null
  createdAt: string
  updatedAt: string
}

export type RincianAbaTabunganLeaf = {
  coaId: number
  coaKode: string
  coaNama: string
  coaSaldo: number
  /** null jika belum ada baris AKTIF */
  balance: boolean | null
  rows: RincianAbaRow[]
}

export type RincianAbaTabunganTree = {
  parentCoaId: number | null
  parentCoaLabel: string | null
  parentConfigured: boolean
  leaves: RincianAbaTabunganLeaf[]
}

export type RincianAbaMutation = {
  message: string
  data: RincianAbaRow
}

async function api<T>(url: string, init?: RequestInit, fallback = 'Permintaan gagal'): Promise<T> {
  const response = await fetch(url, {
    credentials: 'include',
    headers: { 'Content-Type': 'application/json', ...(init?.headers ?? {}) },
    ...init,
  })
  return readJsonOrThrow<T>(response, fallback)
}

export async function fetchRincianAbaTabungan(): Promise<RincianAbaTabunganTree> {
  return api('/api/pembukuan/rincian-aba/tabungan', undefined, 'Gagal memuat Rincian ABA Tabungan')
}

export async function updateRincianAbaBunga(
  id: number,
  bungaPa: number,
): Promise<RincianAbaMutation> {
  return api(
    `/api/pembukuan/rincian-aba/${id}/bunga`,
    {
      method: 'PUT',
      body: JSON.stringify({ bungaPa }),
    },
    'Gagal memperbarui bunga',
  )
}
