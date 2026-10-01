type ErrBody = { message?: string }

async function parseJsonSafe(response: Response): Promise<ErrBody & Record<string, unknown>> {
  try {
    return await response.json()
  } catch {
    return {}
  }
}

async function api<T>(url: string, init?: RequestInit): Promise<T> {
  const response = await fetch(url, {
    credentials: 'include',
    headers: { 'Content-Type': 'application/json', ...(init?.headers ?? {}) },
    ...init,
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Permintaan gagal')
  }
  return body as T
}

export type LaporanNasabahListItem = {
  debiturId: number
  cif: string | null
  nik: string | null
  namaLengkap: string | null
  nomorHandphone: string | null
  aktif: boolean
  jumlahRekening: number
  outstandingTotal: number
}

export type LaporanNasabahListResponse = {
  tanggalSistem: string
  items: LaporanNasabahListItem[]
}

export type LaporanNasabahListParams = {
  q?: string
  aktif?: boolean
  hasRekening?: boolean
}

export async function listLaporanNasabah(
  params: LaporanNasabahListParams = {},
): Promise<LaporanNasabahListResponse> {
  const qs = new URLSearchParams()
  if (params.q?.trim()) qs.set('q', params.q.trim())
  if (params.aktif != null) qs.set('aktif', String(params.aktif))
  if (params.hasRekening != null) qs.set('hasRekening', String(params.hasRekening))
  const suffix = qs.toString() ? `?${qs.toString()}` : ''
  return api(`/api/laporan/nasabah${suffix}`)
}
