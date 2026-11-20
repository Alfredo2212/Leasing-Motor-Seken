import { readJsonOrThrow } from './http'

export type LaporanCollectorListItem = {
  cif: string
  nama: string
  telepon: number
  kunjungan: number
  sp: number
  lastJenis: string
  lastKeterangan: string
  lastSubmittedAt: string
  lastSubmitter: string
  listCabang?: string | null
}

export type LaporanCollectorDetailItem = {
  id: number
  jenis: string
  keterangan: string
  submittedAt: string
  submitterName: string
  hasFoto: boolean
}

export type LaporanCollectorDetail = {
  cif: string
  nama: string
  items: LaporanCollectorDetailItem[]
}

export type CollectorSubmitterOption = {
  id: number
  name: string
}

export type LaporanCollectorQuery = {
  q?: string
  from?: string
  to?: string
  submitterId?: number
  cabang: string
}

function qs(query: LaporanCollectorQuery): string {
  const params = new URLSearchParams()
  params.set('cabang', query.cabang)
  if (query.q) params.set('q', query.q)
  if (query.from) params.set('from', query.from)
  if (query.to) params.set('to', query.to)
  if (query.submitterId != null) params.set('submitterId', String(query.submitterId))
  const text = params.toString()
  return text ? `?${text}` : ''
}

async function apiJson<T>(url: string): Promise<T> {
  const response = await fetch(url, { credentials: 'include' })
  return readJsonOrThrow<T>(response, 'Permintaan Laporan Collector gagal')
}

export function listLaporanCollector(
  query: LaporanCollectorQuery,
): Promise<LaporanCollectorListItem[]> {
  return apiJson(`/api/pelaporan/collector${qs(query)}`)
}

export function listCollectorSubmitters(): Promise<CollectorSubmitterOption[]> {
  return apiJson('/api/pelaporan/collector/submitters')
}

export function getLaporanCollector(cif: string): Promise<LaporanCollectorDetail> {
  return apiJson(`/api/pelaporan/collector/cif/${encodeURIComponent(cif)}`)
}

async function download(url: string, filename: string): Promise<void> {
  const response = await fetch(url, { credentials: 'include' })
  if (!response.ok) {
    await readJsonOrThrow(response, 'Gagal mengunduh berkas')
    return
  }
  const blob = await response.blob()
  const href = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = href
  link.download = filename
  link.click()
  URL.revokeObjectURL(href)
}

export function exportLaporanCollectorExcel(query: LaporanCollectorQuery): Promise<void> {
  const cab = query.cabang
  return download(`/api/pelaporan/collector/export.xlsx${qs(query)}`, `laporan-collector-${cab}.xlsx`)
}

export function exportLaporanCollectorPdf(query: LaporanCollectorQuery): Promise<void> {
  const cab = query.cabang
  return download(`/api/pelaporan/collector/export.pdf${qs(query)}`, `laporan-collector-${cab}.pdf`)
}

export function exportLaporanCollectorDetailPdf(cif: string): Promise<void> {
  return download(
    `/api/pelaporan/collector/cif/${encodeURIComponent(cif)}/export.pdf`,
    `laporan-collector-${cif}.pdf`,
  )
}

export function collectorFotoUrl(id: number): string {
  return `/api/pelaporan/collector/foto/${id}`
}