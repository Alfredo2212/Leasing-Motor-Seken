export type AgunanListItem = {
  id: number
  loanContractId: number | null
  status: 'DRAFT' | 'COMPLETE' | string
  noReferensiInternal: string | null
  nomorKontrak: string | null
  debtorCif: string | null
  debtorNama: string | null
  loanStatus: string | null
  jenisKendaraan: string | null
  merk: string | null
  tipe: string | null
  nomorPolisi: string | null
  nilaiTaksasi: number | null
  jumlahFoto: number
  listCabang: string | null
  createdAt: string
}

export type AgunanFotoItem = {
  id: number
  filePath: string
  originalFilename: string | null
  urutan: number
  createdAt: string
}

export type Agunan = {
  id: number
  loanContractId: number | null
  status: 'DRAFT' | 'COMPLETE' | string
  noReferensiInternal: string | null
  nomorKontrak: string | null
  nomorRekeningKredit: string | null
  debtorCif: string | null
  debtorNama: string | null
  loanStatus: string | null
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
  nilaiTaksasi: number | null
  keterangan: string | null
  foto: AgunanFotoItem[]
  createdAt: string
  updatedAt: string
  pengkinianMenunggu?: boolean
}

export type AgunanPayload = {
  loanContractId?: number | null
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
  nilaiTaksasi?: number | null
  keterangan?: string | null
  pengkinianAssigneeUserId?: number | null
  pengkinianJalur?: 'REMOTE' | 'MEJA' | string | null
  pengkinianPassword?: string | null
}

type MessageBody = {
  message?: string
}

async function parseJsonSafe(response: Response): Promise<MessageBody & Record<string, unknown>> {
  try {
    return await response.json()
  } catch {
    return {}
  }
}

export async function listAgunan(opts?: {
  loanContractId?: number
  cabang?: string | null
}): Promise<AgunanListItem[]> {
  const qs = new URLSearchParams()
  if (opts?.loanContractId != null) {
    qs.set('loanContractId', String(opts.loanContractId))
  }
  if (opts?.cabang != null && opts.cabang.trim() !== '') {
    qs.set('cabang', opts.cabang.trim())
  }
  const suffix = qs.toString() ? `?${qs}` : ''
  const response = await fetch(`/api/agunan${suffix}`, { credentials: 'include' })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error(body.message ?? 'Gagal memuat daftar agunan')
  }
  return (await response.json()) as AgunanListItem[]
}

export type AgunanGandaMatch = {
  nomorRangka: string | null
  nomorMesin: string | null
  bpkbNomor: string | null
  noReferensiInternal: string | null
  nomorKontrak: string | null
  namaNasabah: string | null
}

export type AgunanGandaCheck = {
  conflict: boolean
  jumlah: number
  matches: AgunanGandaMatch[]
}

/** Baca saja. Sakelar mati atau tidak cocok: conflict false, simpan tetap jalan. */
export async function checkAgunanGanda(params: {
  nomorRangka?: string | null
  nomorMesin?: string | null
  bpkbNomor?: string | null
  excludeId?: number | null
}): Promise<AgunanGandaCheck> {
  const qs = new URLSearchParams()
  qs.set('nomorRangka', params.nomorRangka ?? '')
  qs.set('nomorMesin', params.nomorMesin ?? '')
  qs.set('bpkbNomor', params.bpkbNomor ?? '')
  if (params.excludeId != null) {
    qs.set('excludeId', String(params.excludeId))
  }
  const response = await fetch(`/api/agunan/cek-ganda?${qs.toString()}`, {
    credentials: 'include',
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error(body.message ?? 'Gagal memeriksa agunan ganda')
  }
  return body as AgunanGandaCheck
}

export async function getAgunan(id: number): Promise<Agunan> {
  const response = await fetch(`/api/agunan/${id}`, { credentials: 'include' })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error(body.message ?? 'Gagal memuat detail agunan')
  }
  return (await response.json()) as Agunan
}

/** Create JSON (tanpa foto). */
export async function createAgunan(
  payload: AgunanPayload,
  asDraft = false,
): Promise<{ message: string; data: Agunan }> {
  const qs = asDraft ? '?asDraft=true' : ''
  const response = await fetch(`/api/agunan${qs}`, {
    method: 'POST',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error(body.message ?? 'Gagal menyimpan agunan')
  }
  return body as { message: string; data: Agunan }
}

/** Create multipart + foto (tanpa GPS). */
export async function createAgunanWithFoto(
  payload: AgunanPayload,
  fotoFiles: File[],
  asDraft = false,
): Promise<{ message: string; data: Agunan }> {
  const form = new FormData()
  form.append('data', new Blob([JSON.stringify(payload)], { type: 'application/json' }))
  for (const f of fotoFiles) {
    form.append('foto', f)
  }
  const qs = asDraft ? '?asDraft=true' : ''
  const response = await fetch(`/api/agunan${qs}`, {
    method: 'POST',
    credentials: 'include',
    body: form,
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error(body.message ?? 'Gagal menyimpan agunan')
  }
  return body as { message: string; data: Agunan }
}

/** Update multipart + foto baru + hapus foto. */
export async function updateAgunanWithFoto(
  id: number,
  payload: AgunanPayload,
  fotoFiles: File[],
  hapusFotoIds: number[],
  asDraft = false,
): Promise<{ message: string; data: Agunan; otorisasiRequestId?: number | null }> {
  const form = new FormData()
  form.append('data', new Blob([JSON.stringify(payload)], { type: 'application/json' }))
  for (const f of fotoFiles) {
    form.append('foto', f)
  }
  if (hapusFotoIds.length > 0) {
    form.append(
      'hapusFotoIds',
      new Blob([JSON.stringify(hapusFotoIds)], { type: 'application/json' }),
    )
  }
  const qs = asDraft ? '?asDraft=true' : ''
  const response = await fetch(`/api/agunan/${id}${qs}`, {
    method: 'PUT',
    credentials: 'include',
    body: form,
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error(body.message ?? 'Gagal mengubah agunan')
  }
  return body as { message: string; data: Agunan; otorisasiRequestId?: number | null }
}

export async function deleteAgunanFoto(agunanId: number, fotoId: number): Promise<void> {
  const response = await fetch(`/api/agunan/${agunanId}/foto/${fotoId}`, {
    method: 'DELETE',
    credentials: 'include',
  })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error(body.message ?? 'Gagal menghapus foto')
  }
}

export function agunanFotoUrl(agunanId: number, fotoId: number): string {
  return `/api/agunan/${agunanId}/foto/${fotoId}`
}

/** Binary foto via credentials cookie (session) untuk preview di form. */
export async function fetchAgunanFotoBlob(agunanId: number, fotoId: number): Promise<Blob> {
  const response = await fetch(`/api/agunan/${agunanId}/foto/${fotoId}`, {
    credentials: 'include',
  })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error(body.message ?? 'Gagal memuat foto')
  }
  return response.blob()
}
