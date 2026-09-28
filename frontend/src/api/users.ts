import type { UserMe } from './auth'

type MessageBody = {
  message?: string
}

export type UserLimits = {
  limitTeller: number | null
  limitReversal: number | null
}

export type UserDetail = {
  id: number
  username: string
  fullName: string
  sa: boolean
  active: boolean
  menus: string[]
  hakOtorisasi: string[]
  limits: UserLimits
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

export async function listUsers(): Promise<UserDetail[]> {
  const response = await fetch('/api/users', { credentials: 'include' })
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error((body.message as string) ?? 'Gagal memuat user')
  }
  return (await response.json()) as UserDetail[]
}

export async function getUser(id: number): Promise<UserDetail> {
  return api<UserDetail>(`/api/users/${id}`)
}

export async function createUser(payload: {
  username: string
  password: string
  fullName: string
  active?: boolean
  menuCodes?: string[]
}): Promise<{ message: string; user: UserDetail }> {
  return api('/api/users', { method: 'POST', body: JSON.stringify(payload) })
}

export async function updateUser(
  id: number,
  payload: { username: string; fullName: string; password?: string; active: boolean },
): Promise<{ message: string; user: UserDetail }> {
  return api(`/api/users/${id}`, { method: 'PUT', body: JSON.stringify(payload) })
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
  limits: { limitTeller: number | null; limitReversal: number | null },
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
