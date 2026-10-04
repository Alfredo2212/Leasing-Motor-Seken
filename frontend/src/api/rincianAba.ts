import { readJsonOrThrow } from './http'

export type RincianAbaRow = {
  id: number
  coaId: number
  jenis: string
  nomorRekening: string
  nominal: number
  bungaPa: number
  tanggalBuka: string
  /** Tenor bulan — terisi untuk DEPOSITO; null untuk Tabungan. */
  jangkaWaktuBulan?: number | null
  /** Jatuh tempo = tanggalBuka + jangkaWaktuBulan; null jika bukan Deposito. */
  tanggalJatuhTempo?: string | null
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

/** Leaf demand-deposit — shared by Tabungan & Giro (shape identik). */
export type RincianAbaDemandLeaf = RincianAbaTabunganLeaf

/** Tree demand-deposit — shared by Tabungan & Giro (shape identik). */
export type RincianAbaDemandTree = RincianAbaTabunganTree

/** Alias Giro = demand tree (reuse Tabungan shape). */
export type RincianAbaGiroLeaf = RincianAbaDemandLeaf
export type RincianAbaGiroTree = RincianAbaDemandTree

/** Leaf COA di bawah induk Non Tunai Deposito — banyak penempatan per leaf. */
export type RincianAbaDepositoLeaf = {
  coaId: number
  coaKode: string
  coaNama: string
  coaSaldo: number
  /** true jika sum(nominal AKTIF) == saldo COA */
  balance: boolean
  rows: RincianAbaRow[]
}

export type RincianAbaDepositoTree = {
  parentCoaId: number | null
  parentCoaLabel: string | null
  parentConfigured: boolean
  leaves: RincianAbaDepositoLeaf[]
}

export type RincianAbaMutation = {
  message: string
  data: RincianAbaRow
}

export type UpdateRincianAbaDepositoPayload = {
  nomorRekening: string
  bungaPa: number
  jangkaWaktuBulan: number
  tanggalBuka: string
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

/** Tree Giro — shared by Tabungan & Giro (response shape sama Tabungan). */
export async function fetchRincianAbaGiro(): Promise<RincianAbaGiroTree> {
  return api('/api/pembukuan/rincian-aba/giro', undefined, 'Gagal memuat Rincian ABA Giro')
}

export async function fetchRincianAbaDeposito(): Promise<RincianAbaDepositoTree> {
  return api('/api/pembukuan/rincian-aba/deposito', undefined, 'Gagal memuat Rincian ABA Deposito')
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

export async function updateRincianAbaDeposito(
  id: number,
  payload: UpdateRincianAbaDepositoPayload,
): Promise<RincianAbaMutation> {
  return api(
    `/api/pembukuan/rincian-aba/${id}/deposito`,
    {
      method: 'PUT',
      body: JSON.stringify(payload),
    },
    'Gagal memperbarui Deposito',
  )
}
