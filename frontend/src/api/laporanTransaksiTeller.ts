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
export const TRANSAKSI_TELLER_JENIS_OPTIONS: { value: string; label: string }[] = [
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

export type LaporanTransaksiTellerListItem = {
  kodeTransaksi: string
  waktu: string
  tanggalBisnis: string
  userId: number | null
  userUsername: string | null
  userNama: string | null
  txnCode: string
  jenisLabel: string
  keterangan: string | null
  nominal: number
  status: 'POSTED' | 'REVERSED' | string
  cif: string | null
  namaNasabah: string | null
  norek: string | null
}

export type LaporanTransaksiTellerListResponse = {
  tanggalSistem: string
  from: string
  to: string
  items: LaporanTransaksiTellerListItem[]
}

export type LaporanTransaksiTellerListParams = {
  from?: string
  to?: string
  userId?: number
  txnCode?: string
  q?: string
}

export async function listTransaksiTeller(
  params: LaporanTransaksiTellerListParams = {},
): Promise<LaporanTransaksiTellerListResponse> {
  const qs = new URLSearchParams()
  if (params.from) qs.set('from', params.from)
  if (params.to) qs.set('to', params.to)
  if (params.userId != null) qs.set('userId', String(params.userId))
  if (params.txnCode?.trim()) qs.set('txnCode', params.txnCode.trim())
  if (params.q?.trim()) qs.set('q', params.q.trim())
  const suffix = qs.toString() ? `?${qs.toString()}` : ''
  return api(`/api/laporan/transaksi-teller${suffix}`)
}
