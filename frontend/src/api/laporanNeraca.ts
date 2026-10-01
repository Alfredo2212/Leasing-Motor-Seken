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
export type LaporanNeracaRow = {
  coaId: number
  kode: string
  nama: string
  level: number
  saldo: number
}

/** Payload Layer 1 — ringkasan neraca. */
export type LaporanNeracaLayer1 = {
  tanggalSistem: string
  asetRows: LaporanNeracaRow[]
  kewajibanRows: LaporanNeracaRow[]
  modalRows: LaporanNeracaRow[]
  labaTahunBerjalan: number
  totalAset: number
  totalKewajiban: number
  totalModal: number
  totalKewajibanDanModal: number
  balanced: boolean
  selisihNeraca: number
}

export type NeracaSection = 'aset' | 'kewajiban' | 'modal'

/** Node hierarki COA aktif (L2→L5) pada Layer 2. */
export type LaporanNeracaTreeNode = {
  coaId: number
  kode: string
  nama: string
  level: number
  saldo: number
  children: LaporanNeracaTreeNode[]
}

/** Payload Layer 2 — pohon COA di bawah root seksi. */
export type LaporanNeracaLayer2 = {
  tanggalSistem: string
  section: string
  rootCoaId: number
  rootKode: string
  rootNama: string
  tree: LaporanNeracaTreeNode[]
  totalSaldo: number
  labaTahunBerjalan: number | null
}

/** Layer 1 — ringkasan neraca (L2 per seksi + laba + totals). */
export async function getLaporanNeracaLayer1(): Promise<LaporanNeracaLayer1> {
  return api('/api/laporan/neraca')
}

/** Layer 2 — pohon COA aktif di bawah seksi. */
export async function getLaporanNeracaLayer2(
  section: NeracaSection,
): Promise<LaporanNeracaLayer2> {
  return api(`/api/laporan/neraca/${section}`)
}
