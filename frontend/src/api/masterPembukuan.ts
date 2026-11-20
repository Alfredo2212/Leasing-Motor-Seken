import { listCoaParentsL2L4, type CoaNode } from './coa'
import { readJsonOrThrow } from './http'

export type MasterPembukuanInventaris = {
  berwujudCoaId: number | null
  berwujudCoaLabel: string | null
  tidakBerwujudCoaId: number | null
  tidakBerwujudCoaLabel: string | null
  berwujudLengkap: boolean
  tidakBerwujudLengkap: boolean
  updatedAt: string
}

export type MasterPembukuanBdd = {
  bddCoaId: number | null
  bddCoaLabel: string | null
  lengkap: boolean
  updatedAt: string
}

export type MasterPembukuanPersediaan = {
  kendaraanCoaId: number | null
  kendaraanCoaLabel: string | null
  lainnyaCoaId: number | null
  lainnyaCoaLabel: string | null
  kendaraanLengkap: boolean
  lainnyaLengkap: boolean
  updatedAt: string
}

export { listCoaParentsL2L4 }
export type { CoaNode }

export async function getMasterPembukuanInventaris(): Promise<MasterPembukuanInventaris> {
  const response = await fetch('/api/master/pembukuan/inventaris', { credentials: 'include' })
  return readJsonOrThrow<MasterPembukuanInventaris>(response, 'Gagal memuat Master Inventaris')
}

export async function updateMasterPembukuanInventaris(payload: {
  berwujudCoaId: number | null
  tidakBerwujudCoaId: number | null
}): Promise<{ message: string; inventaris: MasterPembukuanInventaris }> {
  const response = await fetch('/api/master/pembukuan/inventaris', {
    method: 'PUT',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  return readJsonOrThrow(response, 'Gagal menyimpan Master Inventaris')
}

export async function getMasterPembukuanBdd(): Promise<MasterPembukuanBdd> {
  const response = await fetch('/api/master/pembukuan/bdd', { credentials: 'include' })
  return readJsonOrThrow<MasterPembukuanBdd>(response, 'Gagal memuat Master BDD')
}

export async function updateMasterPembukuanBdd(payload: {
  bddCoaId: number | null
}): Promise<{ message: string; bdd: MasterPembukuanBdd }> {
  const response = await fetch('/api/master/pembukuan/bdd', {
    method: 'PUT',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  return readJsonOrThrow(response, 'Gagal menyimpan Master BDD')
}

export async function getMasterPembukuanPersediaan(): Promise<MasterPembukuanPersediaan> {
  const response = await fetch('/api/master/pembukuan/persediaan', { credentials: 'include' })
  return readJsonOrThrow<MasterPembukuanPersediaan>(response, 'Gagal memuat Master Persediaan')
}

export async function updateMasterPembukuanPersediaan(payload: {
  kendaraanCoaId: number | null
  lainnyaCoaId: number | null
}): Promise<{ message: string; persediaan: MasterPembukuanPersediaan }> {
  const response = await fetch('/api/master/pembukuan/persediaan', {
    method: 'PUT',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  return readJsonOrThrow(response, 'Gagal menyimpan Master Persediaan')
}
