export type DenahListItem = {
  debiturId: number
  cif: string
  namaLengkap: string
  aktif: boolean
}

export type DenahSlot = {
  jenis: 'DOMISILI' | 'TEMPAT_TINGGAL' | 'TEMPAT_KERJA' | string
  label: string
  alamat: string | null
  lat: number | null
  lng: number | null
  punyaFoto: boolean
  aktif: boolean
  punyaMap: boolean
  mapGeneratedAt: string | null
  titikId: number | null
}

export type DenahTambahan = {
  id: number
  label: string
  alamatTeks: string | null
  lat: number | null
  lng: number | null
  punyaFoto: boolean
  aktif: boolean
  punyaMap: boolean
  mapGeneratedAt: string | null
}

export type DenahDetail = {
  debiturId: number
  cif: string
  namaLengkap: string
  slot: DenahSlot[]
  tambahan: DenahTambahan[]
}

export type DenahGenerateResult = {
  message: string
  dibuat: number
  dilewati: number
  tanpaKoordinat: number
}

type MessageBody = { message?: string }

async function parseJsonSafe(response: Response): Promise<MessageBody> {
  try {
    return (await response.json()) as MessageBody
  } catch {
    return {}
  }
}

export async function listDenah(q?: string): Promise<DenahListItem[]> {
  const qs = q?.trim() ? `?q=${encodeURIComponent(q.trim())}` : ''
  const response = await fetch(`/api/pengajuan/denah${qs}`, { credentials: 'include' })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error(body.message ?? 'Gagal memuat daftar denah')
  }
  return (await response.json()) as DenahListItem[]
}

export async function getDenah(debiturId: number): Promise<DenahDetail> {
  const response = await fetch(`/api/pengajuan/denah/${debiturId}`, { credentials: 'include' })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error(body.message ?? 'Gagal memuat denah nasabah')
  }
  return (await response.json()) as DenahDetail
}

export async function setDenahSlotAktif(
  debiturId: number,
  jenis: string,
  aktif: boolean,
): Promise<DenahDetail> {
  const response = await fetch(`/api/pengajuan/denah/${debiturId}/slot/${jenis}/aktif`, {
    method: 'PUT',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ aktif }),
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) throw new Error(body.message ?? 'Gagal mengubah status titik')
  return body as DenahDetail
}

export async function saveDenahTambahan(input: {
  debiturId?: number
  id?: number
  label: string
  alamatTeks?: string | null
  lat?: number | null
  lng?: number | null
  aktif?: boolean
  foto?: File | null
}): Promise<DenahDetail> {
  const data = {
    label: input.label,
    alamatTeks: input.alamatTeks ?? null,
    lat: input.lat ?? null,
    lng: input.lng ?? null,
    aktif: input.aktif !== false,
  }
  const path =
    input.id != null
      ? `/api/pengajuan/denah/tambahan/${input.id}`
      : `/api/pengajuan/denah/${input.debiturId}/tambahan`
  const method = input.id != null ? 'PUT' : 'POST'
  let response: Response
  if (input.foto) {
    const form = new FormData()
    form.append('data', new Blob([JSON.stringify(data)], { type: 'application/json' }))
    form.append('foto', input.foto)
    response = await fetch(path, { method, credentials: 'include', body: form })
  } else {
    response = await fetch(path, {
      method,
      credentials: 'include',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(data),
    })
  }
  const body = await parseJsonSafe(response)
  if (!response.ok) throw new Error(body.message ?? 'Gagal menyimpan alamat tambahan')
  return body as DenahDetail
}

export async function buangDenahMap(titikId: number): Promise<DenahDetail> {
  const response = await fetch(`/api/pengajuan/denah/titik/${titikId}/buang-map`, {
    method: 'POST',
    credentials: 'include',
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) throw new Error(body.message ?? 'Gagal membuang peta')
  return body as DenahDetail
}

export async function generateDenah(debiturId: number): Promise<DenahGenerateResult> {
  const response = await fetch(`/api/pengajuan/denah/${debiturId}/generate`, {
    method: 'POST',
    credentials: 'include',
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) throw new Error(body.message ?? 'Gagal generate peta')
  return body as DenahGenerateResult
}

export async function fetchDenahBlob(url: string): Promise<Blob> {
  const response = await fetch(url, { credentials: 'include' })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error(body.message ?? 'Gagal memuat berkas denah')
  }
  return response.blob()
}
