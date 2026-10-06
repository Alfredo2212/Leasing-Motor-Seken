import { readJsonOrThrow } from './http'

export type LaporanBddListItem = {
  id: number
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

export type LaporanBddListResponse = {
  tanggalSistem: string
  from: string
  to: string
  items: LaporanBddListItem[]
}

export type LaporanBddListParams = {
  from?: string
  to?: string
  /** Default FE: AKTIF. Blank = semua (BE). */
  status?: string
  userId?: number
  q?: string
}

export type LaporanBddJadwalLine = {
  id: number
  noBulan: number
  tglJatuhTempo: string
  nominal: number
  status: string
  postedAt: string | null
  journalEntryId: number | null
}

export type LaporanBddJadwalResponse = {
  id: number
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
  jadwal: LaporanBddJadwalLine[]
}

export async function listLaporanBdd(
  params: LaporanBddListParams = {},
): Promise<LaporanBddListResponse> {
  const qs = new URLSearchParams()
  if (params.from) qs.set('from', params.from)
  if (params.to) qs.set('to', params.to)
  if (params.status?.trim()) qs.set('status', params.status.trim())
  if (params.userId != null) qs.set('userId', String(params.userId))
  if (params.q?.trim()) qs.set('q', params.q.trim())
  const response = await fetch(`/api/laporan/bdd?${qs.toString()}`, {
    credentials: 'include',
  })
  return readJsonOrThrow<LaporanBddListResponse>(response, 'Gagal memuat laporan BDD')
}

export async function getLaporanBddJadwal(id: number): Promise<LaporanBddJadwalResponse> {
  if (id == null || Number.isNaN(id)) {
    throw new Error('Id BDD tidak valid')
  }
  const response = await fetch(`/api/laporan/bdd/${id}/jadwal`, {
    credentials: 'include',
  })
  return readJsonOrThrow<LaporanBddJadwalResponse>(
    response,
    'Gagal memuat jadwal amortisasi',
  )
}
