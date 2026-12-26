import type { CoaNode } from './coa'
import type { PrintValidasiHeader } from '../printValidasi/types'

export type TransaksiRekeningLookup = {
  loanContractId: number
  nomorRekeningKredit: string
  nomorKontrak: string | null
  noReferensiInternal: string
  status: string
  debtorId: number
  debtorCif: string | null
  debtorNama: string | null
  saldoTitipan: number
  tanggalSistem: string
}

export type TransaksiDeposit = {
  id: number
  loanContractId: number
  nomorRekeningKredit: string
  nominal: number
  metode: string
  keterangan: string
  tanggalSetor: string
  status: string
  coaDebitId: number | null
  coaCreditId: number | null
  saldoTitipan: number
  txnCode: string | null
  kodeTransaksi: string | null
  createdAt: string
}

export type TransaksiSetoranMutation = {
  message: string
  status: 'POSTED' | 'MENUNGGU_OTOR' | string
  deposit: TransaksiDeposit | null
  printValidasi: PrintValidasiHeader | null
  otorisasiRequest: {
    id: number
    jenis: string
    status: string
    jalur: string
    loanContractId: number | null
    userPengajuId: number
    assigneeUserId: number
    keterangan: string | null
    createdAt: string
    decidedAt: string | null
  } | null
}

export type TransaksiReversalLookupLine = {
  lineNo: number
  side: string
  coaId: number
  nominal: number
  keterangan: string
  kodeCabang?: string | null
}

export type TransaksiReversalLookupJournal = {
  journalEntryId: number
  eventType: string | null
  keterangan: string | null
  lines: TransaksiReversalLookupLine[]
}

export type TransaksiReversalKomplemen = {
  aspek: string
  sebelum: string
  sesudah: string
}

export type TransaksiReversalKandidat = {
  jenis: string
  identifier: string
  label: string
  tanggal: string | null
  nominal: number
  sourceId: number
  journalEntryId: number | null
  status: string
}

export type TransaksiReversalLookup = {
  kodeTransaksi: string
  txnCode: string
  txnLabel: string
  sourceTable: string
  sourceId: number
  status: string
  tanggalTransaksi: string
  nominal: number
  keterangan: string
  userTransaksiId: number
  channelOrMetode: string | null
  nomorRekening: string | null
  nomorRekeningSumber: string | null
  nomorRekeningTujuan: string | null
  coaDebitId: number | null
  coaCreditId: number | null
  loanContractId: number | null
  nomorKontrak: string | null
  debtorCif: string | null
  debtorNama: string | null
  eligible: boolean
  ineligibleReason: string | null
  createdAt: string
  /** Baris multi-line (Ledger Lokal); kosong/undefined untuk transaksi 1:1. */
  lines?: TransaksiReversalLookupLine[] | null
  kodeCabangDebit?: string | null
  kodeCabangKredit?: string | null
  jenis?: string | null
  identifier?: string | null
  pemilikUsername?: string | null
  pemilikNama?: string | null
  journals?: TransaksiReversalLookupJournal[] | null
  komplemen?: TransaksiReversalKomplemen[] | null
  turunan?: string[] | null
}

export type TransaksiReversal = {
  id: number
  txnCode: string
  kodeTransaksi: string
  sourceTxnCode: string
  sourceTable: string
  sourceId: number
  sourceKodeTransaksi: string
  loanContractId: number | null
  nominal: number
  alasan: string
  status: string
  coaDebitId: number | null
  coaCreditId: number | null
  otorisasiRequestId: number | null
  createdAt: string
}

export type TransaksiReversalMutation = {
  message: string
  status: 'POSTED' | 'MENUNGGU_OTOR' | string
  reversal: TransaksiReversal | null
  printValidasi: PrintValidasiHeader | null
  otorisasiRequest: TransaksiSetoranMutation['otorisasiRequest']
}

type MessageBody = { message?: string }

async function parseJsonSafe(response: Response): Promise<MessageBody & Record<string, unknown>> {
  try {
    return await response.json()
  } catch {
    return {}
  }
}

export async function lookupRekeningTransaksi(norek: string): Promise<TransaksiRekeningLookup> {
  const qs = new URLSearchParams({ norek })
  const response = await fetch(`/api/transaksi/setoran/lookup?${qs}`, { credentials: 'include' })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal lookup rekening')
  }
  return body as unknown as TransaksiRekeningLookup
}

