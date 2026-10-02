import { logInterface } from '../audit/interfaceAudit'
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
}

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
    throw new Error(
      typeof body.message === 'string' ? body.message : 'Login gagal',
    )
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
