import { readJsonOrThrow } from './http'

export type DashboardStatCount = {
  key: string
  label: string
  value: number
}

export type DashboardStatBlock = {
  menuCode: string
  title: string
  kind: string
  counts: DashboardStatCount[]
}

export type DashboardStats = {
  year: number
  month: number
  monthLabel: string
  blocks: DashboardStatBlock[]
}

export async function getDashboardStats(year: number, month: number): Promise<DashboardStats> {
  const qs = new URLSearchParams({
    year: String(year),
    month: String(month),
  })
  const response = await fetch(`/api/me/dashboard-stats?${qs}`, {
    method: 'GET',
    credentials: 'include',
  })
  const body = await readJsonOrThrow<DashboardStats>(response, 'Gagal memuat statistik bulanan')
  return {
    year: body.year,
    month: body.month,
    monthLabel: body.monthLabel ?? '',
    blocks: Array.isArray(body.blocks) ? body.blocks : [],
  }
}