export async function listSetoranByLoan(loanContractId: number): Promise<TransaksiDeposit[]> {
  const qs = new URLSearchParams({ loanContractId: String(loanContractId) })
  const response = await fetch(`/api/transaksi/setoran?${qs}`, { credentials: 'include' })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error((body.message as string) ?? 'Gagal memuat histori setoran')
  }
  return (await response.json()) as TransaksiDeposit[]
}

export async function createSetoran(payload: {
  nomorRekeningKredit: string
  nominal: number
  metode: string
  keterangan: string
  coaBankLeafId?: number | null
  assigneeUserId?: number
  jalur?: 'REMOTE' | 'MEJA'
  password?: string
}): Promise<TransaksiSetoranMutation> {
  const response = await fetch('/api/transaksi/setoran', {
    method: 'POST',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal menyimpan setoran')
  }
  return body as unknown as TransaksiSetoranMutation
}

export async function listSetoranBankOptions(): Promise<
  { id: number; kode: string; nama: string }[]
> {
  const response = await fetch('/api/transaksi/setoran/bank-options', { credentials: 'include' })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error((body.message as string) ?? 'Gagal memuat pilihan bank')
  }
  return (await response.json()) as { id: number; kode: string; nama: string }[]
}

export type TransaksiWithdrawal = {
  id: number
  loanContractId: number
  nomorRekeningKredit: string
  nominal: number
  metode: string
  keterangan: string
  tanggalTarik: string
  status: string
  coaDebitId: number | null
  coaCreditId: number | null
  saldoTitipan: number
  txnCode: string | null
  kodeTransaksi: string | null
  createdAt: string
}

export type TransaksiPenarikanMutation = {
  message: string
  status: 'POSTED' | 'MENUNGGU_OTOR' | string
  withdrawal: TransaksiWithdrawal | null
  printValidasi: PrintValidasiHeader | null
  otorisasiRequest: TransaksiSetoranMutation['otorisasiRequest']
}

export async function lookupRekeningPenarikan(norek: string): Promise<TransaksiRekeningLookup> {
  const qs = new URLSearchParams({ norek })
  const response = await fetch(`/api/transaksi/penarikan/lookup?${qs}`, { credentials: 'include' })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal lookup rekening')
  }
  return body as unknown as TransaksiRekeningLookup
}

export async function listPenarikanByLoan(loanContractId: number): Promise<TransaksiWithdrawal[]> {
  const qs = new URLSearchParams({ loanContractId: String(loanContractId) })
  const response = await fetch(`/api/transaksi/penarikan?${qs}`, { credentials: 'include' })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error((body.message as string) ?? 'Gagal memuat histori penarikan')
  }
  return (await response.json()) as TransaksiWithdrawal[]
}

export async function createPenarikan(payload: {
  nomorRekeningKredit: string
  nominal: number
  metode: string
  keterangan: string
  coaBankLeafId?: number | null
  assigneeUserId?: number
  jalur?: 'REMOTE' | 'MEJA'
  password?: string
}): Promise<TransaksiPenarikanMutation> {
  const response = await fetch('/api/transaksi/penarikan', {
    method: 'POST',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal menyimpan penarikan')
  }
  return body as unknown as TransaksiPenarikanMutation
}

export async function listPenarikanBankOptions(): Promise<
  { id: number; kode: string; nama: string }[]
> {
  const response = await fetch('/api/transaksi/penarikan/bank-options', { credentials: 'include' })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error((body.message as string) ?? 'Gagal memuat pilihan bank')
  }
  return (await response.json()) as { id: number; kode: string; nama: string }[]
}

export type TransaksiTransfer = {
  id: number
  loanContractIdSumber: number
  loanContractIdTujuan: number
  nomorRekeningSumber: string
  nomorRekeningTujuan: string
  nominal: number
  keterangan: string
  tanggalTransfer: string
  status: string
  coaTitipanId: number | null
  saldoTitipanSumber: number | null
  saldoTitipanTujuan: number | null
  txnCode: string | null
  kodeTransaksi: string | null
  createdAt: string
}

export type TransaksiPemindahbukuanMutation = {
  message: string
  status: 'POSTED' | 'MENUNGGU_OTOR' | string
  transfer: TransaksiTransfer | null
  printValidasi: PrintValidasiHeader | null
  otorisasiRequest: TransaksiSetoranMutation['otorisasiRequest']
}

