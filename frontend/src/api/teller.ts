export type TellerRekeningLookup = {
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

export type TellerDeposit = {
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
  createdAt: string
}

export type TellerSetoranMutation = {
  message: string
  status: 'POSTED' | 'MENUNGGU_OTOR' | string
  deposit: TellerDeposit | null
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

export type TellerReversalLookup = {
  kodeTransaksi: string
  txnCode: string
  txnLabel: string
  sourceTable: string
  sourceId: number
  status: string
  tanggalTransaksi: string
  nominal: number
  keterangan: string
  userTellerId: number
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
}

export type TellerReversal = {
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

export type TellerReversalMutation = {
  message: string
  status: 'POSTED' | 'MENUNGGU_OTOR' | string
  reversal: TellerReversal | null
  otorisasiRequest: TellerSetoranMutation['otorisasiRequest']
}

type MessageBody = { message?: string }

async function parseJsonSafe(response: Response): Promise<MessageBody & Record<string, unknown>> {
  try {
    return await response.json()
  } catch {
    return {}
  }
}

export async function lookupRekeningTeller(norek: string): Promise<TellerRekeningLookup> {
  const qs = new URLSearchParams({ norek })
  const response = await fetch(`/api/teller/setoran/lookup?${qs}`, { credentials: 'include' })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal lookup rekening')
  }
  return body as unknown as TellerRekeningLookup
}

export async function listSetoranByLoan(loanContractId: number): Promise<TellerDeposit[]> {
  const qs = new URLSearchParams({ loanContractId: String(loanContractId) })
  const response = await fetch(`/api/teller/setoran?${qs}`, { credentials: 'include' })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error((body.message as string) ?? 'Gagal memuat histori setoran')
  }
  return (await response.json()) as TellerDeposit[]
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
}): Promise<TellerSetoranMutation> {
  const response = await fetch('/api/teller/setoran', {
    method: 'POST',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal menyimpan setoran')
  }
  return body as unknown as TellerSetoranMutation
}

export async function listSetoranBankOptions(): Promise<
  { id: number; kode: string; nama: string }[]
> {
  const response = await fetch('/api/teller/setoran/bank-options', { credentials: 'include' })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error((body.message as string) ?? 'Gagal memuat pilihan bank')
  }
  return (await response.json()) as { id: number; kode: string; nama: string }[]
}

export type TellerWithdrawal = {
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
  createdAt: string
}

export type TellerPenarikanMutation = {
  message: string
  status: 'POSTED' | 'MENUNGGU_OTOR' | string
  withdrawal: TellerWithdrawal | null
  otorisasiRequest: TellerSetoranMutation['otorisasiRequest']
}

export async function lookupRekeningPenarikan(norek: string): Promise<TellerRekeningLookup> {
  const qs = new URLSearchParams({ norek })
  const response = await fetch(`/api/teller/penarikan/lookup?${qs}`, { credentials: 'include' })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal lookup rekening')
  }
  return body as unknown as TellerRekeningLookup
}

export async function listPenarikanByLoan(loanContractId: number): Promise<TellerWithdrawal[]> {
  const qs = new URLSearchParams({ loanContractId: String(loanContractId) })
  const response = await fetch(`/api/teller/penarikan?${qs}`, { credentials: 'include' })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error((body.message as string) ?? 'Gagal memuat histori penarikan')
  }
  return (await response.json()) as TellerWithdrawal[]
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
}): Promise<TellerPenarikanMutation> {
  const response = await fetch('/api/teller/penarikan', {
    method: 'POST',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal menyimpan penarikan')
  }
  return body as unknown as TellerPenarikanMutation
}

export async function listPenarikanBankOptions(): Promise<
  { id: number; kode: string; nama: string }[]
> {
  const response = await fetch('/api/teller/penarikan/bank-options', { credentials: 'include' })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error((body.message as string) ?? 'Gagal memuat pilihan bank')
  }
  return (await response.json()) as { id: number; kode: string; nama: string }[]
}

export type TellerTransfer = {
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
  createdAt: string
}

export type TellerPemindahbukuanMutation = {
  message: string
  status: 'POSTED' | 'MENUNGGU_OTOR' | string
  transfer: TellerTransfer | null
  otorisasiRequest: TellerSetoranMutation['otorisasiRequest']
}

