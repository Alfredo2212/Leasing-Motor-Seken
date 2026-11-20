import { readJsonOrThrow } from './http'

export type BapListItem = {
  id: number
  nomorBap: string | null
  namaDebitur: string
  submittedAt: string
  submitterId: number
  submitterName: string
  nomorPolisi: string | null
  merkType: string | null
  aktif: boolean
}

export type BapPage = {
  items: BapListItem[]
  total: number
  page: number
  size: number
}

export type BapForm = {
  namaDebitur: string
  jenisKendaraan?: string | null
  merk?: string | null
  type?: string | null
  tahunPembuatan?: string | null
  nomorPolisi?: string | null
  nomorMesin?: string | null
  nomorRangka?: string | null
  warna?: string | null
  nomorStnk?: string | null
  tanggalBerlakuStnkMulai?: string | null
  tanggalBerlakuStnkAkhir?: string | null
  bpkbAtasNama?: string | null
  bpkbNomor?: string | null
  bpkbTanggalDikeluarkan?: string | null
  pemilik?: string | null
  nilaiTaksasiHargaPasar?: string | null
  nilaiTaksasiInternet?: string | null
  nilaiTaksasiShowroom?: string | null
  namaShowroom?: string | null
  nilaiTaksasiPenjual?: string | null
  keteranganLainnya?: string | null
}

export type BapDetail = BapForm & {
  id: number
  bapEdgeId: number | null
  nomorBap: string | null
  aktif: boolean
  submittedAt: string
  dicetakAt: string | null
  submitterId: number
  submitterName: string
}

export type UserOption = {
  id: number
  fullName: string
  username: string
  jabatan: string | null
  roleLabel: string | null
}

export type BapGrup = {
  id: number
  nama: string
  kota: string
  anggotaUserIds: number[]
  disetujuiKiriUserId: number
  disetujuiKananUserId: number
}

export type BapQuery = {
  q?: string
  from?: string
  to?: string
  submitterId?: number
  tampilkanNonaktif?: boolean
  cetak?: string
  page?: number
  size?: number
}

function queryString(query: BapQuery): string {
  const params = new URLSearchParams()
  if (query.q) params.set('q', query.q)
  if (query.from) params.set('from', query.from)
  if (query.to) params.set('to', query.to)
  if (query.submitterId) params.set('submitterId', String(query.submitterId))
  if (query.tampilkanNonaktif) params.set('tampilkanNonaktif', 'true')
  if (query.cetak) params.set('cetak', query.cetak)
  if (query.page != null) params.set('page', String(query.page))
  if (query.size != null) params.set('size', String(query.size))
  const text = params.toString()
  return text ? `?${text}` : ''
}

export async function listBap(query: BapQuery): Promise<BapPage> {
  const response = await fetch(`/api/pengajuan/bap${queryString(query)}`, { credentials: 'include' })
  return readJsonOrThrow<BapPage>(response, 'Gagal memuat Laporan BAP')
}

export async function exportBap(query: BapQuery): Promise<BapListItem[]> {
  const response = await fetch(`/api/pengajuan/bap/export${queryString(query)}`, {
    credentials: 'include',
  })
  return readJsonOrThrow<BapListItem[]>(response, 'Gagal mengekspor Laporan BAP')
}

export async function listBapSubmitters(): Promise<UserOption[]> {
  const response = await fetch('/api/pengajuan/bap/submitters', { credentials: 'include' })
  return readJsonOrThrow<UserOption[]>(response, 'Gagal memuat submitter')
}

export async function getBap(id: number): Promise<BapDetail> {
  const response = await fetch(`/api/pengajuan/bap/${id}`, { credentials: 'include' })
  return readJsonOrThrow<BapDetail>(response, 'Gagal memuat BAP')
}

export async function createBap(body: BapForm): Promise<BapDetail> {
  const response = await fetch('/api/pengajuan/bap', {
    method: 'POST',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
  })
  return readJsonOrThrow<BapDetail>(response, 'Gagal membuat BAP')
}

export async function updateBap(id: number, body: BapForm): Promise<BapDetail> {
  const response = await fetch(`/api/pengajuan/bap/${id}`, {
    method: 'PUT',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
  })
  return readJsonOrThrow<BapDetail>(response, 'Gagal menyimpan BAP')
}

export async function setBapAktif(id: number, aktif: boolean): Promise<BapDetail> {
  const response = await fetch(`/api/pengajuan/bap/${id}/aktif`, {
    method: 'PATCH',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ aktif }),
  })
  return readJsonOrThrow<BapDetail>(response, 'Gagal mengubah status BAP')
}

export async function downloadBapPdf(id: number): Promise<void> {
  const response = await fetch(`/api/pengajuan/bap/${id}/pdf`, { credentials: 'include' })
  if (!response.ok) {
    const body = (await response.json().catch(() => ({}))) as { message?: string }
    throw new Error(body.message ?? 'Gagal mencetak PDF Laporan BAP')
  }
  const blob = await response.blob()
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = 'laporan-bap.pdf'
  link.click()
  URL.revokeObjectURL(url)
}

export async function listCetakUsers(): Promise<UserOption[]> {
  const response = await fetch('/api/master/pengajuan-kredit/users', { credentials: 'include' })
  return readJsonOrThrow<UserOption[]>(response, 'Gagal memuat user')
}