export async function lookupRekeningPemindahbukuan(
  norek: string,
): Promise<TransaksiRekeningLookup> {
  const qs = new URLSearchParams({ norek })
  const response = await fetch(`/api/transaksi/pemindahbukuan/lookup?${qs}`, {
    credentials: 'include',
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal lookup rekening')
  }
  return body as unknown as TransaksiRekeningLookup
}

export async function listPemindahbukuanByLoan(
  loanContractId: number,
): Promise<TransaksiTransfer[]> {
  const qs = new URLSearchParams({ loanContractId: String(loanContractId) })
  const response = await fetch(`/api/transaksi/pemindahbukuan?${qs}`, { credentials: 'include' })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error((body.message as string) ?? 'Gagal memuat histori pemindahbukuan')
  }
  return (await response.json()) as TransaksiTransfer[]
}

export async function createPemindahbukuan(payload: {
  nomorRekeningSumber: string
  nomorRekeningTujuan: string
  nominal: number
  keterangan: string
  assigneeUserId?: number
  jalur?: 'REMOTE' | 'MEJA'
  password?: string
}): Promise<TransaksiPemindahbukuanMutation> {
  const response = await fetch('/api/transaksi/pemindahbukuan', {
    method: 'POST',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal menyimpan pemindahbukuan')
  }
  return body as unknown as TransaksiPemindahbukuanMutation
}

export type TransaksiIncome = {
  id: number
  loanContractId: number | null
  nomorRekeningKredit: string | null
  nominal: number
  channel: string
  keterangan: string
  tanggalTransaksi: string
  status: string
  coaDebitId: number | null
  coaCreditId: number | null
  saldoTitipan: number | null
  createdAt: string
}

export type TransaksiPendapatanMutation = {
  message: string
  status: 'POSTED' | 'MENUNGGU_OTOR' | string
  income: TransaksiIncome | null
  printValidasi: PrintValidasiHeader | null
  otorisasiRequest: TransaksiSetoranMutation['otorisasiRequest']
}

export async function lookupRekeningPendapatan(norek: string): Promise<TransaksiRekeningLookup> {
  const qs = new URLSearchParams({ norek })
  const response = await fetch(`/api/transaksi/pendapatan/lookup?${qs}`, { credentials: 'include' })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal lookup rekening')
  }
  return body as unknown as TransaksiRekeningLookup
}

export async function listPendapatanBankOptions(): Promise<
  { id: number; kode: string; nama: string }[]
> {
  const response = await fetch('/api/transaksi/pendapatan/bank-options', { credentials: 'include' })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error((body.message as string) ?? 'Gagal memuat pilihan bank')
  }
  return (await response.json()) as { id: number; kode: string; nama: string }[]
}

export async function listPendapatanPenempatanOptions(params: {
  norek?: string | null
  coaBankLeafId?: number | null
}): Promise<{ id: number; kode: string; nama: string }[]> {
  const qs = new URLSearchParams()
  if (params.norek) qs.set('norek', params.norek)
  if (params.coaBankLeafId != null) qs.set('coaBankLeafId', String(params.coaBankLeafId))
  const response = await fetch(`/api/transaksi/pendapatan/penempatan-options?${qs}`, {
    credentials: 'include',
  })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error((body.message as string) ?? 'Gagal memuat pilihan penempatan')
  }
  return (await response.json()) as { id: number; kode: string; nama: string }[]
}

export async function listPendapatanHistori(loanContractId?: number | null): Promise<TransaksiIncome[]> {
  const qs = new URLSearchParams()
  if (loanContractId != null) qs.set('loanContractId', String(loanContractId))
  const suffix = qs.toString() ? `?${qs}` : ''
  const response = await fetch(`/api/transaksi/pendapatan${suffix}`, { credentials: 'include' })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error((body.message as string) ?? 'Gagal memuat histori pendapatan')
  }
  return (await response.json()) as TransaksiIncome[]
}

