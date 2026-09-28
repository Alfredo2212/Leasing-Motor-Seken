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

export type TellerReversalEligible = {
  depositId: number
  loanContractId: number
  nomorRekeningKredit: string
  nomorKontrak: string | null
  noReferensiInternal: string | null
  debtorId: number | null
  debtorCif: string | null
  debtorNama: string | null
  nominal: number
  metode: string
  keterangan: string
  tanggalSetor: string
  depositStatus: string
  saldoTitipan: number | null
  depositCreatedAt: string
}

export type TellerDepositReversal = {
  id: number
  depositId: number
  loanContractId: number
  nominal: number
  alasan: string
  status: string
  coaDebitId: number | null
  coaCreditId: number | null
  otorisasiRequestId: number | null
  saldoTitipan: number | null
  createdAt: string
}

export type TellerReversalMutation = {
  message: string
  status: 'POSTED' | 'MENUNGGU_OTOR' | string
  reversal: TellerDepositReversal | null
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

export async function listReversalEligible(): Promise<TellerReversalEligible[]> {
  const response = await fetch('/api/teller/reversal/eligible', { credentials: 'include' })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error((body.message as string) ?? 'Gagal memuat daftar reversal')
  }
  return (await response.json()) as TellerReversalEligible[]
}

export async function createReversal(payload: {
  depositId: number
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
