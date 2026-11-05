export type AutoDebet = {
  threshDendaPct: number
  modeDenda: string
}

export type JtoSettings = {
  modeJto: string
}

export type HariLibur = {
  liburFixDays: number[]
  liburTambahan: string[]
  hariMasukOverride: string[]
}

export type KolekRow = {
  kol: number
  hariMin: number
  hariMax: number | null
  ppkaPct: number | null
  urutanPemotongan: string
}

export type Kolektibilitas = {
  rows: KolekRow[]
}

export type KolektibilitasPpka = {
  coaAsetPencadanganId: number | null
  coaAsetPencadanganLabel: string | null
  coaBebanPencadanganId: number | null
  coaBebanPencadanganLabel: string | null
  coaPendapatanPemulihanId: number | null
  coaPendapatanPemulihanLabel: string | null
  lengkap: boolean
  updatedAt: string
}

export type PelunasanSettings = {
  modeBunga: string
  penaltyPctDefault: number
}

export type PeringatanKredit = {
  peringatanAgunanGanda: boolean
  peringatanKolGrup: boolean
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

export async function getAutoDebet(): Promise<AutoDebet> {
  return api('/api/master/parameter/auto-debet')
}

export async function updateAutoDebet(payload: AutoDebet): Promise<{ message: string; data: AutoDebet }> {
  return api('/api/master/parameter/auto-debet', { method: 'PUT', body: JSON.stringify(payload) })
}

export async function getJto(): Promise<JtoSettings> {
  return api('/api/master/parameter/jto')
}

export async function updateJto(payload: JtoSettings): Promise<{ message: string; data: JtoSettings }> {
  return api('/api/master/parameter/jto', { method: 'PUT', body: JSON.stringify(payload) })
}

export async function getHariLibur(): Promise<HariLibur> {
  return api('/api/master/parameter/hari-libur')
}

export async function updateHariLibur(payload: HariLibur): Promise<{ message: string; data: HariLibur }> {
  return api('/api/master/parameter/hari-libur', { method: 'PUT', body: JSON.stringify(payload) })
}

export async function getKolektibilitas(): Promise<Kolektibilitas> {
  return api('/api/master/parameter/kolektibilitas')
}

export async function updateKolektibilitas(
  payload: Kolektibilitas,
): Promise<{ message: string; data: Kolektibilitas }> {
  return api('/api/master/parameter/kolektibilitas', {
    method: 'PUT',
    body: JSON.stringify(payload),
  })
}

export async function getKolektibilitasPpka(): Promise<KolektibilitasPpka> {
  return api('/api/master/parameter/kolektibilitas/ppka')
}

export async function updateKolektibilitasPpka(payload: {
  coaAsetPencadanganId: number | null
  coaBebanPencadanganId: number | null
  coaPendapatanPemulihanId: number | null
}): Promise<{ message: string; ppka: KolektibilitasPpka }> {
  return api('/api/master/parameter/kolektibilitas/ppka', {
    method: 'PUT',
    body: JSON.stringify(payload),
  })
}

export async function getPelunasan(): Promise<PelunasanSettings> {
  return api('/api/master/parameter/pelunasan-dipercepat')
}

export async function updatePelunasan(
  payload: PelunasanSettings,
): Promise<{ message: string; data: PelunasanSettings }> {
  return api('/api/master/parameter/pelunasan-dipercepat', {
    method: 'PUT',
    body: JSON.stringify(payload),
  })
}

export async function getPeringatanKredit(): Promise<PeringatanKredit> {
  return api('/api/master/parameter/peringatan-kredit')
}

export async function updatePeringatanKredit(
  payload: PeringatanKredit,
): Promise<{ message: string; data: PeringatanKredit }> {
  return api('/api/master/parameter/peringatan-kredit', {
    method: 'PUT',
    body: JSON.stringify(payload),
  })
}