export async function createPendapatan(payload: {
  nomorRekeningKredit?: string | null
  coaBankLeafId?: number | null
  coaPenempatanId: number
  kodeCabang?: string | null
  nominal: number
  keterangan: string
  assigneeUserId?: number
  jalur?: 'REMOTE' | 'MEJA'
  password?: string
}): Promise<TransaksiPendapatanMutation> {
  const response = await fetch('/api/transaksi/pendapatan', {
    method: 'POST',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal menyimpan pendapatan')
  }
  return body as unknown as TransaksiPendapatanMutation
}

export type TransaksiExpense = {
  id: number
  loanContractId: number | null
  nomorRekeningKredit: string | null
  nominal: number
  channel: string
  keterangan: string
  tanggalTransaksi: string
  status: string
  coaDebitId: number | null
  coaCreditId: number | null
  saldoTitipan: number | null
  createdAt: string
}

export type TransaksiBiayaMutation = {
  message: string
  status: 'POSTED' | 'MENUNGGU_OTOR' | string
  expense: TransaksiExpense | null
  printValidasi: PrintValidasiHeader | null
  otorisasiRequest: TransaksiSetoranMutation['otorisasiRequest']
}

export async function lookupRekeningBiaya(norek: string): Promise<TransaksiRekeningLookup> {
  const qs = new URLSearchParams({ norek })
  const response = await fetch(`/api/transaksi/biaya/lookup?${qs}`, { credentials: 'include' })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal lookup rekening')
  }
  return body as unknown as TransaksiRekeningLookup
}

export async function listBiayaBankOptions(): Promise<
  { id: number; kode: string; nama: string }[]
> {
  const response = await fetch('/api/transaksi/biaya/bank-options', { credentials: 'include' })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error((body.message as string) ?? 'Gagal memuat pilihan bank')
  }
  return (await response.json()) as { id: number; kode: string; nama: string }[]
}

export async function listBiayaSumberOptions(params: {
  norek?: string | null
  coaBankLeafId?: number | null
}): Promise<{ id: number; kode: string; nama: string }[]> {
  const qs = new URLSearchParams()
  if (params.norek) qs.set('norek', params.norek)
  if (params.coaBankLeafId != null) qs.set('coaBankLeafId', String(params.coaBankLeafId))
  const response = await fetch(`/api/transaksi/biaya/sumber-options?${qs}`, {
    credentials: 'include',
  })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error((body.message as string) ?? 'Gagal memuat pilihan sumber')
  }
  return (await response.json()) as { id: number; kode: string; nama: string }[]
}

export async function listBiayaHistori(loanContractId?: number | null): Promise<TransaksiExpense[]> {
  const qs = new URLSearchParams()
  if (loanContractId != null) qs.set('loanContractId', String(loanContractId))
  const suffix = qs.toString() ? `?${qs}` : ''
  const response = await fetch(`/api/transaksi/biaya${suffix}`, { credentials: 'include' })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error((body.message as string) ?? 'Gagal memuat histori biaya')
  }
  return (await response.json()) as TransaksiExpense[]
}

export async function createBiaya(payload: {
  nomorRekeningKredit?: string | null
  coaBankLeafId?: number | null
  coaSumberId: number
  kodeCabang?: string | null
  nominal: number
  keterangan: string
  assigneeUserId?: number
  jalur?: 'REMOTE' | 'MEJA'
  password?: string
}): Promise<TransaksiBiayaMutation> {
  const response = await fetch('/api/transaksi/biaya', {
    method: 'POST',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal menyimpan biaya')
  }
  return body as unknown as TransaksiBiayaMutation
}

export type TransaksiKasKasanah = {
  id: number
  jenis: string
  txnCode: string
  nominal: number
  keterangan: string
  tanggalTransaksi: string
  status: string
  coaDebitId: number | null
  coaCreditId: number | null
  createdAt: string
}

export type TransaksiKasKasanahMutation = {
  message: string
  status: 'POSTED' | 'MENUNGGU_OTOR' | string
  movement: TransaksiKasKasanah | null
  printValidasi: PrintValidasiHeader | null
  otorisasiRequest: TransaksiSetoranMutation['otorisasiRequest']
}

/** Saldo COA leaf (kas teller / kas kasanah / bank) — bentuk sama dari BE. */
export type KasTellerSaldo = {
  /** null jika user belum di-bind Kas Teller. */
  coaId: number | null
  saldo: number | null
  kode: string | null
  nama: string | null
  /** Leaf dicentang Allow Negative Saldo. */
  transaksiSaldoNol?: boolean
}

/** Alias generik untuk saldo COA leaf (kas/giro). */
export type CoaSaldo = KasTellerSaldo

export async function fetchKasTellerSaldo(): Promise<KasTellerSaldo> {
  const response = await fetch('/api/transaksi/kas-teller/saldo', { credentials: 'include' })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal memuat saldo kas teller')
  }
  return body as unknown as KasTellerSaldo
}