export async function listCetakGrup(): Promise<BapGrup[]> {
  const response = await fetch('/api/master/pengajuan-kredit/grup', { credentials: 'include' })
  return readJsonOrThrow<BapGrup[]>(response, 'Gagal memuat grup cetak')
}

export async function saveCetakGrup(
  body: Omit<BapGrup, 'id'>,
  id?: number,
): Promise<BapGrup> {
  const response = await fetch(
    id ? `/api/master/pengajuan-kredit/grup/${id}` : '/api/master/pengajuan-kredit/grup',
    {
      method: id ? 'PUT' : 'POST',
      credentials: 'include',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(body),
    },
  )
  return readJsonOrThrow<BapGrup>(response, 'Gagal menyimpan grup cetak')
}

export type FotoListItem = {
  id: number
  namaDebitur: string
  submittedAt: string
  submitterName: string
  nomorPolisi: string | null
  aktif: boolean
  klasifikasi: 'MENTAH' | 'FINAL' | string
  cekUlangUpaya: number
}

export type FotoFileItem = {
  id: number
  originalName: string
  folder: string
  hardOverride: boolean
}

export type FotoFolder = {
  label: string
  files: FotoFileItem[]
}

export type FotoDetail = {
  id: number
  namaDebitur: string
  submittedAt: string
  aktif: boolean
  klasifikasi: string
  cekUlangUpaya: number
  folders: FotoFolder[]
}

export type FotoQuery = {
  q?: string
  from?: string
  to?: string
  submitterId?: number
  tampilkanNonaktif?: boolean
  klasifikasi?: string
  page?: number
  size?: number
}

function fotoQueryString(query: FotoQuery): string {
  const params = new URLSearchParams()
  if (query.q) params.set('q', query.q)
  if (query.from) params.set('from', query.from)
  if (query.to) params.set('to', query.to)
  if (query.submitterId) params.set('submitterId', String(query.submitterId))
  if (query.tampilkanNonaktif) params.set('tampilkanNonaktif', 'true')
  if (query.klasifikasi) params.set('klasifikasi', query.klasifikasi)
  if (query.page != null) params.set('page', String(query.page))
  if (query.size != null) params.set('size', String(query.size))
  const text = params.toString()
  return text ? `?${text}` : ''
}

export async function listFotoAgunan(query: FotoQuery): Promise<{
  items: FotoListItem[]
  total: number
  page: number
  size: number
}> {
  const response = await fetch(`/api/pengajuan/bap/foto${fotoQueryString(query)}`, {
    credentials: 'include',
  })
  return readJsonOrThrow(response, 'Gagal memuat Foto Agunan')
}

export async function getFotoAgunan(id: number): Promise<FotoDetail> {
  const response = await fetch(`/api/pengajuan/bap/foto/${id}`, { credentials: 'include' })
  return readJsonOrThrow(response, 'Gagal memuat paket Foto Agunan')
}

export async function uploadFotoAgunan(
  bapId: number,
  file: File,
  folder?: string,
): Promise<FotoDetail> {
  const body = new FormData()
  body.append('file', file)
  const folderQuery = folder ? `?folder=${encodeURIComponent(folder)}` : ''
  const response = await fetch(`/api/pengajuan/bap/foto/${bapId}/files${folderQuery}`, {
    method: 'POST',
    credentials: 'include',
    body,
  })
  return readJsonOrThrow(response, 'Gagal menambah foto')
}

export async function moveFotoAgunan(
  bapId: number,
  fileId: number,
  folder: string,
): Promise<FotoDetail> {
  const response = await fetch(
    `/api/pengajuan/bap/foto/${bapId}/files/${fileId}?folder=${encodeURIComponent(folder)}`,
    { method: 'PATCH', credentials: 'include' },
  )
  return readJsonOrThrow(response, 'Gagal memindahkan foto')
}

export async function deleteFotoAgunan(bapId: number, fileId: number): Promise<FotoDetail> {
  const response = await fetch(`/api/pengajuan/bap/foto/${bapId}/files/${fileId}`, {
    method: 'DELETE',
    credentials: 'include',
  })
  return readJsonOrThrow(response, 'Gagal menghapus foto')
}

export async function downloadFotoAgunanPdf(id: number): Promise<void> {
  const response = await fetch(`/api/pengajuan/bap/foto/${id}/pdf`, { credentials: 'include' })
  if (!response.ok) {
    const body = (await response.json().catch(() => ({}))) as { message?: string }
    throw new Error(body.message ?? 'Gagal mencetak PDF Foto Agunan')
  }
  const blob = await response.blob()
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = 'foto-agunan.pdf'
  link.click()
  URL.revokeObjectURL(url)
}

export async function deleteCetakGrup(id: number): Promise<void> {
  const response = await fetch(`/api/master/pengajuan-kredit/grup/${id}`, {
    method: 'DELETE',
    credentials: 'include',
  })
  if (!response.ok && response.status !== 204) {
    const body = (await response.json().catch(() => ({}))) as { message?: string }
    throw new Error(body.message ?? 'Gagal menghapus grup cetak')
  }
}
