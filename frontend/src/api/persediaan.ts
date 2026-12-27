import { readJsonOrThrow } from './http'
import type { PrintValidasiHeader } from '../printValidasi/types'

export type PersediaanJenis = 'KENDARAAN' | 'LAINNYA'

export type PersediaanInduk = {
  kendaraanLengkap: boolean
  lainnyaLengkap: boolean
}

export type CoaOption = {
  id: number
  kode: string
  nama: string
  level: number
}

export type PersediaanFotoItem = {
  id: number
  originalFilename: string | null
  urutan: number
}

export type PersediaanListItem = {
  id: number
  jenis: PersediaanJenis
  status: string
  harga: number
  tanggalSet: string
  ringkasan: string
  kodeCabang: string
  jumlahFoto: number
  kuantitas: number | null
}

export type PersediaanDetail = {
  id: number
  jenis: PersediaanJenis
  status: string
  userTransaksiId: number
  kodeCabang: string
  harga: number
  coaDebetId: number
  coaDebetLabel: string | null
  coaKreditId: number
  coaKreditLabel: string | null
  masterParentCoaId: number
  journalEntryId: number | null
  tanggalSet: string
  jenisKendaraan: string | null
  merk: string | null
  tipe: string | null
  tahunPembuatan: number | null
  nomorPolisi: string | null
  nomorMesin: string | null
  nomorRangka: string | null
  warna: string | null
  stnkNomor: string | null
  stnkBerlakuMulai: string | null
  stnkBerlakuSampai: string | null
  bpkbAtasNama: string | null
  bpkbNomor: string | null
  bpkbTanggalDikeluarkan: string | null
  bpkbPemilik: string | null
  keterangan: string | null
  nama: string | null
  kuantitas: number | null
  foto: PersediaanFotoItem[]
  pengkinianMenunggu: boolean
  createdAt: string
  updatedAt: string
}

export type CreatePersediaanPayload = {
  jenis: PersediaanJenis
  harga: number
  coaDebetId: number
  coaKreditId: number
  jenisKendaraan?: string | null
  merk?: string | null
  tipe?: string | null
  tahunPembuatan?: number | null
  nomorPolisi?: string | null
  nomorMesin?: string | null
  nomorRangka?: string | null
  warna?: string | null
  stnkNomor?: string | null
  stnkBerlakuMulai?: string | null
  stnkBerlakuSampai?: string | null
  bpkbAtasNama?: string | null
  bpkbNomor?: string | null
  bpkbTanggalDikeluarkan?: string | null
  bpkbPemilik?: string | null
  keterangan?: string | null
  nama?: string | null
  kuantitas?: number | null
}

function coaLabel(o: CoaOption) {
  return `${o.kode} — ${o.nama}`
}

export async function getPersediaanInduk(): Promise<PersediaanInduk> {
  const response = await fetch('/api/pembukuan/persediaan/induk', { credentials: 'include' })
  return readJsonOrThrow<PersediaanInduk>(response, 'Gagal memuat status COA Persediaan')
}

export async function listPersediaanDebetOptions(jenis: PersediaanJenis): Promise<CoaOption[]> {
  const response = await fetch(
    `/api/pembukuan/persediaan/debet-options?jenis=${encodeURIComponent(jenis)}`,
    { credentials: 'include' },
  )
  return readJsonOrThrow<CoaOption[]>(response, 'Gagal memuat opsi COA Debet')
}

export async function listPersediaanKreditOptions(): Promise<CoaOption[]> {
  const response = await fetch('/api/pembukuan/persediaan/kredit-options', {
    credentials: 'include',
  })
  return readJsonOrThrow<CoaOption[]>(response, 'Gagal memuat opsi COA Kredit')
}

export async function listPersediaan(params?: {
  jenis?: PersediaanJenis
  status?: string
}): Promise<PersediaanListItem[]> {
  const q = new URLSearchParams()
  if (params?.jenis) q.set('jenis', params.jenis)
  if (params?.status) q.set('status', params.status)
  const suffix = q.toString() ? `?${q}` : ''
  const response = await fetch(`/api/pembukuan/persediaan${suffix}`, { credentials: 'include' })
  return readJsonOrThrow<PersediaanListItem[]>(response, 'Gagal memuat daftar Persediaan')
}

