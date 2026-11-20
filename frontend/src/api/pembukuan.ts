export type JournalLine = {
  lineNo: number
  coaId: number
  coaKode: string | null
  coaNama: string | null
  side: string
  nominal: number
  keteranganSistem: string | null
  keteranganUser: string | null
  kodeCabang?: string | null
}

export type JournalEntry = {
  id: number
  businessDate: string
  eventType: string
  /** No. Transaksi tampilan (kodeTransaksi bila ada; else fallback slug + stempel). Selaras mutasi nasabah / buku besar. */
  kodeTransaksi: string | null
  keterangan: string | null
  keteranganUser: string | null
  sourceType: string | null
  sourceId: number | null
  loanContractId: number | null
  eodRunId: number | null
  createdAt: string
  /** User pengolah; null → tampil SISTEM. */
  createdByUserId: number | null
  /** Username login pengolah, atau `SISTEM`. */
  createdByUsername: string
  /** User otor; null jika tanpa otorisasi. */
  authorizedByUserId: number | null
  /** Username login otor, atau `-`. */
  authorizedByUsername: string
  lines: JournalLine[]
}

/** Satu baris flat laporan jurnal (satu journal line). */
export type JournalLineRow = {
  key: string
  entryId: number
  kodeTransaksi: string
  businessDate: string
  createdAt: string
  /** Username pengolah, atau `SISTEM`. */
  user: string
  /** Username otor, atau `-`. */
  otor: string
  coaKode: string | null
  coaNama: string | null
  side: string
  debet: number | null
  kredit: number | null
  keteranganSistem: string | null
  keteranganUser: string | null
  kodeCabang?: string | null
}

export type GlRow = {
  coaId: number
  kode: string
  nama: string
  rootLabel: string
  saldoDebet: number
  saldoKredit: number
  saldo: number
}

export type NeracaCheck = {
  totalAset: number
  kewajiban: number
  modal: number
  pendapatan: number
  beban: number
  modalEfektif: number
  selisih: number
  balanced: boolean
}

type MessageBody = { message?: string }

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

export type TanggalSistem = {
  tanggalSistem: string
  dayStatus?: string
}

/** Tanggal bisnis sistem — tidak butuh menu EOD (cukup salah satu menu Pelaporan). */
export async function getTanggalSistem(): Promise<TanggalSistem> {
  return api('/api/pembukuan/tanggal-sistem')
}

export async function listJurnal(
  from?: string,
  to?: string,
  cabang?: string | null,
): Promise<JournalEntry[]> {
  const q = new URLSearchParams()
  if (from) q.set('from', from)
  if (to) q.set('to', to)
  if (cabang) q.set('cabang', cabang)
  const qs = q.toString()
  return api(`/api/pembukuan/jurnal${qs ? `?${qs}` : ''}`)
}

export async function listGl(): Promise<GlRow[]> {
  return api('/api/pembukuan/gl')
}

/** Satu baris Buku Besar: Saldo Awal atau mutasi journal line. */
export type BukuBesarItem = {
  jenisBaris: 'SALDO_AWAL' | 'MUTASI' | string
  journalLineId: number | null
  tanggal: string | null
  createdAt: string | null
  /** No. Transaksi tampilan (kodeTransaksi atau fallback slug). Label UI: No. Transaksi. */
  noBukti: string | null
  createdByUserId: number | null
  /** Username pengolah, atau `SISTEM`. */
  createdByUsername: string | null
  authorizedByUserId: number | null
  /** Username otor, atau `-`. */
  authorizedByUsername: string | null
  keteranganSistem: string | null
  keteranganUser: string | null
  debet: number | null
  kredit: number | null
  saldoRunning: number
  eventType: string | null
  sourceType: string | null
  kodeCabang?: string | null
}

/** Response mutasi Buku Besar per leaf COA. */
export type BukuBesarResponse = {
  coaId: number
  kode: string
  nama: string
  rootLabel: string
  from: string
  to: string
  tanggalSistem: string
  saldoAwal: number
  totalDebet: number
  totalKredit: number
  saldoAkhir: number
  items: BukuBesarItem[]
}

export async function getBukuBesar(
  coaId: number,
  from?: string,
  to?: string,
  cabang?: string | null,
): Promise<BukuBesarResponse> {
  const q = new URLSearchParams()
  q.set('coaId', String(coaId))
  if (from) q.set('from', from)
  if (to) q.set('to', to)
  if (cabang) q.set('cabang', cabang)
  return api(`/api/pembukuan/buku-besar?${q.toString()}`)
}

export async function getNeraca(): Promise<NeracaCheck> {
  return api('/api/pembukuan/neraca')
}
