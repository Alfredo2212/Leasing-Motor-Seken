import { readJsonOrThrow } from './http'
import type { PrintValidasiHeader } from '../printValidasi/types'

export type OtorisasiKandidat = {
  userId: number
  username: string
  fullName: string
  online: boolean
}

export type OtorisasiListItem = {
  id: number
  jenis: string
  status: string
  jalur: string
  loanContractId: number | null
  noReferensiInternal: string | null
  plafon: number | null
  userPengajuId: number
  pengajuNama: string | null
  assigneeUserId: number
  assigneeNama: string | null
  keterangan: string | null
  createdAt: string
  decidedAt: string | null
  viaEdge?: boolean
}

/** Mode blok jurnal di detail otorisasi (mirror backend OtorisasiJurnalBlockResponse). */
export type OtorisasiJurnalMode = 'PREVIEW' | 'ACTUAL' | 'NONE'

export type OtorisasiJurnalLine = {
  coaId: number | null
  coaKode: string | null
  coaNama: string | null
  /** `D` atau `C`. */
  side: string | null
  debit: number | null
  kredit: number | null
  nominal: number | null
  keteranganSistem: string | null
  keteranganUser: string | null
  eventType: string | null
  /** Pengelompokan pasangan (mis. pencairan / PPKA / Pair1). */
  groupKey: string | null
  /** Tag cabang baris jurnal. */
  kodeCabang?: string | null
}

/**
 * Blok jurnal pada GET /api/otorisasi/{id}.
 * PREVIEW = dry-run MENUNGGU; ACTUAL = jurnal ter-post; NONE = tidak tersedia.
 * Soft-fail: available=false + message, tanpa gagalkan detail HTTP.
 */
export type OtorisasiJurnalBlock = {
  mode: OtorisasiJurnalMode | string
  available: boolean
  message: string | null
  lines: OtorisasiJurnalLine[]
  /** User pengolah (PREVIEW: pengaju; ACTUAL: dari jurnal). */
  createdByUserId: number | null
  /** Username login, atau `SISTEM`. */
  createdByUsername: string | null
  /** User otor (PREVIEW: assignee; ACTUAL: dari jurnal). */
  authorizedByUserId: number | null
  /** Username login otor, atau `-`. */
  authorizedByUsername: string | null
}

export type OtorisasiDetail = OtorisasiListItem & {
  debtorId: number | null
  debtorNama: string | null
  tenorBulan: number | null
  sukuBungaFlat: number | null
  loanStatus: string | null
  lastOtorKeterangan: string | null
  snapshotRingkas: string | null
  snapshots: Array<{
    id: number
    keputusan: string
    catatan: string | null
    userOtorId: number
    createdAt: string
  }>
  viewerIsAssignee: boolean
  viewerIsPengaju: boolean
  canPutus: boolean
  canCabut: boolean
  timeline: Array<{
    key: string
    label: string
    state: 'DONE' | 'CURRENT' | 'WAITING' | string
    at: string | null
    actorNama: string | null
    catatan: string | null
  }>
  /** Blok jurnal (Phase 1–2 backend). Opsional agar consumer lama tetap aman. */
  jurnal?: OtorisasiJurnalBlock | null
}

export type OtorisasiMutation = {
  message: string
  request: {
    id: number
    jenis: string
    status: string
    jalur: string
    loanContractId: number | null
    userPengajuId: number
    assigneeUserId: number
    keterangan: string | null
    createdAt: string
    decidedAt: string | null
  }
  loanStatus: string
  nomorKontrak: string | null
  nomorRekeningKredit: string | null
  printValidasi?: PrintValidasiHeader | null
}

export async function listKandidatDropping(): Promise<OtorisasiKandidat[]> {
  return listKandidat('DROPPING_KREDIT')
}

/** Kandidat otor — OTOR_TRANSAKSI / OTOR_REVERSAL wajib nominal; OTOR_TRANSAKSI wajib limitJenis. */
export async function listKandidat(
  jenis: string,
  nominal?: number,
  limitJenis?: string,
): Promise<OtorisasiKandidat[]> {
  const qs = new URLSearchParams({ jenis })
  if (nominal != null) {
    qs.set('nominal', String(nominal))
  }
  if (limitJenis) {
    qs.set('limitJenis', limitJenis)
  }
  const response = await fetch(`/api/otorisasi/kandidat?${qs}`, {
    credentials: 'include',
  })
  return readJsonOrThrow(response, 'Gagal memuat kandidat otorisasi')
}

