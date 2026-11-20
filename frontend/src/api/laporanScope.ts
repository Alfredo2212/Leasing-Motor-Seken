import { readJsonOrThrow } from './http'

export type LaporanFilterScope = {
  scope: string[]
  hasKonsol000: boolean
  options: string[]
  defaultCabang: string | null
  homeBranch: string | null
  empty: boolean
  emptyMessage: string | null
}

export async function fetchLaporanFilterScope(): Promise<LaporanFilterScope> {
  const response = await fetch('/api/me/laporan-scope', { credentials: 'include' })
  return readJsonOrThrow(response)
}
