import type { CoaNode } from './coa'
import { readJsonOrThrow } from './http'
import type { PrintValidasiHeader } from '../printValidasi/types'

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
  /** Rp1 residual Inventaris (0 untuk BDD). */
  penyisihanAsetAktif?: number | null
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
  coaPair2KreditId: number
}

export type BddPreviewRequest = {
  keterangan: string
  nominal: number
  jangkaWaktuBulan: number
  amorMulai: AmorMulaiMode
  coaPair1DebetId: number
  coaPair1KreditId: number
  coaPair2DebetId: number
  coaPair2KreditId: number
}

export type { CoaNode }

export type InventarisInduk = {
  berwujudLengkap: boolean
  tidakBerwujudLengkap: boolean
}

export type BddInduk = {
  lengkap: boolean
}

function toCoaList(body: unknown): CoaNode[] {
  return Array.isArray(body) ? (body as CoaNode[]) : []
}

export async function getInventarisInduk(): Promise<InventarisInduk> {
  const response = await fetch('/api/pembukuan/inventaris/induk', { credentials: 'include' })
  return readJsonOrThrow<InventarisInduk>(response, 'Gagal memuat status COA Inventaris')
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

export async function getBddInduk(): Promise<BddInduk> {
  const response = await fetch('/api/pembukuan/bdd/induk', { credentials: 'include' })
  return readJsonOrThrow<BddInduk>(response, 'Gagal memuat status COA BDD')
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

export type CreateInventarisRequest = InventarisPreviewRequest & {
  assigneeUserId?: number
  jalur?: 'REMOTE' | 'MEJA'
  password?: string
}

export type CreateBddRequest = BddPreviewRequest & {
  assigneeUserId?: number
  jalur?: 'REMOTE' | 'MEJA'
  password?: string
}

export type TransaksiInventaris = {
  id: number
  nomorInventaris: string | null
  jenis: InventarisJenis
  keterangan: string
  nominal: number
  jangkaWaktuBulan: number
  amorMulai: AmorMulaiMode
  tanggalSet: string
  status: string
  coaPair1DebetId: number
  coaPair1KreditId: number
  coaPair2DebetId: number
  coaPair2KreditId: number
  pair1JournalEntryId: number | null
  createdAt: string
}

export type InventarisPengaturanJadwalRow = AmorFlatPreviewRow & {
  status?: string | null
  postedAt?: string | null
  journalEntryId?: number | null
}

/** Response GET by-nomor untuk mode pengaturan (autofill). */
export type InventarisPengaturanResponse = {
  id: number
  nomorInventaris: string
  jenis: InventarisJenis
  keterangan: string
  nominal: number
  jangkaWaktuBulan: number
  amorMulai: AmorMulaiMode
  tanggalSet: string
  status: string
  modeAmor: string
  coaPair1DebetId: number
  coaPair1DebetKode: string | null
  coaPair1DebetNama: string | null
  coaPair1KreditId: number
  coaPair1KreditKode: string | null
  coaPair1KreditNama: string | null
  coaPair2DebetId: number
  coaPair2DebetKode: string | null
  coaPair2DebetNama: string | null
  coaPair2KreditId: number
  coaPair2KreditKode: string | null
  coaPair2KreditNama: string | null
  penyisihanAsetAktif: number
  totalJadwal: number
  seimbang: boolean
  jtoAwal: string | null
  jtoAkhir: string | null
  bulanKe: number
  sudahDiamor: number
  sisa: number
  jadwal: InventarisPengaturanJadwalRow[]
}

export type TransaksiBdd = {
  id: number
  keterangan: string
  nominal: number
  jangkaWaktuBulan: number
  amorMulai: AmorMulaiMode
  tanggalSet: string
  status: string
  coaPair1DebetId: number
  coaPair1KreditId: number
  coaPair2DebetId: number
  coaPair2KreditId: number
  pair1JournalEntryId: number | null
  createdAt: string
}

export type InventarisMutationResponse = {
  message: string
  status: string
  inventaris: TransaksiInventaris | null
  otorisasiRequest: { id: number; status: string } | null
  printValidasi: PrintValidasiHeader | null
}

export type BddMutationResponse = {
  message: string
  status: string
  bdd: TransaksiBdd | null
  otorisasiRequest: { id: number; status: string } | null
  printValidasi: PrintValidasiHeader | null
}

export async function createInventaris(
  payload: CreateInventarisRequest,
): Promise<InventarisMutationResponse> {
  const response = await fetch('/api/pembukuan/inventaris', {
    method: 'POST',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  return readJsonOrThrow<InventarisMutationResponse>(response, 'Gagal menyimpan Inventaris')
}

/** Lookup inventaris AKTIF by nomor + jenis tab — mode pengaturan (tanpa side-effect jurnal). */
export async function getInventarisByNomor(
  nomor: string,
  jenis: InventarisJenis,
): Promise<InventarisPengaturanResponse> {
  const params = new URLSearchParams({
    nomor: nomor.trim(),
    jenis,
  })
  const response = await fetch(`/api/pembukuan/inventaris/by-nomor?${params.toString()}`, {
    credentials: 'include',
  })
  return readJsonOrThrow<InventarisPengaturanResponse>(
    response,
    'Gagal memuat inventaris untuk pengaturan',
  )
}

export type SettleInventarisRequest = {
  nomorInventaris: string
  jenis: InventarisJenis
  keteranganPenyelesaian: string
}

/** Penyelesaian inventaris AKTIF — langsung SELESAI (tanpa otor). */
export async function settleInventaris(
  payload: SettleInventarisRequest,
): Promise<InventarisMutationResponse> {
  const response = await fetch('/api/pembukuan/inventaris/penyelesaian', {
    method: 'POST',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  return readJsonOrThrow<InventarisMutationResponse>(
    response,
    'Gagal menyelesaikan inventaris',
  )
}

export async function createBdd(payload: CreateBddRequest): Promise<BddMutationResponse> {
  const response = await fetch('/api/pembukuan/bdd', {
    method: 'POST',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  return readJsonOrThrow<BddMutationResponse>(response, 'Gagal menyimpan BDD')
}
