import { readJsonOrThrow } from './http'
import {
  readScoringJsonOrThrow,
  type KolomBobot,
  type TipeIndikator,
} from './scoring'

// Cermin ScoringParameterData.java. Semua persen disimpan sebagai angka persen (40 = 40%).
// Ambang Pertumbuhan Aset dan NPM dalam persen; ambang ISCR, DSCR dan rasio agunan dalam "kali".

/** bobot: persen per kolom; kunci harus kolom bobot aspeknya (ASPEK_META). */
export type IndikatorParameter = {
  label: string
  tipe: TipeIndikator
  bobot: Partial<Record<KolomBobot, number>>
}

/** Masing-masing 4 ambang naik: skala 5 bila > [3], 4 bila > [2], …, selain itu 1. */
export type AmbangCapacity = {
  pertumbuhanAsetPersen: number[]
  npmPersen: number[]
  iscr: number[]
  dscr: number[]
}

export type JenisAgunanParameter = { nama: string; skala: number }

/** Bobot Rekap 5C (persen) untuk satu kombinasi Skema Kredit × Pekerjaan. */
export type BobotAspek = {
  character: number
  capacity: number
  capital: number
  condition: number
  collateral: number
}

export type BobotRekap = {
  ktaPengusaha: BobotAspek
  ktaNonPengusaha: BobotAspek
  nonKtaPengusaha: BobotAspek
  nonKtaNonPengusaha: BobotAspek
}

/** Nilai awal input scoring baru. */
export type DefaultInput = {
  nilaiLikuidasiPersen: number
  danaTersediaPersen: number
  jangkaWaktuBulan: number
  sukuBungaFlatPerBulanPersen: number
}

export type ScoringParameterData = {
  character: IndikatorParameter[]
  capacity: IndikatorParameter[]
  capital: IndikatorParameter[]
  condition: IndikatorParameter[]
  collateral: IndikatorParameter[]
  ambangCapacity: AmbangCapacity
  /** 4 batas naik: rasio < [0] skala 1, < [1] skala 2, < [2] skala 3, < [3] skala 4, selain itu 5. */
  ambangRasioAgunan: number[]
  jenisAgunan: JenisAgunanParameter[]
  bobotRekap: BobotRekap
  /** 5 batas atas naik untuk Tidak layak … Sangat layak. */
  batasAtasKategori: number[]
  minimumCollateral: number
  faktorPengurangPihakLainPersen: number
  defaultInput: DefaultInput
}

/** updatedBy/updatedByName/updatedAt null bila parameter belum pernah disimpan (nilai bawaan). */
export type ScoringParameterResponse = {
  data: ScoringParameterData
  updatedBy: number | null
  updatedByName: string | null
  updatedAt: string | null
}

/** Boleh untuk menu PENGAJUAN_SCORING atau MASTER_SCORING. */
export async function getScoringParameter(): Promise<ScoringParameterResponse> {
  const response = await fetch('/api/master/scoring-parameter', { credentials: 'include' })
  return readJsonOrThrow<ScoringParameterResponse>(response, 'Gagal memuat Parameter Scoring')
}

/** Hanya menu MASTER_SCORING. Ditolak (ScoringValidasiError) bila ada aturan yang dilanggar. */
export async function updateScoringParameter(
  data: ScoringParameterData,
): Promise<ScoringParameterResponse> {
  const response = await fetch('/api/master/scoring-parameter', {
    method: 'PUT',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(data),
  })
  return readScoringJsonOrThrow<ScoringParameterResponse>(
    response,
    'Gagal menyimpan Parameter Scoring',
  )
}
