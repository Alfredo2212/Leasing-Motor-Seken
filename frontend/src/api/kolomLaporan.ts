import { readJsonOrThrow } from './http'
import type { LaporanReportKey, ReportColumnPref, ReportColumnPrefs } from '../reportColumns/types'

export type AllKolomLaporanPrefs = {
  reports: Partial<Record<LaporanReportKey, ReportColumnPrefs>>
}

export type KolomLaporanMutationResult = {
  message: string
  prefs: ReportColumnPrefs
}

async function apiJson<T>(url: string, init?: RequestInit): Promise<T> {
  const response = await fetch(url, {
    credentials: 'include',
    headers: { 'Content-Type': 'application/json', ...(init?.headers ?? {}) },
    ...init,
  })
  return readJsonOrThrow<T>(response, 'Permintaan gagal')
}

export async function getAllKolomLaporanPrefs(): Promise<AllKolomLaporanPrefs> {
  return apiJson<AllKolomLaporanPrefs>('/api/setting/kolom-laporan')
}

export async function getKolomLaporanPrefs(
  reportKey: LaporanReportKey,
): Promise<ReportColumnPrefs> {
  return apiJson<ReportColumnPrefs>(`/api/setting/kolom-laporan/${reportKey}`)
}

export async function saveKolomLaporanPrefs(
  reportKey: LaporanReportKey,
  columns: ReportColumnPref[],
): Promise<KolomLaporanMutationResult> {
  return apiJson<KolomLaporanMutationResult>(`/api/setting/kolom-laporan/${reportKey}`, {
    method: 'PUT',
    body: JSON.stringify({ columns }),
  })
}

export async function resetKolomLaporanPrefs(
  reportKey: LaporanReportKey,
): Promise<KolomLaporanMutationResult> {
  return apiJson<KolomLaporanMutationResult>(`/api/setting/kolom-laporan/${reportKey}`, {
    method: 'DELETE',
  })
}
