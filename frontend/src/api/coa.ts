export type CoaNode = {
  id: number
  kode: string
  nama: string
  keterangan: string | null
  level: number
  parentId: number | null
  rootLocked: boolean
  amortisasi: boolean
  usedFlag: boolean
}

export type MasterKreditPpka = {
  coaAsetPencadanganId: number | null
  coaAsetPencadanganLabel: string | null
  coaBebanPencadanganId: number | null
  coaBebanPencadanganLabel: string | null
  coaPendapatanPemulihanId: number | null
  coaPendapatanPemulihanLabel: string | null
  lengkap: boolean
  updatedAt: string
}

type MessageBody = { message?: string }

async function parseJsonSafe(response: Response): Promise<MessageBody & Record<string, unknown>> {
  try {
    return await response.json()
  } catch {
    return {}
  }
}

async function apiList<T>(url: string): Promise<T[]> {
  const response = await fetch(url, { credentials: 'include' })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error((body.message as string) ?? 'Gagal memuat data')
  }
  return (await response.json()) as T[]
}

export async function listCoaRoots(): Promise<CoaNode[]> {
  return apiList('/api/master/coa')
}

export async function listCoaLeaves(): Promise<CoaNode[]> {
  return apiList('/api/master/coa/leaves')
}

export async function getMasterTellerStub(): Promise<{ message: string; status: string }> {
  const response = await fetch('/api/master/teller', { credentials: 'include' })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal memuat Master Teller')
  }
  return body as { message: string; status: string }
}

export async function getMasterKreditStub(): Promise<{ message: string; status: string }> {
  const response = await fetch('/api/master/kredit-mapping', { credentials: 'include' })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal memuat Master Kredit')
  }
  return body as { message: string; status: string }
}

export async function getMasterKreditPpka(): Promise<MasterKreditPpka> {
  const response = await fetch('/api/master/kredit/ppka', { credentials: 'include' })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal memuat mapping PPKA')
  }
  return body as unknown as MasterKreditPpka
}

export async function updateMasterKreditPpka(payload: {
  coaAsetPencadanganId: number | null
  coaBebanPencadanganId: number | null
  coaPendapatanPemulihanId: number | null
}): Promise<{ message: string; ppka: MasterKreditPpka }> {
  const response = await fetch('/api/master/kredit/ppka', {
    method: 'PUT',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal menyimpan mapping PPKA')
  }
  return body as unknown as { message: string; ppka: MasterKreditPpka }
}
