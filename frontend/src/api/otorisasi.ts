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
}

type MessageBody = { message?: string }

async function parseJsonSafe(response: Response): Promise<MessageBody & Record<string, unknown>> {
  try {
    return (await response.json()) as MessageBody & Record<string, unknown>
  } catch {
    return {}
  }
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
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal memuat kandidat otorisasi')
  }
  return body as unknown as OtorisasiKandidat[]
}

export async function droppingPreflight(loanId: number): Promise<{
  siap: boolean
  message: string
  kandidat: OtorisasiKandidat[]
}> {
  const response = await fetch(`/api/kredit/${loanId}/dropping/preflight`, {
    credentials: 'include',
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Preflight dropping gagal')
  }
  return body as unknown as { siap: boolean; message: string; kandidat: OtorisasiKandidat[] }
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
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal minta otorisasi')
  }
  return body as unknown as OtorisasiMutation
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
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal otorisasi langsung')
  }
  return body as unknown as OtorisasiMutation
}

export async function cabutDropping(loanId: number): Promise<OtorisasiMutation> {
  const response = await fetch(`/api/kredit/${loanId}/dropping/cabut`, {
    method: 'POST',
    credentials: 'include',
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal mencabut otorisasi')
  }
  return body as unknown as OtorisasiMutation
}

export async function listPending(): Promise<OtorisasiListItem[]> {
  const response = await fetch('/api/otorisasi/pending', { credentials: 'include' })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal memuat otorisasi pending')
  }
  return body as unknown as OtorisasiListItem[]
}

export async function listInbox(): Promise<OtorisasiListItem[]> {
  const response = await fetch('/api/otorisasi/inbox', { credentials: 'include' })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal memuat inbox')
  }
  return body as unknown as OtorisasiListItem[]
}

export async function listOutbox(): Promise<OtorisasiListItem[]> {
  const response = await fetch('/api/otorisasi/outbox', { credentials: 'include' })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal memuat outbox')
  }
  return body as unknown as OtorisasiListItem[]
}

export async function getOtorisasiDetail(id: number): Promise<OtorisasiDetail> {
  const response = await fetch(`/api/otorisasi/${id}`, { credentials: 'include' })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal memuat detail otorisasi')
  }
  return body as unknown as OtorisasiDetail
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
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal memutus otorisasi')
  }
  return body as unknown as OtorisasiMutation
}

export async function cabutOtorisasi(id: number): Promise<OtorisasiMutation> {
  const response = await fetch(`/api/otorisasi/${id}/cabut`, {
    method: 'POST',
    credentials: 'include',
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal mencabut otorisasi')
  }
  return body as unknown as OtorisasiMutation
}
