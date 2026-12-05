import type { UserMe } from './auth'
import { readJsonOrThrow } from './http'

export type AccountStatus = 'ACTIVE' | 'INACTIVE' | 'LOCKED'

export type UserLimits = {
  limitSetoran: number | null
  limitPenarikan: number | null
  limitPemindahbukuan: number | null
  limitPendapatan: number | null
  limitBiaya: number | null
  limitKasKasanah: number | null
  limitLedger: number | null
  limitReversal: number | null
  limitInventaris: number | null
  limitBdd: number | null
  limitPersediaan: number | null
}

/** jenis hak → list kode_cabang konkret */
export type HakByJenis = Record<string, string[]>

/** kode_cabang → limits */
export type LimitsByCabang = Record<string, UserLimits>

export type UserDetail = {
  id: number
  username: string
  fullName: string
  sa: boolean
  active: boolean
  accountStatus: AccountStatus
  nik: string | null
  email: string | null
  phone: string | null
  jabatan: string | null
  departemen: string | null
  roleLabel: string | null
  accessStartAt: string | null
  accessEndAt: string | null
  lastLoginAt: string | null
  notes: string | null
  hasAvatar: boolean
  aksesEdge: boolean
  homeBranch: string
  menus: string[]
  edgeMenus: string[]
  /** Union jenis di semua cabang */
  hakOtorisasi: string[]
  /** Limit di home cabang */
  limits: UserLimits
  hakOtorisasiByCabang?: HakByJenis
  limitsByCabang?: LimitsByCabang
}

export type UserProfilePayload = {
  username: string
  fullName: string
  password?: string
  nik?: string | null
  email?: string | null
  phone?: string | null
  jabatan?: string | null
  departemen?: string | null
  roleLabel?: string | null
  accountStatus?: AccountStatus
  accessStartAt?: string | null
  accessEndAt?: string | null
  notes?: string | null
  aksesEdge?: boolean
  homeBranch?: string
}

export type UserListFilters = {
  q?: string
  role?: string
  status?: AccountStatus | 'ALL'
}

export type MenuCatalogItem = {
  code: string
  label: string
}

async function api<T>(url: string, init?: RequestInit): Promise<T> {
  const response = await fetch(url, {
    credentials: 'include',
    headers: { 'Content-Type': 'application/json', ...(init?.headers ?? {}) },
    ...init,
  })
  return readJsonOrThrow<T>(response, 'Permintaan gagal')
}

function buildQuery(filters?: UserListFilters): string {
  const params = new URLSearchParams()
  if (filters?.q?.trim()) params.set('q', filters.q.trim())
  if (filters?.role?.trim() && filters.role !== 'ALL') params.set('role', filters.role.trim())
  if (filters?.status && filters.status !== 'ALL') params.set('status', filters.status)
  const qs = params.toString()
  return qs ? `?${qs}` : ''
}

export async function listUsers(filters?: UserListFilters): Promise<UserDetail[]> {
  const response = await fetch(`/api/users${buildQuery(filters)}`, { credentials: 'include' })
  return readJsonOrThrow<UserDetail[]>(response, 'Gagal memuat pengguna')
}

export async function getUser(id: number): Promise<UserDetail> {
  return api<UserDetail>(`/api/users/${id}`)
}

export async function createUser(payload: UserProfilePayload): Promise<{
  message: string
  user: UserDetail
}> {
  return api('/api/users', { method: 'POST', body: JSON.stringify(payload) })
}

export async function updateUser(
  id: number,
  payload: UserProfilePayload,
): Promise<{ message: string; user: UserDetail }> {
  return api(`/api/users/${id}`, { method: 'PUT', body: JSON.stringify(payload) })
}

export async function updateUserStatus(
  id: number,
  accountStatus: AccountStatus,
): Promise<{ message: string; user: UserDetail }> {
  return api(`/api/users/${id}/status`, {
    method: 'PUT',
    body: JSON.stringify({ accountStatus }),
  })
}

export async function resetUserPassword(id: number): Promise<{ message: string; user: UserDetail }> {
  return api(`/api/users/${id}/reset-password`, { method: 'POST', body: '{}' })
}

export async function resetUserFace(id: number): Promise<{ message: string; user: UserDetail }> {
  return api(`/api/users/${id}/reset-face`, { method: 'POST', body: '{}' })
}

