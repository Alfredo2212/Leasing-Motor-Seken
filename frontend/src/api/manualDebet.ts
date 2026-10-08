import { readJsonOrThrow } from './http'

export type ManualDebetListItem = {
  scheduleId: number
  loanContractId: number
  nomorRekeningKredit: string | null
  debtorNama: string
  noAngsuran: number
  tglJatuhTempo: string
  hariTunggak: number
  sisaPokok: number
  sisaBunga: number
  denda: number
  status: string
  saldoTitipan: number
  kolSaatIni: number | null
  kolCif: number | null
}

export type ManualDebetListResponse = {
  tanggalSistem: string
  items: ManualDebetListItem[]
}

export type ManualDebetListParams = {
  search?: string
  tglFrom?: string
  tglTo?: string
  minHariTunggak?: number
  kol?: number
  kolCif?: number
}

export type ManualDebetLoanResult = {
  loanContractId: number
  nomorRekeningKredit: string | null
  totalPotong: number
  partial: boolean
  paidOff: boolean
  allocations: number
}

export type ManualDebetExecuteResponse = {
  tanggalSistem: string
  totalPotong: number
  loansProcessed: number
  loans: ManualDebetLoanResult[]
}

async function api<T>(url: string, init?: RequestInit, fallback = 'Permintaan gagal'): Promise<T> {
  const response = await fetch(url, {
    credentials: 'include',
    headers: { 'Content-Type': 'application/json', ...(init?.headers ?? {}) },
    ...init,
  })
  return readJsonOrThrow<T>(response, fallback)
}

export async function listManualDebet(
  params: ManualDebetListParams = {},
): Promise<ManualDebetListResponse> {
  const qs = new URLSearchParams()
  if (params.search?.trim()) qs.set('search', params.search.trim())
  if (params.tglFrom) qs.set('tglFrom', params.tglFrom)
  if (params.tglTo) qs.set('tglTo', params.tglTo)
  if (params.minHariTunggak != null && !Number.isNaN(params.minHariTunggak)) {
    qs.set('minHariTunggak', String(params.minHariTunggak))
  }
  if (params.kol != null && !Number.isNaN(params.kol)) {
    qs.set('kol', String(params.kol))
  }
  if (params.kolCif != null && !Number.isNaN(params.kolCif)) {
    qs.set('kolCif', String(params.kolCif))
  }
  const suffix = qs.toString() ? `?${qs.toString()}` : ''
  return api(`/api/proses/manual-debet${suffix}`, undefined, 'Gagal memuat daftar Manual Debet')
}

export async function executeManualDebet(
  scheduleIds: number[],
): Promise<ManualDebetExecuteResponse> {
  return api(
    '/api/proses/manual-debet/execute',
    {
      method: 'POST',
      body: JSON.stringify({ scheduleIds }),
    },
    'Gagal menjalankan Manual Debet',
  )
}
