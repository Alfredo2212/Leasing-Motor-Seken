export type AgunanListItem = {
  id: number
  loanContractId: number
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
  loanContractId: number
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
}

export type AgunanPayload = {
  loanContractId: number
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

export async function listAgunan(loanContractId?: number): Promise<AgunanListItem[]> {
  const qs =
    loanContractId != null ? `?loanContractId=${encodeURIComponent(String(loanContractId))}` : ''
  const response = await fetch(`/api/agunan${qs}`, { credentials: 'include' })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error(body.message ?? 'Gagal memuat daftar agunan')
  }
  return (await response.json()) as AgunanListItem[]
}

export async function getAgunan(id: number): Promise<Agunan> {
  const response = await fetch(`/api/agunan/${id}`, { credentials: 'include' })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error(body.message ?? 'Gagal memuat detail agunan')
  }
  return (await response.json()) as Agunan
}

/** Create JSON (tanpa foto) — untuk smoke / API. */
export async function createAgunan(
  payload: AgunanPayload,
): Promise<{ message: string; data: Agunan }> {
  const response = await fetch('/api/agunan', {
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
): Promise<{ message: string; data: Agunan }> {
  const form = new FormData()
  form.append('data', new Blob([JSON.stringify(payload)], { type: 'application/json' }))
  for (const f of fotoFiles) {
    form.append('foto', f)
  }
  const response = await fetch('/api/agunan', {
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
