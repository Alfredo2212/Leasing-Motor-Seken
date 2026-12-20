export type CoaNode = {
  id: number
  kode: string
  nama: string
  keterangan: string | null
  level: number
  parentId: number | null
  rootLocked: boolean
  amortisasi: boolean
  /** Laba / Rugi Tahun Berjalan (DB: is_coa_laba_rugi) */
  coaLabaRugi: boolean
  /** Laba / Rugi Tahun Lalu */
  coaLabaRugiTahunLalu: boolean
  /** Leaf: jurnal boleh diposting meski saldo 0 / tidak cukup */
  transaksiSaldoNol: boolean
  /** RAK leaf (Cabang §3) */
  rak: boolean
  /** Unit yang di-bind ke leaf RAK */
  rakKodeCabang: string | null
  /** Singleton leaf Kas Khasanah (DB: is_khasanah) */
  khasanah: boolean
  /** True jika centang Khasanah terkunci karena leaf sudah pernah dijurnal */
  khasanahLocked: boolean
  usedFlag: boolean
  aktif: boolean
}

export type CoaWarnaItem = {
  rootKode: string
  level: number
  colorHex: string
}

export type CoaWarnaPalette = {
  items: CoaWarnaItem[]
}

/** Defaults matching Flyway V66 seed. */
export const DEFAULT_COA_WARNA: CoaWarnaItem[] = [
  { rootKode: '100000', level: 1, colorHex: '#0B3D91' },
  { rootKode: '100000', level: 2, colorHex: '#1A56B0' },
  { rootKode: '100000', level: 3, colorHex: '#2B6CB0' },
  { rootKode: '100000', level: 4, colorHex: '#3B82C4' },
  { rootKode: '100000', level: 5, colorHex: '#60A5D8' },
  { rootKode: '200000', level: 1, colorHex: '#9A3412' },
  { rootKode: '200000', level: 2, colorHex: '#C2410C' },
  { rootKode: '200000', level: 3, colorHex: '#EA580C' },
  { rootKode: '200000', level: 4, colorHex: '#F97316' },
  { rootKode: '200000', level: 5, colorHex: '#FB923C' },
  { rootKode: '300000', level: 1, colorHex: '#14532D' },
  { rootKode: '300000', level: 2, colorHex: '#166534' },
  { rootKode: '300000', level: 3, colorHex: '#15803D' },
  { rootKode: '300000', level: 4, colorHex: '#16A34A' },
  { rootKode: '300000', level: 5, colorHex: '#4ADE80' },
  { rootKode: '400000', level: 1, colorHex: '#0E7490' },
  { rootKode: '400000', level: 2, colorHex: '#0891B2' },
  { rootKode: '400000', level: 3, colorHex: '#06B6D4' },
  { rootKode: '400000', level: 4, colorHex: '#22D3EE' },
  { rootKode: '400000', level: 5, colorHex: '#67E8F9' },
  { rootKode: '500000', level: 1, colorHex: '#9F1239' },
  { rootKode: '500000', level: 2, colorHex: '#BE123C' },
  { rootKode: '500000', level: 3, colorHex: '#E11D48' },
  { rootKode: '500000', level: 4, colorHex: '#F43F5E' },
  { rootKode: '500000', level: 5, colorHex: '#FB7185' },
]

export const COA_ROOT_LABELS: Record<string, string> = {
  '100000': 'ASET',
  '200000': 'KEWAJIBAN',
  '300000': 'EKUITAS',
  '400000': 'PENDAPATAN',
  '500000': 'BEBAN',
}

export function coaRootKodeFromAccount(kode: string): string {
  if (!kode || kode.length < 1) return '100000'
  return `${kode.charAt(0)}00000`
}

export function coaWarnaKey(rootKode: string, level: number): string {
  return `${rootKode}:${level}`
}

export function buildCoaWarnaMap(items: CoaWarnaItem[]): Map<string, string> {
  return new Map(items.map((item) => [coaWarnaKey(item.rootKode, item.level), item.colorHex]))
}

/** Lookup warna tampilan: root dari digit pertama kode × level. */
export function colorForCoaAccount(
  kode: string,
  level: number,
  warnaMap: Map<string, string>,
): string | undefined {
  if (!kode || level < 1) return undefined
  const root = coaRootKodeFromAccount(kode)
  return warnaMap.get(coaWarnaKey(root, level))
}

export function colorForCoaRoot(
  rootKode: string,
  level: number,
  warnaMap: Map<string, string>,
): string | undefined {
  if (!rootKode || level < 1) return undefined
  return warnaMap.get(coaWarnaKey(rootKode, level))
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
  /** Home cabang user yang mapping-nya sedang dibuka. */
  homeBranch?: string | null
  /** Saldo leaf Khasanah pada slice home cabang user terpilih. */
  kasKasanahSaldo?: number | null
  kasKasanahKode?: string | null
  kasKasanahNama?: string | null
}

export type MasterTransaksiTitipan = {
  titipanNasabahCoaId: number | null
  titipanNasabahCoaLabel: string | null
  lengkap: boolean
  updatedAt: string
}

export type MasterTransaksiNonTunai = {
  tabunganCoaId: number | null
  tabunganCoaLabel: string | null
  giroCoaId: number | null
  giroCoaLabel: string | null
  depositoCoaId: number | null
  depositoCoaLabel: string | null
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

/** Induk header aktif level 2–4 untuk picker Non Tunai Master Transaksi. */
export async function listCoaParentsL2L4(): Promise<CoaNode[]> {
  return apiList('/api/master/coa/parents-l2-l4')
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
    coaLabaRugiTahunLalu?: boolean
    transaksiSaldoNol?: boolean
    rak?: boolean
    rakKodeCabang?: string | null
    khasanah?: boolean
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

export async function getCoaWarna(): Promise<CoaWarnaPalette> {
  const response = await fetch('/api/master/coa/warna', { credentials: 'include' })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal memuat warna COA')
  }
  return body as unknown as CoaWarnaPalette
}

export async function updateCoaWarna(
  items: CoaWarnaItem[],
): Promise<{ message: string; data: CoaWarnaPalette }> {
  const response = await fetch('/api/master/coa/warna', {
    method: 'PUT',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ items }),
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal menyimpan warna COA')
  }
  return body as unknown as { message: string; data: CoaWarnaPalette }
}

export async function resetCoaWarna(): Promise<{ message: string; data: CoaWarnaPalette }> {
  const response = await fetch('/api/master/coa/warna/reset', {
    method: 'POST',
    credentials: 'include',
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal mereset warna COA')
  }
  return body as unknown as { message: string; data: CoaWarnaPalette }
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

export async function getMasterTransaksiNonTunai(): Promise<MasterTransaksiNonTunai> {
  const response = await fetch('/api/master/transaksi/non-tunai', { credentials: 'include' })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal memuat COA Non Tunai')
  }
  return body as unknown as MasterTransaksiNonTunai
}

export async function updateMasterTransaksiNonTunai(payload: {
  tabunganCoaId: number | null
  giroCoaId: number | null
  depositoCoaId: number | null
}): Promise<{ message: string; nonTunai: MasterTransaksiNonTunai }> {
  const response = await fetch('/api/master/transaksi/non-tunai', {
    method: 'PUT',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal menyimpan COA Non Tunai')
  }
  return body as unknown as { message: string; nonTunai: MasterTransaksiNonTunai }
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
