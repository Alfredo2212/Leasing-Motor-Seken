import type { CoaNode } from './coa'
import { readJsonOrThrow } from './http'

export type InventarisJenis = 'BERWUJUD' | 'TIDAK_BERWUJUD'

export type AmorMulaiMode = 'AKHIR_BULAN_INI' | 'AKHIR_BULAN_BERIKUTNYA'

export type AmorFlatPreviewRow = {
  noBulan: number
  tglJatuhTempo: string
  nominal: number
}

export type AmorFlatPreviewResponse = {
  tanggalSet: string
  amorMulai: string
  modeAmor: string
  nominal: number
  jangkaWaktuBulan: number
  totalJadwal: number
  seimbang: boolean
  coaPair1DebetId: number
  coaPair1KreditId: number
  coaPair2DebetId: number
  coaPair2KreditId: number
  jadwal: AmorFlatPreviewRow[]
}

export type InventarisPreviewRequest = {
  jenis: InventarisJenis
  keterangan: string
  nominal: number
  jangkaWaktuBulan: number
  amorMulai: AmorMulaiMode
  coaPair1DebetId: number
  coaPair1KreditId: number
  coaPair2DebetId: number
}

export type BddPreviewRequest = {
  keterangan: string
  nominal: number
  jangkaWaktuBulan: number
  amorMulai: AmorMulaiMode
  coaPair1DebetId: number
  coaPair1KreditId: number
  coaPair2DebetId: number
}

export type { CoaNode }

function toCoaList(body: unknown): CoaNode[] {
  return Array.isArray(body) ? (body as CoaNode[]) : []
}

export async function listInventarisPair1DebetOptions(
  jenis: InventarisJenis,
): Promise<CoaNode[]> {
  const response = await fetch(
    `/api/pembukuan/inventaris/pair1-debet-options?jenis=${encodeURIComponent(jenis)}`,
    { credentials: 'include' },
  )
  const body = await readJsonOrThrow<unknown>(response, 'Gagal memuat opsi Pair 1 Debet')
  return toCoaList(body)
}

export async function listInventarisLeafOptions(): Promise<CoaNode[]> {
  const response = await fetch('/api/pembukuan/inventaris/leaf-options', {
    credentials: 'include',
  })
  const body = await readJsonOrThrow<unknown>(response, 'Gagal memuat opsi COA leaf')
  return toCoaList(body)
}

export async function previewInventaris(
  payload: InventarisPreviewRequest,
): Promise<AmorFlatPreviewResponse> {
  const response = await fetch('/api/pembukuan/inventaris/preview', {
    method: 'POST',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  return readJsonOrThrow<AmorFlatPreviewResponse>(response, 'Gagal memuat preview Inventaris')
}

export async function listBddPair1DebetOptions(): Promise<CoaNode[]> {
  const response = await fetch('/api/pembukuan/bdd/pair1-debet-options', {
    credentials: 'include',
  })
  const body = await readJsonOrThrow<unknown>(response, 'Gagal memuat opsi Pair 1 Debet')
  return toCoaList(body)
}

export async function listBddLeafOptions(): Promise<CoaNode[]> {
  const response = await fetch('/api/pembukuan/bdd/leaf-options', {
    credentials: 'include',
  })
  const body = await readJsonOrThrow<unknown>(response, 'Gagal memuat opsi COA leaf')
  return toCoaList(body)
}

export async function previewBdd(payload: BddPreviewRequest): Promise<AmorFlatPreviewResponse> {
  const response = await fetch('/api/pembukuan/bdd/preview', {
    method: 'POST',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  return readJsonOrThrow<AmorFlatPreviewResponse>(response, 'Gagal memuat preview BDD')
}