export async function lookupRekeningPemindahbukuan(
  norek: string,
): Promise<TellerRekeningLookup> {
  const qs = new URLSearchParams({ norek })
  const response = await fetch(`/api/teller/pemindahbukuan/lookup?${qs}`, {
    credentials: 'include',
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal lookup rekening')
  }
  return body as unknown as TellerRekeningLookup
}

export async function listPemindahbukuanByLoan(
  loanContractId: number,
): Promise<TellerTransfer[]> {
  const qs = new URLSearchParams({ loanContractId: String(loanContractId) })
  const response = await fetch(`/api/teller/pemindahbukuan?${qs}`, { credentials: 'include' })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error((body.message as string) ?? 'Gagal memuat histori pemindahbukuan')
  }
  return (await response.json()) as TellerTransfer[]
}

export async function createPemindahbukuan(payload: {
  nomorRekeningSumber: string
  nomorRekeningTujuan: string
  nominal: number
  keterangan: string
  assigneeUserId?: number
  jalur?: 'REMOTE' | 'MEJA'
  password?: string
}): Promise<TellerPemindahbukuanMutation> {
  const response = await fetch('/api/teller/pemindahbukuan', {
    method: 'POST',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal menyimpan pemindahbukuan')
  }
  return body as unknown as TellerPemindahbukuanMutation
}

export type TellerIncome = {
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

export type TellerPendapatanMutation = {
  message: string
  status: 'POSTED' | 'MENUNGGU_OTOR' | string
  income: TellerIncome | null
  otorisasiRequest: TellerSetoranMutation['otorisasiRequest']
}

export async function lookupRekeningPendapatan(norek: string): Promise<TellerRekeningLookup> {
  const qs = new URLSearchParams({ norek })
  const response = await fetch(`/api/teller/pendapatan/lookup?${qs}`, { credentials: 'include' })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal lookup rekening')
  }
  return body as unknown as TellerRekeningLookup
}

export async function listPendapatanBankOptions(): Promise<
  { id: number; kode: string; nama: string }[]
> {
  const response = await fetch('/api/teller/pendapatan/bank-options', { credentials: 'include' })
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
  const response = await fetch(`/api/teller/pendapatan/penempatan-options?${qs}`, {
    credentials: 'include',
  })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error((body.message as string) ?? 'Gagal memuat pilihan penempatan')
  }
  return (await response.json()) as { id: number; kode: string; nama: string }[]
}

export async function listPendapatanHistori(loanContractId?: number | null): Promise<TellerIncome[]> {
  const qs = new URLSearchParams()
  if (loanContractId != null) qs.set('loanContractId', String(loanContractId))
  const suffix = qs.toString() ? `?${qs}` : ''
  const response = await fetch(`/api/teller/pendapatan${suffix}`, { credentials: 'include' })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error((body.message as string) ?? 'Gagal memuat histori pendapatan')
  }
  return (await response.json()) as TellerIncome[]
}

export async function createPendapatan(payload: {
  nomorRekeningKredit?: string | null
  coaBankLeafId?: number | null
  coaPenempatanId: number
  nominal: number
  keterangan: string
  assigneeUserId?: number
  jalur?: 'REMOTE' | 'MEJA'
  password?: string
}): Promise<TellerPendapatanMutation> {
  const response = await fetch('/api/teller/pendapatan', {
    method: 'POST',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal menyimpan pendapatan')
  }
  return body as unknown as TellerPendapatanMutation
}

export type TellerExpense = {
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

export type TellerBiayaMutation = {
  message: string
  status: 'POSTED' | 'MENUNGGU_OTOR' | string
  expense: TellerExpense | null
  otorisasiRequest: TellerSetoranMutation['otorisasiRequest']
}

export async function lookupRekeningBiaya(norek: string): Promise<TellerRekeningLookup> {
  const qs = new URLSearchParams({ norek })
  const response = await fetch(`/api/teller/biaya/lookup?${qs}`, { credentials: 'include' })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal lookup rekening')
  }
  return body as unknown as TellerRekeningLookup
}

export async function listBiayaBankOptions(): Promise<
  { id: number; kode: string; nama: string }[]
> {
  const response = await fetch('/api/teller/biaya/bank-options', { credentials: 'include' })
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
  const response = await fetch(`/api/teller/biaya/sumber-options?${qs}`, {
    credentials: 'include',
  })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error((body.message as string) ?? 'Gagal memuat pilihan sumber')
  }
  return (await response.json()) as { id: number; kode: string; nama: string }[]
}

