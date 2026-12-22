import { readJsonOrThrow } from './http'

export type LaporanKasKasanahDenominasiItem = {
  pecahan: number
  qty: number
}

export type LaporanKasKasanahListItem = {
  id: number
  kodeTransaksi: string | null
  tanggalTransaksi: string | null
  waktu: string | null
  jenis: string
  jenisLabel: string
  txnCode: string
  nominal: number
  keterangan: string | null
  status: string
  kodeCabang: string | null
  userId: number | null
  userUsername: string | null
  userNama: string | null
  otorUsername: string | null
  denominasi: LaporanKasKasanahDenominasiItem[]
}

export type LaporanKasKasanahPosisiHarian = {
  tanggal: string
  sumber: 'LIVE' | 'SNAPSHOT' | 'MISSING' | string
  warning: string | null
  totalRupiah: number
  pecahan: LaporanKasKasanahDenominasiItem[]
}

export type LaporanKasKasanahListResponse = {
  tanggalSistem: string
  from: string
  to: string
  cabangFilter: string
  items: LaporanKasKasanahListItem[]
  posisiHarian: LaporanKasKasanahPosisiHarian[]
}

export type LaporanKasKasanahListParams = {
  from: string
  to: string
  cabang: string
}

export async function listLaporanKasKasanah(
  params: LaporanKasKasanahListParams,
): Promise<LaporanKasKasanahListResponse> {
  const q = new URLSearchParams()
  q.set('from', params.from)
  q.set('to', params.to)
  q.set('cabang', params.cabang)
  const response = await fetch(`/api/laporan/kas-kasanah?${q}`, { credentials: 'include' })
  return readJsonOrThrow<LaporanKasKasanahListResponse>(
    response,
    'Gagal memuat Laporan Kas Kasanah',
  )
}
