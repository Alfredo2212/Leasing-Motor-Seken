export type ProdukBiayaItem = {
  jenisBiayaId: number
  namaJenisBiaya: string | null
  nominalDefault: number
}

export type Produk = {
  id: number
  kode: string
  nama: string
  aktif: boolean
  keterangan: string | null
  pokokCoaDebitId: number | null
  pokokCoaDebitLabel: string | null
  pokokCoaCreditId: number | null
  pokokCoaCreditLabel: string | null
  bungaCoaDebitId: number | null
  bungaCoaDebitLabel: string | null
  bungaCoaCreditId: number | null
  bungaCoaCreditLabel: string | null
  dendaCoaDebitId: number | null
  dendaCoaDebitLabel: string | null
  dendaCoaCreditId: number | null
  dendaCoaCreditLabel: string | null
  modeBungaPelunasan: string | null
  modePenaltyPelunasan: string | null
  penaltyPctDefault: number | null
  penaltyCoaDebitId: number | null
  penaltyCoaDebitLabel: string | null
  penaltyCoaCreditId: number | null
  penaltyCoaCreditLabel: string | null
  sukuBungaFlatDefault: number | null
  pokokCoaLengkap: boolean
  bungaCoaLengkap: boolean
  dendaCoaLengkap: boolean
  penaltyCoaLengkap: boolean
  pelunasanLengkap: boolean
  biaya: ProdukBiayaItem[]
}

export type ProdukPayload = {
  kode: string
  nama: string
  aktif: boolean
  keterangan?: string | null
  pokokCoaDebitId?: number | null
  pokokCoaCreditId?: number | null
  bungaCoaDebitId?: number | null
  bungaCoaCreditId?: number | null
  dendaCoaDebitId?: number | null
  dendaCoaCreditId?: number | null
  sukuBungaFlatDefault?: number | null
  biaya?: { jenisBiayaId: number; nominalDefault: number }[]
}

export type ProdukPelunasanPayload = {
  modeBungaPelunasan: string
  modePenaltyPelunasan: string
  penaltyPctDefault: number
  penaltyCoaDebitId?: number | null
  penaltyCoaCreditId?: number | null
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

async function apiList<T>(url: string): Promise<T[]> {
  const response = await fetch(url, { credentials: 'include' })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error((body.message as string) ?? 'Gagal memuat data')
  }
  return (await response.json()) as T[]
}

export async function listProduk(): Promise<Produk[]> {
  return apiList('/api/master/produk')
}

export async function getProduk(id: number): Promise<Produk> {
  return api(`/api/master/produk/${id}`)
}

export async function createProduk(
  payload: ProdukPayload,
): Promise<{ message: string; produk: Produk }> {
  return api('/api/master/produk', { method: 'POST', body: JSON.stringify(payload) })
}

export async function updateProduk(
  id: number,
  payload: ProdukPayload,
): Promise<{ message: string; produk: Produk }> {
  return api(`/api/master/produk/${id}`, { method: 'PUT', body: JSON.stringify(payload) })
}

export async function updateProdukPelunasan(
  id: number,
  payload: ProdukPelunasanPayload,
): Promise<{ message: string; produk: Produk }> {
  return api(`/api/master/produk/${id}/pelunasan`, {
    method: 'PUT',
    body: JSON.stringify(payload),
  })
}