export async function listBiayaHistori(loanContractId?: number | null): Promise<TellerExpense[]> {
  const qs = new URLSearchParams()
  if (loanContractId != null) qs.set('loanContractId', String(loanContractId))
  const suffix = qs.toString() ? `?${qs}` : ''
  const response = await fetch(`/api/teller/biaya${suffix}`, { credentials: 'include' })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error((body.message as string) ?? 'Gagal memuat histori biaya')
  }
  return (await response.json()) as TellerExpense[]
}

export async function createBiaya(payload: {
  nomorRekeningKredit?: string | null
  coaBankLeafId?: number | null
  coaSumberId: number
  nominal: number
  keterangan: string
  assigneeUserId?: number
  jalur?: 'REMOTE' | 'MEJA'
  password?: string
}): Promise<TellerBiayaMutation> {
  const response = await fetch('/api/teller/biaya', {
    method: 'POST',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal menyimpan biaya')
  }
  return body as unknown as TellerBiayaMutation
}

export type TellerKasKasanah = {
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

export type TellerKasKasanahMutation = {
  message: string
  status: 'POSTED' | 'MENUNGGU_OTOR' | string
  movement: TellerKasKasanah | null
  otorisasiRequest: TellerSetoranMutation['otorisasiRequest']
}

export async function listKasKasanahHistori(): Promise<TellerKasKasanah[]> {
  const response = await fetch('/api/teller/kas-kasanah', { credentials: 'include' })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error((body.message as string) ?? 'Gagal memuat histori Kas Kasanah')
  }
  return (await response.json()) as TellerKasKasanah[]
}

export async function createKasKasanah(payload: {
  jenis: 'PENERIMAAN' | 'PENGEMBALIAN'
  nominal: number
  keterangan: string
  assigneeUserId?: number
  jalur?: 'REMOTE' | 'MEJA'
  password?: string
}): Promise<TellerKasKasanahMutation> {
  const response = await fetch('/api/teller/kas-kasanah', {
    method: 'POST',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal menyimpan Kas Kasanah')
  }
  return body as unknown as TellerKasKasanahMutation
}

export async function lookupReversal(kode: string): Promise<TellerReversalLookup> {
  const q = new URLSearchParams({ kode: kode.trim() })
  const response = await fetch(`/api/teller/reversal/lookup?${q}`, { credentials: 'include' })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal lookup transaksi')
  }
  return body as unknown as TellerReversalLookup
}

export async function createReversal(payload: {
  kode: string
  alasan: string
  assigneeUserId?: number
  jalur?: 'REMOTE' | 'MEJA'
  password?: string
}): Promise<TellerReversalMutation> {
  const response = await fetch('/api/teller/reversal', {
    method: 'POST',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal menyimpan reversal')
  }
  return body as unknown as TellerReversalMutation
}

export type TellerPelunasanLine = {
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

export type TellerPelunasanPreview = {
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
  penaltyPctDefault: number
  penaltyPct: number
  cutoffJto: string | null
  n: number | null
  N: number | null
  pokokComponent: number
  bungaComponent: number
  dasarPenalty: number
  penaltyAmount: number
  dendaComponent: number
  total: number
  saldoCukup: boolean
  jadwal: TellerPelunasanLine[]
}

export type TellerEarlyPayoff = {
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

export type TellerPelunasanMutation = {
  message: string
  status: 'POSTED' | 'MENUNGGU_OTOR' | string
  earlyPayoff: TellerEarlyPayoff | null
  otorisasiRequest: TellerSetoranMutation['otorisasiRequest']
}

export async function previewPelunasan(
  norek: string,
  penaltyPct?: number,
): Promise<TellerPelunasanPreview> {
  const qs = new URLSearchParams({ norek })
  if (penaltyPct != null) qs.set('penaltyPct', String(penaltyPct))
  const response = await fetch(`/api/teller/pelunasan/preview?${qs}`, { credentials: 'include' })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal hitung pelunasan')
  }
  return body as unknown as TellerPelunasanPreview
}

export async function createPelunasan(payload: {
  nomorRekeningKredit: string
  penaltyPct: number
  assigneeUserId: number
  jalur: 'REMOTE' | 'MEJA'
  password?: string
}): Promise<TellerPelunasanMutation> {
  const response = await fetch('/api/teller/pelunasan', {
    method: 'POST',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal mengajukan pelunasan')
  }
  return body as unknown as TellerPelunasanMutation
}
