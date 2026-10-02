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

async function parseJsonSafe(response: Response): Promise<MessageBody & Partial<UserMe> & { user?: UserMe }> {
  try {
    return await response.json()
  } catch {
    return {}
  }
}

export async function fetchMe(): Promise<UserMe | null> {
  const response = await fetch('/api/me', {
    method: 'GET',
    credentials: 'include',
  })
  if (response.status === 401) {
    return null
  }
  if (!response.ok) {
    const body = await parseJsonSafe(response)
    throw new Error(body.message ?? 'Gagal memeriksa sesi')
  }
  return (await response.json()) as UserMe
}

export async function login(username: string, password: string): Promise<{ message: string; user: UserMe }> {
  const response = await fetch('/api/auth/login', {
    method: 'POST',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ username, password }),
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error(body.message ?? 'Login gagal')
  }
  if (!body.user) {
    throw new Error('Respons login tidak valid')
  }
  return { message: body.message ?? 'Login berhasil', user: body.user }
}

export async function logout(): Promise<string> {
  const response = await fetch('/api/auth/logout', {
    method: 'POST',
    credentials: 'include',
  })
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error(body.message ?? 'Logout gagal')
  }
  return body.message ?? 'Logout berhasil'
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
  const body = await parseJsonSafe(response)
  if (!response.ok) {
    throw new Error(body.message ?? 'Gagal mengubah password')
  }
  return body.message ?? 'Password berhasil diubah'
}
