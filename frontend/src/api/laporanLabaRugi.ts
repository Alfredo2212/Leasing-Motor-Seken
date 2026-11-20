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

/** Baris L2 (anak langsung root) pada Layer 1. */
export type LaporanLabaRugiRow = {
  coaId: number
  kode: string
  nama: string
  level: number
  saldo: number
  saldoPembanding: number | null
}

/** Payload Layer 1 — ringkasan laba rugi. */
export type LaporanLabaRugiLayer1 = {
  tanggalSistem: string
  periode: string
  pembanding: string | null
  pendapatanRows: LaporanLabaRugiRow[]
  bebanRows: LaporanLabaRugiRow[]
  totalPendapatan: number
  totalPendapatanPembanding: number | null
  totalBeban: number
  totalBebanPembanding: number | null
  labaRugiTahunBerjalan: number
  labaRugiTahunBerjalanPembanding: number | null
}

export type LabaRugiSection = 'pendapatan' | 'beban'

/** Node hierarki COA aktif (L2→L5) pada Layer 2. */
export type LaporanLabaRugiTreeNode = {
  coaId: number
  kode: string
  nama: string
  level: number
  saldo: number
  saldoPembanding: number | null
  children: LaporanLabaRugiTreeNode[]
}

/** Payload Layer 2 — pohon COA di bawah root seksi. */
export type LaporanLabaRugiLayer2 = {
  tanggalSistem: string
  periode: string
  pembanding: string | null
  section: string
  rootCoaId: number
  rootKode: string
  rootNama: string
  tree: LaporanLabaRugiTreeNode[]
  totalSaldo: number
  totalSaldoPembanding: number | null
}

export type LabaRugiQueryParams = {
  periode?: string | null
  pembanding?: string | null
  cabang?: string | null
}

function buildQuery(params?: LabaRugiQueryParams): string {
  const qs = new URLSearchParams()
  if (params?.cabang) qs.set('cabang', params.cabang)
  if (params?.periode) qs.set('periode', params.periode)
  if (params?.pembanding) qs.set('pembanding', params.pembanding)
  const s = qs.toString()
  return s ? `?${s}` : ''
}

/** Layer 1 — ringkasan laba rugi (L2 pendapatan/beban + totals + laba rugi). */
export async function getLaporanLabaRugiLayer1(
  params?: LabaRugiQueryParams,
): Promise<LaporanLabaRugiLayer1> {
  return api(`/api/laporan/laba-rugi${buildQuery(params)}`)
}

/** Layer 2 — pohon COA aktif di bawah seksi. */
export async function getLaporanLabaRugiLayer2(
  section: LabaRugiSection,
  params?: LabaRugiQueryParams,
): Promise<LaporanLabaRugiLayer2> {
  return api(`/api/laporan/laba-rugi/${section}${buildQuery(params)}`)
}
