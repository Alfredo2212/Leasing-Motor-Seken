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
  saldoPembanding: number | null
}

/** Payload Layer 1 — ringkasan neraca. */
export type LaporanNeracaLayer1 = {
  tanggalSistem: string
  periode: string
  pembanding: string | null
  asetRows: LaporanNeracaRow[]
  kewajibanRows: LaporanNeracaRow[]
  modalRows: LaporanNeracaRow[]
  labaTahunBerjalan: number
  labaTahunBerjalanPembanding: number | null
  totalAset: number
  totalAsetPembanding: number | null
  totalKewajiban: number
  totalKewajibanPembanding: number | null
  totalModal: number
  totalModalPembanding: number | null
  totalKewajibanDanModal: number
  totalKewajibanDanModalPembanding: number | null
  balanced: boolean
  selisihNeraca: number
  /** Sisa RAK konsolidasi di sisi aset. 0 bila klop atau bukan mode 000. */
  sisaRakAktiva: number
  sisaRakAktivaPembanding: number | null
  /** Sisa RAK konsolidasi di sisi kewajiban. 0 bila klop atau bukan mode 000. */
  sisaRakPassiva: number
  sisaRakPassivaPembanding: number | null
}

export type NeracaSection = 'aset' | 'kewajiban' | 'modal'

/** Node hierarki COA aktif (L2→L5) pada Layer 2. */
export type LaporanNeracaTreeNode = {
  coaId: number
  kode: string
  nama: string
  level: number
  saldo: number
  saldoPembanding: number | null
  children: LaporanNeracaTreeNode[]
}

/** Payload Layer 2 — pohon COA di bawah root seksi. */
export type LaporanNeracaLayer2 = {
  tanggalSistem: string
  periode: string
  pembanding: string | null
  section: string
  rootCoaId: number
  rootKode: string
  rootNama: string
  tree: LaporanNeracaTreeNode[]
  totalSaldo: number
  totalSaldoPembanding: number | null
  labaTahunBerjalan: number | null
  labaTahunBerjalanPembanding: number | null
  /** Sisa RAK konsolidasi seksi ini. Null pada modal. 0 bila klop. */
  sisaRak: number | null
  sisaRakPembanding: number | null
}

export const SISA_RAK_KONSOLIDASI_LABEL = 'Sisa RAK konsolidasi'

/** Baris sisa tampil bila periode atau pembanding tidak nol. */
export function sisaRakTerlihat(
  saldo: number | null | undefined,
  pembanding: number | null | undefined,
): boolean {
  return (saldo != null && saldo !== 0) || (pembanding != null && pembanding !== 0)
}

export type NeracaQueryParams = {
  periode?: string | null
  pembanding?: string | null
  cabang?: string | null
}

function buildQuery(params?: NeracaQueryParams): string {
  const qs = new URLSearchParams()
  if (params?.cabang) qs.set('cabang', params.cabang)
  if (params?.periode) qs.set('periode', params.periode)
  if (params?.pembanding) qs.set('pembanding', params.pembanding)
  const s = qs.toString()
  return s ? `?${s}` : ''
}

/** Layer 1 — ringkasan neraca (L2 per seksi + laba + totals). */
export async function getLaporanNeracaLayer1(
  params?: NeracaQueryParams,
): Promise<LaporanNeracaLayer1> {
  return api(`/api/laporan/neraca${buildQuery(params)}`)
}

/** Layer 2 — pohon COA aktif di bawah seksi. */
export async function getLaporanNeracaLayer2(
  section: NeracaSection,
  params?: NeracaQueryParams,
): Promise<LaporanNeracaLayer2> {
  return api(`/api/laporan/neraca/${section}${buildQuery(params)}`)
}
