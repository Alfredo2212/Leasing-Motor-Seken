export type JtoListItem = {
  scheduleId: number
  loanContractId: number
  nomorRekeningKredit: string | null
  nomorKontrak: string | null
  debtorNama: string
  noAngsuran: number
  tglJatuhTempo: string
  hariTunggak: number
  sisaPokok: number
  sisaBunga: number
  denda: number
  kolSaatIni: number | null
  kolCif: number | null
  status: string
  kodeCabang: string | null
}

export type JtoAsOfMode = 'LIVE' | 'PROJECTION' | 'SNAPSHOT'

export type JtoListResponse = {
  tanggalSistem: string
  asOf: string
  mode: JtoAsOfMode
  items: JtoListItem[]
}

export type JtoListParams = {
  asOf?: string
  tglFrom?: string
  tglTo?: string
  minHariTunggak?: number
  kol?: number
  kolCif?: number
  cabang?: string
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

export async function listJto(params: JtoListParams = {}): Promise<JtoListResponse> {
  const qs = new URLSearchParams()
  if (params.asOf) qs.set('asOf', params.asOf)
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
  if (params.cabang?.trim()) qs.set('cabang', params.cabang.trim())
  const suffix = qs.toString() ? `?${qs.toString()}` : ''
  return api(`/api/collection/jto${suffix}`)
}

export type KolekAsOfMode = JtoAsOfMode

export type KolekListItem = {
  loanContractId: number
  nomorRekeningKredit: string | null
  nomorKontrak: string | null
  debtorNama: string
  kolSaatIni: number | null
  kolCif: number | null
  maxHariTunggak: number
  sisaPokok: number
  sisaBunga: number
  denda: number
  saldoBerjalan: number
  kodeCabang: string | null
}

/** Ringkasan NPL (baki ACTIVE > 0). Group by KOL CIF. Rasio = (KOL CIF 3+4+5) / total, skala 0..1. */
export type KolekNplSummary = {
  bakiPerKol: Record<string, number> | Record<number, number>
  totalBaki: number
  bakiNpl: number
  nplRatio: number
  countPerKol: Record<string, number> | Record<number, number>
}

export type KolekListResponse = {
  tanggalSistem: string
  asOf: string
  mode: KolekAsOfMode
  items: KolekListItem[]
  npl: KolekNplSummary
}

export type KolekListParams = {
  asOf?: string
  kol?: number
  kolCif?: number
  minHariTunggak?: number
  cabang?: string
}

export async function listKolek(params: KolekListParams = {}): Promise<KolekListResponse> {
  const qs = new URLSearchParams()
  if (params.asOf) qs.set('asOf', params.asOf)
  if (params.kol != null && !Number.isNaN(params.kol)) {
    qs.set('kol', String(params.kol))
  }
  if (params.kolCif != null && !Number.isNaN(params.kolCif)) {
    qs.set('kolCif', String(params.kolCif))
  }
  if (params.minHariTunggak != null && !Number.isNaN(params.minHariTunggak)) {
    qs.set('minHariTunggak', String(params.minHariTunggak))
  }
  if (params.cabang?.trim()) qs.set('cabang', params.cabang.trim())
  const suffix = qs.toString() ? `?${qs.toString()}` : ''
  return api(`/api/collection/kolek${suffix}`)
}