export async function unlockUser(id: number): Promise<{ message: string; user: UserDetail }> {
  return api(`/api/users/${id}/unlock`, { method: 'POST', body: '{}' })
}

export async function uploadUserAvatar(
  id: number,
  file: File,
): Promise<{ message: string; user: UserDetail }> {
  const form = new FormData()
  form.append('avatar', file)
  const response = await fetch(`/api/users/${id}/avatar`, {
    method: 'POST',
    credentials: 'include',
    body: form,
  })
  return readJsonOrThrow(response, 'Gagal mengunggah foto profil')
}

export function userAvatarUrl(id: number, cacheBust?: number): string {
  const qs = cacheBust != null ? `?t=${cacheBust}` : ''
  return `/api/users/${id}/avatar${qs}`
}

export async function exportUsers(format: 'xlsx' | 'pdf', filters?: UserListFilters): Promise<Blob> {
  const params = new URLSearchParams()
  params.set('format', format)
  if (filters?.q?.trim()) params.set('q', filters.q.trim())
  if (filters?.role?.trim() && filters.role !== 'ALL') params.set('role', filters.role.trim())
  if (filters?.status && filters.status !== 'ALL') params.set('status', filters.status)
  const response = await fetch(`/api/users/export?${params.toString()}`, { credentials: 'include' })
  if (!response.ok) {
    // Throws after 401/must-change handling; never returns on error.
    await readJsonOrThrow(response, 'Gagal mengekspor data pengguna')
  }
  return response.blob()
}

export async function replaceUserMenus(
  id: number,
  menuCodes: string[],
): Promise<{ message: string; user: UserDetail }> {
  return api(`/api/users/${id}/menus`, {
    method: 'PUT',
    body: JSON.stringify({ menuCodes }),
  })
}

export async function replaceUserEdgeMenus(
  id: number,
  menuCodes: string[],
): Promise<{ message: string; user: UserDetail }> {
  return api(`/api/users/${id}/edge-menus`, {
    method: 'PUT',
    body: JSON.stringify({ menuCodes }),
  })
}

export async function replaceUserHak(
  id: number,
  hakByJenis: HakByJenis,
): Promise<{ message: string; user: UserDetail }> {
  return api(`/api/users/${id}/hak`, {
    method: 'PUT',
    body: JSON.stringify({ hakByJenis }),
  })
}

export async function updateUserLimits(
  id: number,
  limitsByCabang: LimitsByCabang,
): Promise<{ message: string; user: UserDetail }> {
  return api(`/api/users/${id}/limits`, {
    method: 'PUT',
    body: JSON.stringify({ limitsByCabang }),
  })
}

export async function fetchMenuCatalog(): Promise<MenuCatalogItem[]> {
  const response = await fetch('/api/menus/catalog', { credentials: 'include' })
  return readJsonOrThrow(response, 'Gagal memuat katalog menu')
}

export async function fetchEdgeMenuCatalog(): Promise<MenuCatalogItem[]> {
  const response = await fetch('/api/menus/edge-catalog', { credentials: 'include' })
  return readJsonOrThrow(response, 'Gagal memuat katalog Menu Edge')
}

export async function fetchHakCatalog(): Promise<MenuCatalogItem[]> {
  const response = await fetch('/api/hak-otorisasi/catalog', { credentials: 'include' })
  return readJsonOrThrow(response, 'Gagal memuat katalog HAK')
}

export async function checkStubAccess(menuCode: string): Promise<void> {
  const response = await fetch(`/api/stubs/${encodeURIComponent(menuCode)}`, {
    credentials: 'include',
  })
  await readJsonOrThrow(response, 'Akses menu ditolak')
}

export function asUserMe(detail: UserDetail): UserMe {
  return {
    id: detail.id,
    username: detail.username,
    fullName: detail.fullName,
    sa: detail.sa,
    active: detail.active,
    menus: detail.menus,
    hakOtorisasi: detail.hakOtorisasi,
    limits: detail.limits,
    nik: detail.nik,
    email: detail.email,
    phone: detail.phone,
    jabatan: detail.jabatan,
    departemen: detail.departemen,
    roleLabel: detail.roleLabel,
    accountStatus: detail.accountStatus,
    accessStartAt: detail.accessStartAt,
    accessEndAt: detail.accessEndAt,
    lastLoginAt: detail.lastLoginAt,
    hasAvatar: detail.hasAvatar,
    homeBranch: detail.homeBranch,
  }
}
