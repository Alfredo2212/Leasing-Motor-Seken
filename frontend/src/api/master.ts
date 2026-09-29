export type Produk = {
  id: number
  kode: string
  nama: string
  aktif: boolean
  keterangan: string | null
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

export async function createProduk(payload: {
  kode: string
  nama: string
  aktif: boolean
  keterangan?: string | null
}): Promise<{ message: string; produk: Produk }> {
  return api('/api/master/produk', { method: 'POST', body: JSON.stringify(payload) })
}

export async function updateProduk(
  id: number,
  payload: {
    kode: string
    nama: string
    aktif: boolean
    keterangan?: string | null
  },
): Promise<{ message: string; produk: Produk }> {
  return api(`/api/master/produk/${id}`, { method: 'PUT', body: JSON.stringify(payload) })
}
