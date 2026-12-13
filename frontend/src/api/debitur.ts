export type DebiturListItem = {
  id: number
  cif: string
  /** Kode cabang pembuat CIF (001, 002, …). */
  kodeCabang: string
  nik: string
  namaLengkap: string
  nomorHandphone: string | null
  aktif: boolean
  status: 'DRAFT' | 'COMPLETE' | string
  createdAt: string
}

export type KontakDarurat = {
  nama: string
  hubungan?: string | null
  nomorHp?: string | null
}

export type CreateDebiturPayload = {
  nik: string
  nomorKk?: string | null
  namaLengkap: string
  namaPanggilan?: string | null
  tempatLahir?: string | null
  tanggalLahir?: string | null
  jenisKelamin?: string | null
  statusPerkawinan?: string | null
  kewarganegaraan?: string | null
  namaGadisIbuKandung?: string | null
  agama?: string | null
  pendidikanTerakhir?: string | null
  npwpPribadi?: string | null
  email?: string | null
  nomorHandphone?: string | null
  ktpProvinsiId?: number | null
  ktpKabkotaId?: number | null
  ktpKecamatanId?: number | null
  ktpKelurahanId?: number | null
  ktpKodePos?: string | null
  ktpRt?: string | null
  ktpRw?: string | null
  ktpAlamatLengkap?: string | null
  domisiliBerbedaKtp?: boolean
  domProvinsiId?: number | null
  domKabkotaId?: number | null
  domKecamatanId?: number | null
  domKelurahanId?: number | null
  domKodePos?: string | null
  domRt?: string | null
  domRw?: string | null
  domAlamatLengkap?: string | null
  statusKepemilikanRumah?: string | null
  lamaTinggalTahun?: number | null
  lamaTinggalBulan?: number | null
  teleponRumah?: string | null
  statusPekerjaan?: string | null
  namaPerusahaan?: string | null
  bidangUsaha?: string | null
  jabatan?: string | null
  tanggalMasukKerja?: string | null
  statusKepegawaian?: string | null
  teleponKantor?: string | null
  npwpPerusahaan?: string | null
  alamatKantor?: string | null
  penghasilanPokok?: number | null
  tunjanganTetap?: number | null
  tunjanganTidakTetap?: number | null
  penghasilanLainnya?: number | null
  biayaRumahTangga?: number | null
  cicilanKreditLain?: number | null
  biayaPendidikan?: number | null
  biayaLainnya?: number | null
  ktpLat?: number | null
  ktpLng?: number | null
  domLat?: number | null
  domLng?: number | null
  kantorLat?: number | null
  kantorLng?: number | null
  kontakDarurat?: KontakDarurat[]
}

export type Debitur = CreateDebiturPayload & {
  id: number
  cif: string
  jenisNasabah: string
  aktif: boolean
  status: 'DRAFT' | 'COMPLETE' | string
  totalPenghasilan?: number
  totalPengeluaran?: number
  sisaPenghasilan?: number
  fotoNasabahPath?: string | null
  fotoKtpPath?: string | null
  fotoNpwpPath?: string | null
  fotoLokasiKtpPath?: string | null
  fotoLokasiDomPath?: string | null
  fotoLokasiKantorPath?: string | null
  createdAt: string
  pengkinianMenunggu?: boolean
}

export type Wilayah = {
  id: number
  kode: string
  nama: string
  level: number
  parentId: number | null
  kodePos: string | null
}

export type CheckNikResult = {
  available: boolean
  message: string
  conflictId: number | null
  conflictCif: string | null
}

type MessageBody = { message?: string }

async function parseJsonSafe(response: Response): Promise<MessageBody & Record<string, unknown>> {
  try {
    return await response.json()
  } catch {
    return {}
  }
}

export async function listDebitur(): Promise<DebiturListItem[]> {
  const response = await fetch('/api/debitur', { credentials: 'include' })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error(body.message ?? 'Gagal memuat daftar debitur')
  }
  return (await response.json()) as DebiturListItem[]
}

/** Picker nasabah Module 3 — default hanya aktif. Hak menu NASABAH atau KREDIT. */
export async function lookupDebitur(params?: {
  q?: string
  aktifOnly?: boolean
}): Promise<DebiturListItem[]> {
  const qs = new URLSearchParams()
  if (params?.q != null && params.q.trim() !== '') qs.set('q', params.q.trim())
  if (params?.aktifOnly === false) qs.set('aktifOnly', 'false')
  else qs.set('aktifOnly', 'true')
  const url = `/api/debitur/lookup?${qs}`
  const response = await fetch(url, { credentials: 'include' })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error(body.message ?? 'Gagal mencari debitur')
  }
  return (await response.json()) as DebiturListItem[]
}

export async function checkNik(nik: string, excludeId?: number | null): Promise<CheckNikResult> {
  const qs = new URLSearchParams({ nik })
  if (excludeId != null) qs.set('excludeId', String(excludeId))
  const response = await fetch(`/api/debitur/check-nik?${qs}`, { credentials: 'include' })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error(body.message ?? 'Gagal memeriksa NIK')
  }
  return (await response.json()) as CheckNikResult
}

