export type CoaNode = {
  id: number
  kode: string
  nama: string
  keterangan: string | null
  level: number
  parentId: number | null
  rootLocked: boolean
  amortisasi: boolean
  coaLabaRugi: boolean
  usedFlag: boolean
  aktif: boolean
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
  aktif: boolean
  updatedAt: string
}

export type MasterTransaksiUserOption = {
  id: number
  username: string
  fullName: string
  active: boolean
}

export type MasterTransaksiMappingItem = {
  mappingCode: string
  label: string
  coaDebitId: number | null
  coaDebitLabel: string | null
  coaCreditId: number | null
  coaCreditLabel: string | null
  debitRequired: boolean
  creditRequired: boolean
  debitAllowsParent: boolean
  creditAllowsParent: boolean
  debitUsesGlobalTitipan: boolean
  creditUsesGlobalTitipan: boolean
  lengkap: boolean
}

export type MasterTransaksiMapping = {
  userId: number
  username: string
  fullName: string
  mappings: MasterTransaksiMappingItem[]
  updatedAt: string
}

export type MasterTransaksiTitipan = {
  titipanNasabahCoaId: number | null
  titipanNasabahCoaLabel: string | null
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

export async function listCoaTree(): Promise<CoaNode[]> {
  return apiList('/api/master/coa/tree')
}

export async function listCoaLeaves(): Promise<CoaNode[]> {
  return apiList('/api/master/coa/leaves')
}

export async function listCoaParentsL4(): Promise<CoaNode[]> {
  return apiList('/api/master/coa/parents-l4')
}

export async function listCoaChildren(parentId: number): Promise<CoaNode[]> {
  return apiList(`/api/master/coa/${parentId}/children`)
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
  payload: {
    nama: string
    keterangan?: string | null
    amortisasi?: boolean
    coaLabaRugi?: boolean
    aktif?: boolean
  },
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

export async function listMasterTransaksiUsers(): Promise<MasterTransaksiUserOption[]> {
  return apiList('/api/master/transaksi/users')
}

export async function getMasterTransaksiMapping(userId: number): Promise<MasterTransaksiMapping> {
  const response = await fetch(`/api/master/transaksi/${userId}`, { credentials: 'include' })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal memuat mapping Master Transaksi')
  }
  return body as unknown as MasterTransaksiMapping
}

export async function updateMasterTransaksiMapping(
  userId: number,
  mappings: { mappingCode: string; coaDebitId: number | null; coaCreditId: number | null }[],
): Promise<{ message: string; mapping: MasterTransaksiMapping }> {
  const response = await fetch(`/api/master/transaksi/${userId}`, {
    method: 'PUT',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ mappings }),
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal menyimpan mapping Master Transaksi')
  }
  return body as unknown as { message: string; mapping: MasterTransaksiMapping }
}

export async function getMasterTransaksiTitipan(): Promise<MasterTransaksiTitipan> {
  const response = await fetch('/api/master/transaksi/titipan-nasabah', { credentials: 'include' })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal memuat Titipan Nasabah')
  }
  return body as unknown as MasterTransaksiTitipan
}

export async function updateMasterTransaksiTitipan(
  titipanNasabahCoaId: number | null,
): Promise<{ message: string; titipan: MasterTransaksiTitipan }> {
  const response = await fetch('/api/master/transaksi/titipan-nasabah', {
    method: 'PUT',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ titipanNasabahCoaId }),
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal menyimpan Titipan Nasabah')
  }
  return body as unknown as { message: string; titipan: MasterTransaksiTitipan }
}

export async function getMasterKreditStub(): Promise<{ message: string; status: string }> {
  const response = await fetch('/api/master/kredit-mapping', { credentials: 'include' })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal memuat Master Kredit')
  }
  return body as { message: string; status: string }
}

export async function listMasterKreditJenisBiaya(opts?: {
  aktifOnly?: boolean
}): Promise<MasterKreditJenisBiaya[]> {
  const q = opts?.aktifOnly ? '?aktif=true' : ''
  return apiList(`/api/master/kredit/jenis-biaya${q}`)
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

export async function setMasterKreditJenisBiayaAktif(
  id: number,
  aktif: boolean,
): Promise<{ message: string; jenis: MasterKreditJenisBiaya }> {
  const response = await fetch(`/api/master/kredit/jenis-biaya/${id}/aktif`, {
    method: 'PUT',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ aktif }),
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error(
      (body.message as string) ??
        (aktif ? 'Gagal mengaktifkan jenis biaya' : 'Gagal menonaktifkan jenis biaya'),
    )
  }
  return body as unknown as { message: string; jenis: MasterKreditJenisBiaya }
}
