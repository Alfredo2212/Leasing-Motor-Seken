import type { UserMe } from './auth'

type MessageBody = {
  message?: string
}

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
}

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
  menus: string[]
  hakOtorisasi: string[]
  limits: UserLimits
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
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error((body.message as string) ?? 'Gagal memuat pengguna')
  }
  return (await response.json()) as UserDetail[]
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
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Gagal mengunggah foto profil')
  }
  return body as { message: string; user: UserDetail }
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
    const body = await parseJsonSafe(response)
    throw new Error((body.message as string) ?? 'Gagal mengekspor data pengguna')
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

export async function replaceUserHak(
  id: number,
  hakCodes: string[],
): Promise<{ message: string; user: UserDetail }> {
  return api(`/api/users/${id}/hak`, {
    method: 'PUT',
    body: JSON.stringify({ hakCodes }),
  })
}

export async function updateUserLimits(
  id: number,
  limits: UserLimits,
): Promise<{ message: string; user: UserDetail }> {
  return api(`/api/users/${id}/limits`, {
    method: 'PUT',
    body: JSON.stringify(limits),
  })
}

export async function fetchMenuCatalog(): Promise<MenuCatalogItem[]> {
  const response = await fetch('/api/menus/catalog', { credentials: 'include' })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error((body.message as string) ?? 'Gagal memuat katalog menu')
  }
  return (await response.json()) as MenuCatalogItem[]
}

export async function fetchHakCatalog(): Promise<MenuCatalogItem[]> {
  const response = await fetch('/api/hak-otorisasi/catalog', { credentials: 'include' })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error((body.message as string) ?? 'Gagal memuat katalog HAK')
  }
  return (await response.json()) as MenuCatalogItem[]
}

export async function checkStubAccess(menuCode: string): Promise<void> {
  const response = await fetch(`/api/stubs/${encodeURIComponent(menuCode)}`, {
    credentials: 'include',
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error((body.message as string) ?? 'Akses menu ditolak')
  }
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
  }
}
