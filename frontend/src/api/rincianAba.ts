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
  kodeCabang: string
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
  /** true jika sum(nominal AKTIF slice cabang) == saldo COA slice cabang */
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

export type RincianAbaDepositoPerpanjanganItem = {
  id: number
  urutan: number
  tanggalJtoAwal: string
  tanggalJtoBaru: string
  bungaPa: number
  createdAt: string
}

export type RincianAbaDepositoPerpanjanganList = {
  tanggalSistem: string
  tanggalJatuhTempo: string | null
  jangkaWaktuBulan: number | null
  nextUrutan: number
  canPerpanjang: boolean
  items: RincianAbaDepositoPerpanjanganItem[]
}

export type RincianAbaDepositoPerpanjanganMutation = {
  message: string
  data: RincianAbaRow
  perpanjangan: RincianAbaDepositoPerpanjanganList
}

async function api<T>(url: string, init?: RequestInit, fallback = 'Permintaan gagal'): Promise<T> {
  const response = await fetch(url, {
    credentials: 'include',
    headers: { 'Content-Type': 'application/json', ...(init?.headers ?? {}) },
    ...init,
  })
  return readJsonOrThrow<T>(response, fallback)
}

function withCabang(path: string, cabang: string | null): string {
  if (!cabang) return path
  const q = new URLSearchParams({ cabang })
  return `${path}?${q.toString()}`
}

export async function fetchRincianAbaTabungan(
  cabang: string | null,
): Promise<RincianAbaTabunganTree> {
  return api(
    withCabang('/api/pembukuan/rincian-aba/tabungan', cabang),
    undefined,
    'Gagal memuat Rincian ABA Tabungan',
  )
}

/** Tree Giro — shared by Tabungan & Giro (response shape sama Tabungan). */
export async function fetchRincianAbaGiro(cabang: string | null): Promise<RincianAbaGiroTree> {
  return api(
    withCabang('/api/pembukuan/rincian-aba/giro', cabang),
    undefined,
    'Gagal memuat Rincian ABA Giro',
  )
}

export async function fetchRincianAbaDeposito(
  cabang: string | null,
): Promise<RincianAbaDepositoTree> {
  return api(
    withCabang('/api/pembukuan/rincian-aba/deposito', cabang),
    undefined,
    'Gagal memuat Rincian ABA Deposito',
  )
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

export async function fetchRincianAbaDepositoPerpanjangan(
  id: number,
): Promise<RincianAbaDepositoPerpanjanganList> {
  return api(
    `/api/pembukuan/rincian-aba/${id}/perpanjangan`,
    undefined,
    'Gagal memuat riwayat perpanjangan Deposito',
  )
}

export async function perpanjangRincianAbaDeposito(
  id: number,
  bungaPa: number,
): Promise<RincianAbaDepositoPerpanjanganMutation> {
  return api(
    `/api/pembukuan/rincian-aba/${id}/perpanjangan`,
    {
      method: 'POST',
      body: JSON.stringify({ bungaPa }),
    },
    'Gagal memperpanjang Deposito',
  )
}
