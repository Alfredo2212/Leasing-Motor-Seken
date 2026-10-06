import { readJsonOrThrow } from './http'
import type { InventarisJenis } from './pembukuanAmor'

export type { InventarisJenis }

export type LaporanInventarisListItem = {
  id: number
  nomorInventaris: string | null
  jenis: InventarisJenis | string
  tanggalSet: string
  keterangan: string | null
  nominal: number
  jangkaWaktuBulan: number
  modeAmor: string
  amorMulai: string
  amorMulaiLabel: string
  jtoAwal: string | null
  jtoAkhir: string | null
  coaPair1DebetId: number | null
  coaPair1DebetKode: string | null
  coaPair1DebetNama: string | null
  coaPair1KreditId: number | null
  coaPair1KreditKode: string | null
  coaPair1KreditNama: string | null
  coaPair2DebetId: number | null
  coaPair2DebetKode: string | null
  coaPair2DebetNama: string | null
  coaPair2KreditId: number | null
  coaPair2KreditKode: string | null
  coaPair2KreditNama: string | null
  status: string
  bulanKe: number
  sudahDiamor: number
  sisa: number
  userId: number | null
  userUsername: string | null
  userNama: string | null
}

export type LaporanInventarisListResponse = {
  tanggalSistem: string
  from: string
  to: string
  jenis: string
  items: LaporanInventarisListItem[]
}

export type LaporanInventarisListParams = {
  from?: string
  to?: string
  /** BERWUJUD | TIDAK_BERWUJUD — wajib. */
  jenis: InventarisJenis
  /** Default FE: AKTIF. Blank = semua (BE). */
  status?: string
  userId?: number
  q?: string
}

export type LaporanInventarisJadwalLine = {
  id: number
  noBulan: number
  tglJatuhTempo: string
  nominal: number
  status: string
  postedAt: string | null
  journalEntryId: number | null
}

export type LaporanInventarisJadwalResponse = {
  id: number
  nomorInventaris: string | null
  jenis: string
  tanggalSet: string
  keterangan: string | null
  nominal: number
  jangkaWaktuBulan: number
  modeAmor: string
  amorMulai: string
  amorMulaiLabel: string
  status: string
  coaPair1DebetId: number | null
  coaPair1DebetKode: string | null
  coaPair1DebetNama: string | null
  coaPair1KreditId: number | null
  coaPair1KreditKode: string | null
  coaPair1KreditNama: string | null
  coaPair2DebetId: number | null
  coaPair2DebetKode: string | null
  coaPair2DebetNama: string | null
  coaPair2KreditId: number | null
  coaPair2KreditKode: string | null
  coaPair2KreditNama: string | null
  jtoAwal: string | null
  jtoAkhir: string | null
  bulanKe: number
  sudahDiamor: number
  sisa: number
  jadwal: LaporanInventarisJadwalLine[]
}

export async function listLaporanInventaris(
  params: LaporanInventarisListParams,
): Promise<LaporanInventarisListResponse> {
  const qs = new URLSearchParams()
  qs.set('jenis', params.jenis)
  if (params.from) qs.set('from', params.from)
  if (params.to) qs.set('to', params.to)
  if (params.status?.trim()) qs.set('status', params.status.trim())
  if (params.userId != null) qs.set('userId', String(params.userId))
  if (params.q?.trim()) qs.set('q', params.q.trim())
  const response = await fetch(`/api/laporan/inventaris?${qs.toString()}`, {
    credentials: 'include',
  })
  return readJsonOrThrow<LaporanInventarisListResponse>(
    response,
    'Gagal memuat laporan inventaris',
  )
}

export async function getLaporanInventarisJadwal(
  id: number,
): Promise<LaporanInventarisJadwalResponse> {
  if (id == null || Number.isNaN(id)) {
    throw new Error('Id inventaris tidak valid')
  }
  const response = await fetch(`/api/laporan/inventaris/${id}/jadwal`, {
    credentials: 'include',
  })
  return readJsonOrThrow<LaporanInventarisJadwalResponse>(
    response,
    'Gagal memuat jadwal amortisasi',
  )
}