export async function getPersediaan(id: number): Promise<PersediaanDetail> {
  const response = await fetch(`/api/pembukuan/persediaan/${id}`, { credentials: 'include' })
  return readJsonOrThrow<PersediaanDetail>(response, 'Gagal memuat Persediaan')
}

export function persediaanFotoUrl(persediaanId: number, fotoId: number): string {
  return `/api/pembukuan/persediaan/${persediaanId}/foto/${fotoId}`
}

export type PersediaanMutationResponse = {
  message: string
  status: string
  persediaan: PersediaanDetail
  printValidasi: PrintValidasiHeader | null
}

export async function createPersediaan(
  payload: CreatePersediaanPayload,
  fotos?: File[],
): Promise<PersediaanMutationResponse> {
  if (fotos && fotos.length > 0) {
    const form = new FormData()
    form.append('data', new Blob([JSON.stringify(payload)], { type: 'application/json' }))
    for (const f of fotos) {
      form.append('foto', f)
    }
    const response = await fetch('/api/pembukuan/persediaan', {
      method: 'POST',
      credentials: 'include',
      body: form,
    })
    return readJsonOrThrow(response, 'Gagal mencatat Persediaan')
  }
  const response = await fetch('/api/pembukuan/persediaan', {
    method: 'POST',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  return readJsonOrThrow(response, 'Gagal mencatat Persediaan')
}

export type UpdatePersediaanPayload = Omit<CreatePersediaanPayload, 'jenis' | 'coaDebetId' | 'coaKreditId'> & {
  pengkinianAssigneeUserId: number
  pengkinianJalur: 'REMOTE' | 'MEJA'
  pengkinianPassword?: string
  hapusFotoIds?: number[]
}

export async function updatePersediaan(
  id: number,
  payload: UpdatePersediaanPayload,
  fotos?: File[],
): Promise<PersediaanMutationResponse> {
  if (fotos && fotos.length > 0) {
    const form = new FormData()
    form.append('data', new Blob([JSON.stringify(payload)], { type: 'application/json' }))
    for (const f of fotos) {
      form.append('foto', f)
    }
    const response = await fetch(`/api/pembukuan/persediaan/${id}`, {
      method: 'PUT',
      credentials: 'include',
      body: form,
    })
    return readJsonOrThrow(response, 'Gagal mengajukan pengkinian Persediaan')
  }
  const response = await fetch(`/api/pembukuan/persediaan/${id}`, {
    method: 'PUT',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  return readJsonOrThrow(response, 'Gagal mengajukan pengkinian Persediaan')
}

export type ConvertPersediaanPayload = {
  loanContractId: number
  nilaiTaksasi: number
  pengkinianAssigneeUserId: number
  pengkinianJalur: 'REMOTE' | 'MEJA'
  pengkinianPassword?: string
}

export type PersediaanConvertTitipan = {
  loanContractId: number
  nomorRekeningKredit: string
  debtorNama: string | null
  saldoTitipan: number
  coaTitipanId: number
  coaTitipanLabel: string | null
  kodeCabangNorek?: string | null
}

export async function lookupPersediaanConvertTitipan(
  loanContractId: number,
): Promise<PersediaanConvertTitipan> {
  const qs = new URLSearchParams({ loanContractId: String(loanContractId) })
  const response = await fetch(`/api/pembukuan/persediaan/convert-titipan?${qs}`, {
    credentials: 'include',
  })
  return readJsonOrThrow(response, 'Gagal memuat rekening titipan')
}

export type PostPersediaanMutasiPayload = {
  arah: 'TAMBAH' | 'JUAL'
  kuantitas: number
  hargaTotal: number
  coaLawanId: number
  assigneeUserId?: number
  jalur?: 'REMOTE' | 'MEJA'
  password?: string
}

export async function postPersediaanMutasi(
  id: number,
  payload: PostPersediaanMutasiPayload,
): Promise<PersediaanMutationResponse> {
  const response = await fetch(`/api/pembukuan/persediaan/${id}/mutasi`, {
    method: 'POST',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  return readJsonOrThrow(response, 'Gagal memposting stok Persediaan')
}

export async function convertPersediaan(
  id: number,
  payload: ConvertPersediaanPayload,
): Promise<PersediaanMutationResponse> {
  const response = await fetch(`/api/pembukuan/persediaan/${id}/convert`, {
    method: 'POST',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  return readJsonOrThrow(response, 'Gagal mengajukan convert Persediaan → Agunan')
}

export { coaLabel }
