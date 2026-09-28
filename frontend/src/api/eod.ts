export type EodRunSummary = {
  id: number
  businessDate: string
  status: string
  startedAt: string
  finishedAt: string | null
  errorMessage: string | null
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

export type EodStatus = {
  tanggalSistem: string
  lastRun: EodRunSummary | null
  neraca: NeracaCheck | null
}

export type EodMutation = {
  message: string
  status: string
  businessDateClosed: string
  tanggalSistem: string
  eodRunId: number
  errorMessage: string | null
  neraca: NeracaCheck | null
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

export async function getEodStatus(): Promise<EodStatus> {
  return api('/api/eod/status')
}

export async function runEod(simulateFailure = false): Promise<EodMutation> {
  return api('/api/eod/run', {
    method: 'POST',
    body: JSON.stringify({ simulateFailure }),
  })
}