export async function fetchKasKasanahSaldo(): Promise<KasTellerSaldo> {
  const response = await fetch('/api/transaksi/kas-kasanah/saldo', { credentials: 'include' })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal memuat saldo kas kasanah')
  }
  return body as unknown as KasTellerSaldo
}

export async function fetchCoaSaldo(coaId: number): Promise<CoaSaldo> {
  const response = await fetch(`/api/transaksi/coa/${coaId}/saldo`, { credentials: 'include' })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal memuat saldo COA')
  }
  return body as unknown as CoaSaldo
}

export async function listKasKasanahHistori(): Promise<TransaksiKasKasanah[]> {
  const response = await fetch('/api/transaksi/kas-kasanah', { credentials: 'include' })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error((body.message as string) ?? 'Gagal memuat histori Kas Kasanah')
  }
  return (await response.json()) as TransaksiKasKasanah[]
}

export type KasKasanahVaultPecahan = {
  denominasiId: number
  nilai: number
  qty: number
}

export type KasKasanahVault = {
  kodeCabang: string
  pendingOtorKasKasanah: boolean
  pecahan: KasKasanahVaultPecahan[]
}

export async function fetchKasKasanahVault(): Promise<KasKasanahVault> {
  const response = await fetch('/api/transaksi/kas-kasanah/vault', { credentials: 'include' })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal memuat vault Kas Kasanah')
  }
  return body as unknown as KasKasanahVault
}

export async function createKasKasanah(payload: {
  jenis: 'PENERIMAAN' | 'PENGEMBALIAN'
  items: { denominasiId: number; qty: number }[]
  keterangan: string
  assigneeUserId?: number
  jalur?: 'REMOTE' | 'MEJA'
  password?: string
}): Promise<TransaksiKasKasanahMutation> {
  const response = await fetch('/api/transaksi/kas-kasanah', {
    method: 'POST',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal menyimpan Kas Kasanah')
  }
  return body as unknown as TransaksiKasKasanahMutation
}

export type TransaksiLedgerLokalLine = {
  lineNo: number
  side: 'D' | 'C' | string
  coaId: number
  nominal: number
  keterangan: string
  /** Ada bila baris jurnal membawa id unit jual. Histori terposting biasanya tidak menyimpannya. */
  persediaanId?: number | null
}

export type TransaksiLedgerLokal = {
  id: number
  txnCode: string
  nominal: number
  tanggalTransaksi: string
  status: string
  kodeTransaksi: string | null
  createdAt: string
  lines: TransaksiLedgerLokalLine[]
}

export type TransaksiLedgerLokalMutation = {
  message: string
  status: 'POSTED' | 'MENUNGGU_OTOR' | string
  movement: TransaksiLedgerLokal | null
  printValidasi: PrintValidasiHeader | null
  otorisasiRequest: TransaksiSetoranMutation['otorisasiRequest']
}

export async function listLedgerLokalHistori(): Promise<TransaksiLedgerLokal[]> {
  const response = await fetch('/api/transaksi/ledger-lokal', { credentials: 'include' })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error((body.message as string) ?? 'Gagal memuat histori Ledger Lokal')
  }
  return (await response.json()) as TransaksiLedgerLokal[]
}

/** Leaf COA picker Ledger Lokal — sudah di-gate Kas Teller (sibling / assign orang lain). */
export async function listLedgerLokalCoaLeaves(): Promise<CoaNode[]> {
  const response = await fetch('/api/transaksi/ledger-lokal/coa-leaves', {
    credentials: 'include',
  })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error((body.message as string) ?? 'Gagal memuat daftar COA leaf')
  }
  return (await response.json()) as CoaNode[]
}

/** Hint demand-deposit (shared by Tabungan & Giro). Prefer this over tabungan-hint. */
export type LedgerLokalDemandJenis = 'TABUNGAN' | 'GIRO'

export type LedgerLokalDemandHint = {
  coaId: number
  /** TABUNGAN | GIRO | null (bukan leaf di bawah induk demand). */
  jenis: LedgerLokalDemandJenis | null
  leafUnderDemand: boolean
  hasAktif: boolean
  saldo: number
}

