import { readJsonOrThrow } from './http'
import type { InventarisJenis } from './pembukuanAmor'

export type { InventarisJenis }

export type LaporanInventarisListItem = {
  id: number
  nomorInventaris: string | null
  jenis: InventarisJenis | string
  tanggalSet: string
  keterangan: string | null
  /** Nilai Pengadaan (label UI). */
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
  /** Status as-of posisi. */
  status: string
  bulanKe: number
  /** Akumulasi as-of posisi (label UI). */
  sudahDiamor: number
  /** Sisa Nilai as-of posisi (label UI). */
  sisa: number
  /** Nominal baris amor pertama (JTO awal). */
  susut: number | null
  /** Nominal baris amor terakhir. */
  susutAkhir: number | null
  userId: number | null
  userUsername: string | null
  userNama: string | null
  /** Username otor, atau `-`. */
  otorUsername: string | null
  /** Home cabang user pembuat (kolom mode 000). */
  kodeCabang?: string | null
}

export type LaporanInventarisListResponse = {
  tanggalSistem: string
  posisi: string
  jenis: string
  items: LaporanInventarisListItem[]
}

export type LaporanInventarisListParams = {
  /** Posisi tanggal (tanggal_set <= posisi). Default BE = tanggal sistem. */
  posisi?: string
  /** BERWUJUD | TIDAK_BERWUJUD — wajib. */
  jenis: InventarisJenis
  /** AKTIF | SELESAI. Blank/omit = semua. Default FE: AKTIF. */
  status?: string
  userId?: number
  q?: string
  /** Filter cabang 001|000 — dimensi home pembuat. */
  cabang: string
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
  qs.set('cabang', params.cabang)
  if (params.posisi) qs.set('posisi', params.posisi)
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
