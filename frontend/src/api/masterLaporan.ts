import { readJsonOrThrow } from './http'
import type { UserDetail } from './users'

export type LaporanScopeResponse = {
  userId: number
  kodeCabang: string[]
  hasKonsol000: boolean
}

export type LaporanScopeMutation = {
  message: string
  user: UserDetail
  kodeCabang: string[]
  hasKonsol000: boolean
}

export async function listMasterLaporanUsers(): Promise<UserDetail[]> {
  const response = await fetch('/api/master/laporan/users', { credentials: 'include' })
  return readJsonOrThrow(response)
}

export async function getUserLaporanScope(userId: number): Promise<LaporanScopeResponse> {
  const response = await fetch(`/api/master/laporan/users/${userId}/scope`, {
    credentials: 'include',
  })
  return readJsonOrThrow(response)
}

export async function replaceUserLaporanScope(
  userId: number,
  kodeCabang: string[],
): Promise<LaporanScopeMutation> {
  const response = await fetch(`/api/master/laporan/users/${userId}/scope`, {
    method: 'PUT',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ kodeCabang }),
  })
  return readJsonOrThrow(response)
}