/** @deprecated Prefer LedgerLokalDemandHint / fetchLedgerLokalDemandHint (shared by Tabungan & Giro). */
export type LedgerLokalTabunganHint = {
  coaId: number
  leafUnderTabungan: boolean
  hasAktif: boolean
  saldo: number
}

export type LedgerLokalDepositoAktifOption = {
  id: number
  nomorRekening: string
  nominal: number
  bungaPa: number
  jangkaWaktuBulan: number
  tanggalBuka: string
  tanggalJatuhTempo: string
}

export type LedgerLokalDepositoHint = {
  coaId: number
  leafUnderDeposito: boolean
  aktifCount: number
  saldo: number
  aktif: LedgerLokalDepositoAktifOption[]
}

export type LedgerLokalPersediaanUnitOption = {
  id: number
  ringkasan: string
  harga: number
  kodeCabang: string
}

export type LedgerLokalPersediaanHint = {
  coaId: number
  leafUnderPersediaanKendaraan: boolean
  units: LedgerLokalPersediaanUnitOption[]
}

export type LedgerLokalLinePayload = {
  side: 'D' | 'C'
  coaId: number
  nominal: number
  keterangan: string
  /** Tag cabang baris; default home teller bila kosong. */
  kodeCabang?: string | null
  nomorRekening?: string | null
  bungaPa?: number | null
  penutupanRekening?: boolean | null
  /** Penempatan Deposito (Debet leaf Deposito). */
  jangkaWaktuBulan?: number | null
  tanggalBuka?: string | null
  /** Pencairan Deposito (Kredit leaf Deposito) — id baris Rincian ABA AKTIF. */
  rincianAbaId?: number | null
  /** Jual tunai kendaraan (Kredit leaf persediaan) — id baris TransaksiPersediaan. */
  persediaanId?: number | null
}

