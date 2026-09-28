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

export type MasterKreditJenisBiaya = {
  id: number
  nama: string
  pair1CoaDebitId: number | null
  pair1CoaDebitLabel: string | null
  pair1CoaCreditId: number | null
  pair1CoaCreditLabel: string | null
  pair2CoaDebitId: number | null
  pair2CoaDebitLabel: string | null
  pair2CoaCreditId: number | null
  pair2CoaCreditLabel: string | null
  modeAmor: boolean
  pair1Lengkap: boolean
  pair2Lengkap: boolean
  mappingLengkap: boolean
  usedFlag: boolean
  updatedAt: string
}

export type MasterTellerUserOption = {
  id: number
  username: string
  fullName: string
  active: boolean
}

export type MasterTellerMappingItem = {
  mappingCode: string
  label: string
  coaDebitId: number | null
  coaDebitLabel: string | null
  coaCreditId: number | null
  coaCreditLabel: string | null
  lengkap: boolean
}

export type MasterTellerMapping = {
  userId: number
  username: string
  fullName: string
  mappings: MasterTellerMappingItem[]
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

export async function listCoaTree(): Promise<CoaNode[]> {
  return apiList('/api/master/coa/tree')
}

export async function listCoaLeaves(): Promise<CoaNode[]> {
  return apiList('/api/master/coa/leaves')
}

export async function suggestChildKode(
  parentId: number,
): Promise<{ parentId: number; childLevel: number; suggestedKode: string }> {
  const response = await fetch(`/api/master/coa/${parentId}/suggest-child`, {
    credentials: 'include',
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal mengusulkan kode anak')
  }
  return body as unknown as { parentId: number; childLevel: number; suggestedKode: string }
}

export async function createCoa(payload: {
  parentId: number
  kode?: string | null
  nama: string
  keterangan?: string | null
  amortisasi?: boolean
}): Promise<{ message: string; coa: CoaNode }> {
  const response = await fetch('/api/master/coa', {
    method: 'POST',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal menambah COA')
  }
  return body as unknown as { message: string; coa: CoaNode }
}

export async function updateCoa(
  id: number,
  payload: { nama: string; keterangan?: string | null; amortisasi?: boolean },
): Promise<{ message: string; coa: CoaNode }> {
  const response = await fetch(`/api/master/coa/${id}`, {
    method: 'PUT',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal mengubah COA')
  }
  return body as unknown as { message: string; coa: CoaNode }
}

export async function deleteCoa(id: number): Promise<{ message: string }> {
  const response = await fetch(`/api/master/coa/${id}`, {
    method: 'DELETE',
    credentials: 'include',
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal menghapus COA')
  }
  return body as { message: string }
}

export async function listMasterTellerUsers(): Promise<MasterTellerUserOption[]> {
  return apiList('/api/master/teller/users')
}

export async function getMasterTellerMapping(userId: number): Promise<MasterTellerMapping> {
  const response = await fetch(`/api/master/teller/${userId}`, { credentials: 'include' })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal memuat mapping Master Teller')
  }
  return body as unknown as MasterTellerMapping
}

export async function updateMasterTellerMapping(
  userId: number,
  mappings: { mappingCode: string; coaDebitId: number | null; coaCreditId: number | null }[],
): Promise<{ message: string; mapping: MasterTellerMapping }> {
  const response = await fetch(`/api/master/teller/${userId}`, {
    method: 'PUT',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ mappings }),
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal menyimpan mapping Master Teller')
  }
  return body as unknown as { message: string; mapping: MasterTellerMapping }
}

export async function getMasterKreditStub(): Promise<{ message: string; status: string }> {
  const response = await fetch('/api/master/kredit-mapping', { credentials: 'include' })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal memuat Master Kredit')
  }
  return body as { message: string; status: string }
}

export async function listMasterKreditJenisBiaya(): Promise<MasterKreditJenisBiaya[]> {
  return apiList('/api/master/kredit/jenis-biaya')
}

export async function createMasterKreditJenisBiaya(payload: {
  nama: string
  pair1CoaDebitId: number | null
  pair1CoaCreditId: number | null
  pair2CoaDebitId: number | null
  pair2CoaCreditId: number | null
}): Promise<{ message: string; jenis: MasterKreditJenisBiaya }> {
  const response = await fetch('/api/master/kredit/jenis-biaya', {
    method: 'POST',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal menambah jenis biaya')
  }
  return body as unknown as { message: string; jenis: MasterKreditJenisBiaya }
}

export async function updateMasterKreditJenisBiaya(
  id: number,
  payload: {
    nama: string
    pair1CoaDebitId: number | null
    pair1CoaCreditId: number | null
    pair2CoaDebitId: number | null
    pair2CoaCreditId: number | null
  },
): Promise<{ message: string; jenis: MasterKreditJenisBiaya }> {
  const response = await fetch(`/api/master/kredit/jenis-biaya/${id}`, {
    method: 'PUT',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal mengubah jenis biaya')
  }
  return body as unknown as { message: string; jenis: MasterKreditJenisBiaya }
}

export async function deleteMasterKreditJenisBiaya(id: number): Promise<{ message: string }> {
  const response = await fetch(`/api/master/kredit/jenis-biaya/${id}`, {
    method: 'DELETE',
    credentials: 'include',
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal menghapus jenis biaya')
  }
  return body as { message: string }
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