export async function droppingPreflight(loanId: number): Promise<{
  siap: boolean
  message: string
  kandidat: OtorisasiKandidat[]
}> {
  const response = await fetch(`/api/kredit/${loanId}/dropping/preflight`, {
    credentials: 'include',
  })
  return readJsonOrThrow(response, 'Preflight dropping gagal')
}

export async function mintaOtorisasi(
  loanId: number,
  assigneeUserId: number,
): Promise<OtorisasiMutation> {
  const response = await fetch(`/api/kredit/${loanId}/dropping/minta-otorisasi`, {
    method: 'POST',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ assigneeUserId }),
  })
  return readJsonOrThrow(response, 'Gagal minta otorisasi')
}

export async function setujuLangsung(
  loanId: number,
  assigneeUserId: number,
  password: string,
): Promise<OtorisasiMutation> {
  const response = await fetch(`/api/kredit/${loanId}/dropping/setuju-langsung`, {
    method: 'POST',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ assigneeUserId, password }),
  })
  return readJsonOrThrow(response, 'Gagal otorisasi langsung')
}

export async function cabutDropping(loanId: number): Promise<OtorisasiMutation> {
  const response = await fetch(`/api/kredit/${loanId}/dropping/cabut`, {
    method: 'POST',
    credentials: 'include',
  })
  return readJsonOrThrow(response, 'Gagal mencabut otorisasi')
}

/** Filter list Pending / Inbox / Outbox (query backend). */
export type OtorisasiListQuery = {
  /** yyyy-MM-dd — Pending: createdAt; Inbox/Outbox: decidedAt */
  dateFrom?: string
  dateTo?: string
  /** Multi status selesai (inbox/outbox). Pending selalu MENUNGGU. */
  status?: string[]
  jenis?: string
  jalur?: string
  /** Cari no. ref / nama / id / keterangan */
  q?: string
}

function buildOtorisasiListQs(query?: OtorisasiListQuery): string {
  if (!query) return ''
  const qs = new URLSearchParams()
  if (query.dateFrom) qs.set('dateFrom', query.dateFrom)
  if (query.dateTo) qs.set('dateTo', query.dateTo)
  if (query.jenis) qs.set('jenis', query.jenis)
  if (query.jalur) qs.set('jalur', query.jalur)
  if (query.q?.trim()) qs.set('q', query.q.trim())
  for (const s of query.status ?? []) {
    if (s) qs.append('status', s)
  }
  const raw = qs.toString()
  return raw ? `?${raw}` : ''
}

/** Tanpa query = semua pending (popup assignee). Halaman UI kirim dateFrom/dateTo. */
export async function listPending(query?: OtorisasiListQuery): Promise<OtorisasiListItem[]> {
  const response = await fetch(`/api/otorisasi/pending${buildOtorisasiListQs(query)}`, {
    credentials: 'include',
  })
  return readJsonOrThrow(response, 'Gagal memuat otorisasi pending')
}

export async function listInbox(query?: OtorisasiListQuery): Promise<OtorisasiListItem[]> {
  const response = await fetch(`/api/otorisasi/inbox${buildOtorisasiListQs(query)}`, {
    credentials: 'include',
  })
  return readJsonOrThrow(response, 'Gagal memuat inbox')
}

export async function listOutbox(query?: OtorisasiListQuery): Promise<OtorisasiListItem[]> {
  const response = await fetch(`/api/otorisasi/outbox${buildOtorisasiListQs(query)}`, {
    credentials: 'include',
  })
  return readJsonOrThrow(response, 'Gagal memuat outbox')
}

export async function getOtorisasiDetail(id: number): Promise<OtorisasiDetail> {
  const response = await fetch(`/api/otorisasi/${id}`, { credentials: 'include' })
  return readJsonOrThrow(response, 'Gagal memuat detail otorisasi')
}

export async function putusanOtorisasi(
  id: number,
  payload: { aksi: 'SETUJU' | 'TOLAK' | 'REVISI'; password: string; keterangan?: string },
): Promise<OtorisasiMutation> {
  const response = await fetch(`/api/otorisasi/${id}/putusan`, {
    method: 'POST',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  return readJsonOrThrow(response, 'Gagal memutus otorisasi')
}

export async function cabutOtorisasi(id: number): Promise<OtorisasiMutation> {
  const response = await fetch(`/api/otorisasi/${id}/cabut`, {
    method: 'POST',
    credentials: 'include',
  })
  return readJsonOrThrow(response, 'Gagal mencabut otorisasi')
}