/** Hint UI buka/tutup — shared by Tabungan & Giro (BE /demand-hint). */
export async function fetchLedgerLokalDemandHint(
  coaId: number,
): Promise<LedgerLokalDemandHint> {
  const response = await fetch(`/api/transaksi/ledger-lokal/demand-hint/${coaId}`, {
    credentials: 'include',
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal memuat hint rekening demand')
  }
  return body as unknown as LedgerLokalDemandHint
}

/** @deprecated Prefer fetchLedgerLokalDemandHint (shared by Tabungan & Giro). */
export async function fetchLedgerLokalTabunganHint(
  coaId: number,
): Promise<LedgerLokalTabunganHint> {
  const response = await fetch(`/api/transaksi/ledger-lokal/tabungan-hint/${coaId}`, {
    credentials: 'include',
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal memuat hint Tabungan')
  }
  return body as unknown as LedgerLokalTabunganHint
}

export async function fetchLedgerLokalDepositoHint(
  coaId: number,
): Promise<LedgerLokalDepositoHint> {
  const response = await fetch(`/api/transaksi/ledger-lokal/deposito-hint/${coaId}`, {
    credentials: 'include',
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal memuat hint Deposito')
  }
  return body as unknown as LedgerLokalDepositoHint
}

export async function fetchLedgerLokalPersediaanHint(
  coaId: number,
): Promise<LedgerLokalPersediaanHint> {
  const response = await fetch(`/api/transaksi/ledger-lokal/persediaan-hint/${coaId}`, {
    credentials: 'include',
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal memuat hint persediaan')
  }
  const hint = body as unknown as LedgerLokalPersediaanHint
  return {
    coaId: hint.coaId,
    leafUnderPersediaanKendaraan: !!hint.leafUnderPersediaanKendaraan,
    units: (hint.units ?? []).map((u) => ({
      id: Number(u.id),
      ringkasan: u.ringkasan ?? '',
      harga: typeof u.harga === 'number' ? u.harga : Number(u.harga),
      kodeCabang: String(u.kodeCabang ?? '').trim(),
    })),
  }
}

export async function createLedgerLokal(payload: {
  lines: LedgerLokalLinePayload[]
  assigneeUserId?: number
  jalur?: 'REMOTE' | 'MEJA'
  password?: string
}): Promise<TransaksiLedgerLokalMutation> {
  const response = await fetch('/api/transaksi/ledger-lokal', {
    method: 'POST',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal menyimpan Ledger Lokal')
  }
  return body as unknown as TransaksiLedgerLokalMutation
}

export async function lookupReversal(kode: string): Promise<TransaksiReversalLookup> {
  const q = new URLSearchParams({ kode: kode.trim() })
  const response = await fetch(`/api/transaksi/reversal/lookup?${q}`, { credentials: 'include' })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal lookup transaksi')
  }
  return body as unknown as TransaksiReversalLookup
}

export async function lookupReversalJenis(
  jenis: string,
  identifier: string,
): Promise<TransaksiReversalLookup> {
  const q = new URLSearchParams({ jenis: jenis.trim(), identifier: identifier.trim() })
  const response = await fetch(`/api/transaksi/reversal/lookup?${q}`, { credentials: 'include' })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal lookup transaksi')
  }
  return body as unknown as TransaksiReversalLookup
}

export async function listKandidatReversal(
  jenis: string,
  identifier: string,
): Promise<TransaksiReversalKandidat[]> {
  const q = new URLSearchParams({ jenis: jenis.trim(), identifier: identifier.trim() })
  const response = await fetch(`/api/transaksi/reversal/lookup/kandidat?${q}`, {
    credentials: 'include',
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal lookup transaksi')
  }
  return body as unknown as TransaksiReversalKandidat[]
}

export async function createReversal(payload: {
  kode?: string
  jenis?: string
  identifier?: string
  alasan: string
  assigneeUserId?: number
  jalur?: 'REMOTE' | 'MEJA'
  password?: string
}): Promise<TransaksiReversalMutation> {
  const response = await fetch('/api/transaksi/reversal', {
    method: 'POST',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal menyimpan reversal')
  }
  return body as unknown as TransaksiReversalMutation
}

export type TransaksiPelunasanLine = {
  scheduleId: number
  noAngsuran: number
  tglJatuhTempo: string
  status: string
  pokokJadwal: number
  bungaJadwal: number
  dendaJadwal: number
  pokokHitung: number
  bungaHitung: number
  dendaHitung: number
  catatanBunga: string
}

export type TransaksiPelunasanPreview = {
  loanContractId: number
  nomorRekeningKredit: string
  nomorKontrak: string | null
  noReferensiInternal: string
  debtorId: number
  debtorCif: string | null
  debtorNama: string | null
  loanStatus: string
  saldoTitipan: number
  tanggalSistem: string
  modeBunga: string
  modePenalty: string
  penaltyPctDefault: number
  penaltyPct: number
  cutoffJto: string | null
  n: number | null
  N: number | null
  pokokComponent: number
  sisaPokokEf: number
  bungaComponent: number
  maxBungaComponent: number
  dasarPenalty: number
  penaltyAmount: number
  dendaComponent: number
  maxDendaComponent: number
  total: number
  saldoCukup: boolean
  jadwal: TransaksiPelunasanLine[]
}

export type TransaksiEarlyPayoff = {
  id: number
  loanContractId: number
  nomorRekeningKredit: string
  modeBunga: string
  penaltyPct: number
  pokokComponent: number
  bungaComponent: number
  dasarPenalty: number
  penaltyAmount: number
  dendaComponent: number
  total: number
  saldoTitipanSaatAju: number
  tanggalSistem: string
  status: string
  otorisasiRequestId: number | null
  saldoTitipan: number | null
  createdAt: string
}

export type TransaksiPelunasanMutation = {
  message: string
  status: 'POSTED' | 'MENUNGGU_OTOR' | string
  earlyPayoff: TransaksiEarlyPayoff | null
  otorisasiRequest: TransaksiSetoranMutation['otorisasiRequest']
  printValidasi: PrintValidasiHeader | null
}

export async function previewPelunasan(
  norek: string,
  penaltyPct?: number,
): Promise<TransaksiPelunasanPreview> {
  const qs = new URLSearchParams({ norek })
  if (penaltyPct != null) qs.set('penaltyPct', String(penaltyPct))
  const response = await fetch(`/api/transaksi/pelunasan/preview?${qs}`, { credentials: 'include' })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal hitung pelunasan')
  }
  return body as unknown as TransaksiPelunasanPreview
}

export async function createPelunasan(payload: {
  nomorRekeningKredit: string
  penaltyPct: number
  bungaComponent: number
  dendaComponent: number
  assigneeUserId: number
  jalur: 'REMOTE' | 'MEJA'
  password?: string
}): Promise<TransaksiPelunasanMutation> {
  const response = await fetch('/api/transaksi/pelunasan', {
    method: 'POST',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal mengajukan pelunasan')
  }
  return body as unknown as TransaksiPelunasanMutation
}
