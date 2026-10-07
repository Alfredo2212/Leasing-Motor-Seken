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

export type LaporanNasabahListItem = {
  debiturId: number
  cif: string | null
  nik: string | null
  namaLengkap: string | null
  nomorHandphone: string | null
  aktif: boolean
  jumlahRekening: number
  outstandingTotal: number
}

export type LaporanNasabahListResponse = {
  tanggalSistem: string
  items: LaporanNasabahListItem[]
}

export type LaporanNasabahListParams = {
  q?: string
  aktif?: boolean
  hasRekening?: boolean
}

export async function listLaporanNasabah(
  params: LaporanNasabahListParams = {},
): Promise<LaporanNasabahListResponse> {
  const qs = new URLSearchParams()
  if (params.q?.trim()) qs.set('q', params.q.trim())
  if (params.aktif != null) qs.set('aktif', String(params.aktif))
  if (params.hasRekening != null) qs.set('hasRekening', String(params.hasRekening))
  const suffix = qs.toString() ? `?${qs.toString()}` : ''
  return api(`/api/laporan/nasabah${suffix}`)
}

/** Ringkasan identitas Layer 2 (Phase 3 API). */
export type LaporanNasabahIdentitas = {
  cif: string | null
  nik: string | null
  nama: string | null
  hp: string | null
  alamatRingkas: string | null
  aktif: boolean
  status: string | null
}

/** Label ringan rekening kredit — tanpa saldo / drill-down. */
export type LaporanNasabahRekeningKredit = {
  loanContractId: number
  nomorRekeningKredit: string | null
  nomorKontrak: string | null
  produkKode: string | null
  produkNama: string | null
  statusKredit: string
}

export type LaporanNasabahDetail = {
  tanggalSistem: string
  debiturId: number
  identitas: LaporanNasabahIdentitas
  rekeningKredit: LaporanNasabahRekeningKredit[]
}

export async function getLaporanNasabahDetail(
  debiturId: number,
): Promise<LaporanNasabahDetail> {
  return api(`/api/laporan/nasabah/${debiturId}`)
}

/**
 * Satu baris mutasi saldo titipan per norek.
 * Debet/Kredit one-sided (Kredit = masuk, Debet = keluar).
 * `saldo` = running histori penuh setelah baris ini (filter tanggal hanya memotong tampilan).
 * Baris pertama: `source = SALDO_AWAL` (saldo sebelum `from`; debet/kredit/nominal null).
 * `source`: SALDO_AWAL | JURNAL | TELLER | AUTO_DEBET.
 */
export type LaporanNasabahMutasiItem = {
  id: number | null
  tanggal: string
  /** ISO instant posting (tampil HH:mm:ss:cs Asia/Jakarta). */
  waktu: string | null
  /** No. Transaksi tampilan (kodeTransaksi atau fallback slug). Label UI: No. Transaksi. */
  noBukti: string | null
  keteranganSistem: string | null
  keteranganUser: string | null
  norek: string | null
  loanContractId: number | null
  debet: number | null
  kredit: number | null
  nominal: number | null
  source: string | null
  saldo: number | null
}

export type LaporanNasabahMutasiResponse = {
  tanggalSistem: string
  debiturId: number
  from: string
  to: string
  items: LaporanNasabahMutasiItem[]
}

export type LaporanNasabahMutasiParams = {
  from?: string
  to?: string
  norek?: string
  loanContractId?: number
}

export async function getLaporanNasabahMutasi(
  debiturId: number,
  params: LaporanNasabahMutasiParams = {},
): Promise<LaporanNasabahMutasiResponse> {
  const qs = new URLSearchParams()
  if (params.from) qs.set('from', params.from)
  if (params.to) qs.set('to', params.to)
  if (params.norek?.trim()) qs.set('norek', params.norek.trim())
  if (params.loanContractId != null) qs.set('loanContractId', String(params.loanContractId))
  const suffix = qs.toString() ? `?${qs.toString()}` : ''
  return api(`/api/laporan/nasabah/${debiturId}/mutasi${suffix}`)
}