export async function createDebitur(payload: {
  data: CreateDebiturPayload
  fotoNasabah?: File | null
  fotoKtp?: File | null
  fotoNpwp?: File | null
  fotoLokasiKtp?: File | null
  fotoLokasiDom?: File | null
  fotoLokasiKantor?: File | null
  asDraft?: boolean
}): Promise<{ message: string; debitur: Debitur }> {
  const qs = payload.asDraft ? '?asDraft=true' : ''
  const form = new FormData()
  form.append('data', new Blob([JSON.stringify(payload.data)], { type: 'application/json' }))
  if (payload.fotoNasabah) form.append('fotoNasabah', payload.fotoNasabah)
  if (payload.fotoKtp) form.append('fotoKtp', payload.fotoKtp)
  if (payload.fotoNpwp) form.append('fotoNpwp', payload.fotoNpwp)
  if (payload.fotoLokasiKtp) form.append('fotoLokasiKtp', payload.fotoLokasiKtp)
  if (payload.fotoLokasiDom) form.append('fotoLokasiDom', payload.fotoLokasiDom)
  if (payload.fotoLokasiKantor) form.append('fotoLokasiKantor', payload.fotoLokasiKantor)

  const response = await fetch(`/api/debitur${qs}`, {
    method: 'POST',
    credentials: 'include',
    body: form,
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal menyimpan debitur')
  }
  return body as { message: string; debitur: Debitur }
}

export async function getDebitur(id: number): Promise<Debitur> {
  const response = await fetch(`/api/debitur/${id}`, { credentials: 'include' })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error(body.message ?? 'Gagal memuat detail debitur')
  }
  return (await response.json()) as Debitur
}

export type UpdateDebiturPayload = CreateDebiturPayload & {
  aktif?: boolean
  pengkinianAssigneeUserId?: number | null
  pengkinianJalur?: 'REMOTE' | 'MEJA' | string | null
  pengkinianPassword?: string | null
}

export async function updateDebitur(
  id: number,
  payload: {
    data: UpdateDebiturPayload
    fotoNasabah?: File | null
    fotoKtp?: File | null
    fotoNpwp?: File | null
    fotoLokasiKtp?: File | null
    fotoLokasiDom?: File | null
    fotoLokasiKantor?: File | null
    asDraft?: boolean
  },
): Promise<{ message: string; debitur: Debitur; otorisasiRequestId?: number | null }> {
  const qs = payload.asDraft ? '?asDraft=true' : ''
  const hasFile = Boolean(
    payload.fotoNasabah ||
      payload.fotoKtp ||
      payload.fotoNpwp ||
      payload.fotoLokasiKtp ||
      payload.fotoLokasiDom ||
      payload.fotoLokasiKantor,
  )
  if (hasFile) {
    const form = new FormData()
    form.append('data', new Blob([JSON.stringify(payload.data)], { type: 'application/json' }))
    if (payload.fotoNasabah) form.append('fotoNasabah', payload.fotoNasabah)
    if (payload.fotoKtp) form.append('fotoKtp', payload.fotoKtp)
    if (payload.fotoNpwp) form.append('fotoNpwp', payload.fotoNpwp)
    if (payload.fotoLokasiKtp) form.append('fotoLokasiKtp', payload.fotoLokasiKtp)
    if (payload.fotoLokasiDom) form.append('fotoLokasiDom', payload.fotoLokasiDom)
    if (payload.fotoLokasiKantor) form.append('fotoLokasiKantor', payload.fotoLokasiKantor)
    const response = await fetch(`/api/debitur/${id}${qs}`, {
      method: 'PUT',
      credentials: 'include',
      body: form,
    })
    const body = await parseJsonSafe(response)
    if (!response.ok) {
      throw new Error((body.message as string) ?? 'Gagal mengubah debitur')
    }
    return body as { message: string; debitur: Debitur; otorisasiRequestId?: number | null }
  }

  const response = await fetch(`/api/debitur/${id}${qs}`, {
    method: 'PUT',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload.data),
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal mengubah debitur')
  }
  return body as { message: string; debitur: Debitur; otorisasiRequestId?: number | null }
}

export async function setDebiturAktif(
  id: number,
  aktif: boolean,
): Promise<{ message: string; debitur: Debitur }> {
  const response = await fetch(`/api/debitur/${id}/aktif`, {
    method: 'PUT',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ aktif }),
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal mengubah status debitur')
  }
  return body as { message: string; debitur: Debitur }
}

export type DebiturFotoJenis =
  | 'nasabah'
  | 'ktp'
  | 'npwp'
  | 'lokasi-ktp'
  | 'lokasi-dom'
  | 'lokasi-kantor'

/** Binary foto via credentials cookie (session) untuk preview di form. */
export async function fetchDebiturFotoBlob(
  id: number,
  jenis: DebiturFotoJenis,
): Promise<Blob> {
  const response = await fetch(`/api/debitur/${id}/foto/${jenis}`, {
    credentials: 'include',
  })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error((body.message as string) ?? 'Gagal memuat foto')
  }
  return response.blob()
}

export async function listWilayah(params?: {
  level?: number
  parentId?: number
}): Promise<Wilayah[]> {
  const qs = new URLSearchParams()
  if (params?.parentId != null) qs.set('parentId', String(params.parentId))
  else if (params?.level != null) qs.set('level', String(params.level))
  const url = qs.toString() ? `/api/wilayah?${qs}` : '/api/wilayah?level=1'
  const response = await fetch(url, { credentials: 'include' })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error(body.message ?? 'Gagal memuat wilayah')
  }
  return (await response.json()) as Wilayah[]
}
