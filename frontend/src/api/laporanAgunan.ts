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

export type LaporanAgunanListItem = {
  id: number
  nomorPolisi: string | null
  merk: string | null
  tipe: string | null
  nomorRekeningKredit: string | null
  nomorKontrak: string | null
  debtorCif: string | null
  debtorNama: string | null
  nilaiTaksasi: number | null
  jumlahFoto: number
  kodeCabang: string | null
}

export type LaporanAgunanListResponse = {
  tanggalSistem: string
  items: LaporanAgunanListItem[]
}

export type LaporanAgunanListParams = {
  q?: string
  cabang?: string
}

export async function listLaporanAgunan(
  params: LaporanAgunanListParams = {},
): Promise<LaporanAgunanListResponse> {
  const qs = new URLSearchParams()
  if (params.q?.trim()) qs.set('q', params.q.trim())
  if (params.cabang?.trim()) qs.set('cabang', params.cabang.trim())
  const suffix = qs.toString() ? `?${qs.toString()}` : ''
  return api(`/api/laporan/agunan${suffix}`)
}

export type LaporanAgunanFotoItem = {
  id: number
  originalFilename: string | null
  urutan: number
  createdAt: string | null
  url: string
}

/** Detail COMPLETE — field agunan + norek ringkas + metadata foto. */
export type LaporanAgunanDetail = {
  id: number
  status: string
  nomorRekeningKredit: string | null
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
  foto: LaporanAgunanFotoItem[]
  createdAt: string | null
  updatedAt: string | null
}

export async function getLaporanAgunanDetail(
  agunanId: number,
): Promise<LaporanAgunanDetail> {
  return api(`/api/laporan/agunan/${agunanId}`)
}

/** Binary foto via credentials cookie (session). */
export async function fetchLaporanAgunanFotoBlob(
  agunanId: number,
  fotoId: number,
): Promise<Blob> {
  const response = await fetch(`/api/laporan/agunan/${agunanId}/foto/${fotoId}`, {
    credentials: 'include',
  })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error((body.message as string) ?? 'Gagal memuat foto')
  }
  return response.blob()
}
