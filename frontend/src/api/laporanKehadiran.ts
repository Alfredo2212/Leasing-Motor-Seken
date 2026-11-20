import { readJsonOrThrow } from './http'

export type LaporanKehadiranRow = {
  tanggal: string
  userId: number
  username: string
  fullName: string
  jamDisplay: string
  kodeCabangMasuk?: string | null
  kodeCabangPulang?: string | null
  keteranganKind: 'OK' | 'APPEAL' | 'BERMASALAH' | 'EMPTY' | string
  keteranganText: string
}

export type LaporanKehadiranMode = 'hari_kerja' | 'kalender'

export async function fetchLaporanKehadiran(params: {
  from: string
  to: string
  mode: LaporanKehadiranMode
  userId?: number
  cabang: string
}): Promise<LaporanKehadiranRow[]> {
  const qs = new URLSearchParams({
    from: params.from,
    to: params.to,
    mode: params.mode,
    cabang: params.cabang,
  })
  if (params.userId != null) qs.set('userId', String(params.userId))
  const response = await fetch(`/api/pelaporan/kehadiran?${qs}`, {
    method: 'GET',
    credentials: 'include',
  })
  const body = await readJsonOrThrow<{ rows?: LaporanKehadiranRow[] }>(
    response,
    'Gagal memuat laporan kehadiran',
  )
  return Array.isArray(body.rows) ? body.rows : []
}