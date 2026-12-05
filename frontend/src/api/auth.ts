import { logInterface } from '../audit/interfaceAudit'
import { LicenseLockedError, licenseLockNotice } from '../license/licenseDisplay'
import { parseJsonSafe, readJsonOrThrow } from './http'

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

export type AccountStatusMe = 'ACTIVE' | 'INACTIVE' | 'LOCKED'

export type UserMe = {
  id: number
  username: string
  fullName: string
  sa: boolean
  active?: boolean
  mustChangePassword?: boolean
  passwordExpired?: boolean
  passwordDaysLeft?: number | null
  lastLoginAt?: string | null
  sessionIdleMinutes?: number
  menus?: string[]
  hakOtorisasi?: string[]
  limits?: UserLimits
  nik?: string | null
  email?: string | null
  phone?: string | null
  jabatan?: string | null
  departemen?: string | null
  roleLabel?: string | null
  accountStatus?: AccountStatusMe | string | null
  accessStartAt?: string | null
  accessEndAt?: string | null
  hasAvatar?: boolean
  homeBranch?: string | null
}

export type OwnProfilePayload = {
  fullName: string
  nik?: string | null
  email?: string | null
  phone?: string | null
  jabatan?: string | null
  departemen?: string | null
}

type MessageBody = {
  message?: string
}

export async function fetchMe(): Promise<UserMe | null> {
  const response = await fetch('/api/me', {
    method: 'GET',
    credentials: 'include',
  })
  if (response.status === 401) {
    return null
  }
  return readJsonOrThrow<UserMe>(response, 'Gagal memeriksa sesi')
}

export async function updateOwnProfile(
  payload: OwnProfilePayload,
): Promise<{ message: string; user: UserMe }> {
  const response = await fetch('/api/me/profile', {
    method: 'PATCH',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  const body = await readJsonOrThrow<{ message?: string; user?: UserMe }>(
    response,
    'Gagal memperbarui profil',
  )
  if (!body.user) {
    throw new Error('Respons profil tidak valid')
  }
  return { message: body.message ?? 'Profil berhasil diperbarui', user: body.user }
}

export async function uploadOwnAvatar(
  file: File,
): Promise<{ message: string; user: UserMe }> {
  const form = new FormData()
  form.append('avatar', file)
  const response = await fetch('/api/me/avatar', {
    method: 'POST',
    credentials: 'include',
    body: form,
  })
  const body = await readJsonOrThrow<{ message?: string; user?: UserMe }>(
    response,
    'Gagal mengunggah foto profil',
  )
  if (!body.user) {
    throw new Error('Respons unggah foto tidak valid')
  }
  return { message: body.message ?? 'Foto profil berhasil diunggah', user: body.user }
}

export function meAvatarUrl(cacheBust?: number): string {
  const qs = cacheBust != null ? `?t=${cacheBust}` : ''
  return `/api/me/avatar${qs}`
}

/** Binary avatar via credentials cookie (session) untuk preview yang andal. */
export async function fetchMeAvatarBlob(cacheBust?: number): Promise<Blob> {
  const response = await fetch(meAvatarUrl(cacheBust), { credentials: 'include' })
  if (!response.ok) {
    throw new Error('Gagal memuat foto profil')
  }
  return response.blob()
}

export async function login(
  username: string,
  password: string,
): Promise<{ message: string; user: UserMe }> {
  const response = await fetch('/api/auth/login', {
    method: 'POST',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ username, password }),
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    const notice = licenseLockNotice(response.status, body)
    const text = notice ?? (typeof body.message === 'string' ? body.message : 'Login gagal')
    if (notice) {
      throw new LicenseLockedError(text)
    }
    throw new Error(text)
  }
  const user = body.user as UserMe | undefined
  if (!user) {
    throw new Error('Respons login tidak valid')
  }
  const message =
    typeof body.message === 'string' ? body.message : 'Login berhasil'
  logInterface({
    action: 'LOGIN',
    page: typeof window !== 'undefined' ? window.location.pathname : '/login',
    detail: `user=${user.username}`,
  })
  return { message, user }
}

export async function logout(): Promise<string> {
  // Tunggu singkat agar baris audit tertulis sebelum sesi dihapus.
  await logInterface({
    action: 'LOGOUT',
    page: typeof window !== 'undefined' ? window.location.pathname : '/',
  })
  const response = await fetch('/api/auth/logout', {
    method: 'POST',
    credentials: 'include',
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error(
      typeof body.message === 'string' ? body.message : 'Logout gagal',
    )
  }
  return typeof body.message === 'string' ? body.message : 'Logout berhasil'
}

export async function changePassword(
  oldPassword: string,
  newPassword: string,
): Promise<string> {
  const response = await fetch('/api/auth/change-password', {
    method: 'POST',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ oldPassword, newPassword }),
  })
  const body = await readJsonOrThrow<MessageBody>(response, 'Gagal mengubah password')
  return body.message ?? 'Password berhasil diubah'
}
