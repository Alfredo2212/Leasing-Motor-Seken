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

/** Label jenis XX 01–15 (selaras TransaksiTxnCodes.labelOf). */
export const TRANSAKSI_JENIS_OPTIONS: { value: string; label: string }[] = [
  { value: '01', label: '01 — Setoran Tunai' },
  { value: '02', label: '02 — Setoran Non Tunai' },
  { value: '03', label: '03 — Penarikan Tunai' },
  { value: '04', label: '04 — Penarikan Non Tunai' },
  { value: '05', label: '05 — Pemindahbukuan' },
  { value: '06', label: '06 — Pendapatan Tunai' },
  { value: '07', label: '07 — Pendapatan Non Tunai' },
  { value: '08', label: '08 — Pendapatan via Titipan' },
  { value: '09', label: '09 — Biaya Tunai' },
  { value: '10', label: '10 — Biaya Non Tunai' },
  { value: '11', label: '11 — Biaya via Titipan' },
  { value: '12', label: '12 — Penerimaan Kas Kasanah' },
  { value: '13', label: '13 — Pengembalian Kas Kasanah' },
  { value: '14', label: '14 — Reversal' },
  { value: '15', label: '15 — Ledger Lokal' },
]

export type LaporanTransaksiListItem = {
  kodeTransaksi: string
  waktu: string
  tanggalBisnis: string
  userId: number | null
  userUsername: string | null
  userNama: string | null
  /** Username otor, atau `-`. */
  otorUsername: string | null
  txnCode: string
  jenisLabel: string
  keterangan: string | null
  nominal: number
  status: 'POSTED' | 'REVERSED' | string
  cif: string | null
  namaNasabah: string | null
  norek: string | null
  kodeCabang: string | null
}

export type LaporanTransaksiListResponse = {
  tanggalSistem: string
  from: string
  to: string
  items: LaporanTransaksiListItem[]
}

export type LaporanTransaksiListParams = {
  from?: string
  to?: string
  userId?: number
  txnCode?: string
  q?: string
  cabang?: string
}

export async function listLaporanTransaksi(
  params: LaporanTransaksiListParams = {},
): Promise<LaporanTransaksiListResponse> {
  const qs = new URLSearchParams()
  if (params.from) qs.set('from', params.from)
  if (params.to) qs.set('to', params.to)
  if (params.userId != null) qs.set('userId', String(params.userId))
  if (params.txnCode?.trim()) qs.set('txnCode', params.txnCode.trim())
  if (params.q?.trim()) qs.set('q', params.q.trim())
  if (params.cabang?.trim()) qs.set('cabang', params.cabang.trim())
  const suffix = qs.toString() ? `?${qs.toString()}` : ''
  return api(`/api/laporan/transaksi${suffix}`)
}

/** Satu baris posting COA (side D = Debit, C = Kredit). */
export type LaporanTransaksiJournalLine = {
  lineNo: number
  coaKode: string | null
  coaNama: string | null
  side: 'D' | 'C' | string
  nominal: number
  keteranganSistem: string | null
  keteranganUser: string | null
  /** Tag cabang baris jurnal. */
  kodeCabang?: string | null
}

export type LaporanTransaksiDetail = {
  tanggalSistem: string
  kodeTransaksi: string
  txnCode: string
  jenisLabel: string | null
  status: 'POSTED' | 'REVERSED' | string
  tanggal: string | null
  waktu: string | null
  metode: string | null
  channel: string | null
  jenis: string | null
  userId: number | null
  userUsername: string | null
  userNama: string | null
  debiturId: number | null
  cif: string | null
  namaNasabah: string | null
  norek: string | null
  norekTujuan: string | null
  loanContractId: number | null
  loanContractIdTujuan: number | null
  noKontrak: string | null
  noKontrakTujuan: string | null
  nominal: number
  keterangan: string | null
  keteranganSistem: string | null
  /** Journal user note; prefer `keterangan` for display, fallback to this. */
  keteranganUser: string | null
  coaDebitId: number | null
  coaDebitKode: string | null
  coaDebitNama: string | null
  coaCreditId: number | null
  coaCreditKode: string | null
  coaCreditNama: string | null
  sourceTable: string | null
  sourceId: number | null
  sourceTxnCode: string | null
  kodeTransaksiAsal: string | null
  kodeTransaksiReversal: string | null
  journalEntryId: number | null
  journalBusinessDate: string | null
  journalEventType: string | null
  /** User pengolah jurnal; null jika jurnal hilang. */
  journalCreatedByUserId: number | null
  /** Username login pengolah, atau `SISTEM`; null jika jurnal hilang. */
  journalCreatedByUsername: string | null
  /** User otor jurnal; null jika tanpa otor / jurnal hilang. */
  journalAuthorizedByUserId: number | null
  /** Username login otor, atau `-`; null jika jurnal hilang. */
  journalAuthorizedByUsername: string | null
  journalMissing: boolean
  peringatan: string | null
  lines: LaporanTransaksiJournalLine[]
}

export async function getLaporanTransaksiDetail(
  kodeTransaksi: string,
): Promise<LaporanTransaksiDetail> {
  const kode = kodeTransaksi.trim()
  if (!kode) {
    throw new Error('Kode transaksi tidak valid')
  }
  return api(`/api/laporan/transaksi/${encodeURIComponent(kode)}`)
}
