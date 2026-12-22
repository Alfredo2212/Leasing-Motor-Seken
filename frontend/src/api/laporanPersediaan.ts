import { readJsonOrThrow } from './http'
import type { PersediaanJenis } from './persediaan'

export type LaporanPersediaanListItem = {
  id: number
  jenis: PersediaanJenis | string
  status: string
  harga: number
  tanggalSet: string
  ringkasan: string
  kodeCabang: string
  coaDebetId: number | null
  coaDebetLabel: string | null
  coaKreditId: number | null
  coaKreditLabel: string | null
  userTransaksiId: number | null
  userUsername: string | null
  userNama: string | null
  jumlahFoto: number
}

export type LaporanPersediaanListResponse = {
  tanggalSistem: string
  jenis: string
  status: string
  items: LaporanPersediaanListItem[]
}

export type LaporanPersediaanListParams = {
  jenis: PersediaanJenis
  /** AKTIF | DIPINDAHKAN_AGUNAN | TERJUAL | REVERSED | SEMUA. Default BE: AKTIF. */
  status?: string
  /** Filter cabang 001|000 — dimensi home pembuat. */
  cabang: string
}

export async function listLaporanPersediaan(
  params: LaporanPersediaanListParams,
): Promise<LaporanPersediaanListResponse> {
  const q = new URLSearchParams()
  q.set('jenis', params.jenis)
  if (params.status) q.set('status', params.status)
  q.set('cabang', params.cabang)
  const response = await fetch(`/api/laporan/persediaan?${q}`, { credentials: 'include' })
  return readJsonOrThrow<LaporanPersediaanListResponse>(response, 'Gagal memuat Laporan Persediaan')
}
