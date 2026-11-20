import { readJsonOrThrow } from './http'

export type CalendarAbsensiDay = {
  date: string
  jamDisplay: string
  color: 'NONE' | 'GREEN' | 'RED' | 'YELLOW' | string
  bermasalah: boolean
  hasAppeal: boolean
  appealText?: string | null
}

export async function getCalendarAbsensi(
  from: string,
  to: string,
): Promise<CalendarAbsensiDay[]> {
  const qs = new URLSearchParams({ from, to })
  const response = await fetch(`/api/me/absensi/calendar?${qs}`, {
    method: 'GET',
    credentials: 'include',
  })
  const body = await readJsonOrThrow<{ days?: CalendarAbsensiDay[] }>(
    response,
    'Gagal memuat absensi kalender',
  )
  return Array.isArray(body.days) ? body.days : []
}

export async function saveAbsensiAppeal(
  date: string,
  appealText: string,
): Promise<{ message: string; data: CalendarAbsensiDay }> {
  const response = await fetch(`/api/me/absensi/appeal/${encodeURIComponent(date)}`, {
    method: 'PUT',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ appealText }),
  })
  return readJsonOrThrow(response, 'Gagal menyimpan appeal absensi')
}
