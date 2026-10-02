import { readJsonOrThrow } from './http'

export type StickyNote = {
  content: string
  updatedAt: string | null
}

export type CalendarNoteItem = {
  date: string
  content: string
  updatedAt: string | null
}

export type CalendarMeta = {
  liburFixDays: number[]
  liburTambahan: string[]
  hariMasukOverride: string[]
}

export async function getStickyNote(): Promise<StickyNote> {
  const response = await fetch('/api/me/notes/sticky', {
    method: 'GET',
    credentials: 'include',
  })
  const body = await readJsonOrThrow<StickyNote>(response, 'Gagal memuat catatan tempel')
  return {
    content: typeof body.content === 'string' ? body.content : '',
    updatedAt: body.updatedAt ?? null,
  }
}

export async function saveStickyNote(
  content: string,
): Promise<{ message: string; data: StickyNote }> {
  const response = await fetch('/api/me/notes/sticky', {
    method: 'PUT',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ content }),
  })
  const body = await readJsonOrThrow<{ message?: string; data?: StickyNote }>(
    response,
    'Gagal menyimpan catatan tempel',
  )
  return {
    message: body.message ?? 'Catatan tempel disimpan',
    data: {
      content: body.data?.content ?? content,
      updatedAt: body.data?.updatedAt ?? null,
    },
  }
}

export async function getCalendarNotes(
  from: string,
  to: string,
): Promise<CalendarNoteItem[]> {
  const qs = new URLSearchParams({ from, to })
  const response = await fetch(`/api/me/notes/calendar?${qs}`, {
    method: 'GET',
    credentials: 'include',
  })
  const body = await readJsonOrThrow<{ notes?: CalendarNoteItem[] }>(
    response,
    'Gagal memuat catatan kalender',
  )
  return Array.isArray(body.notes) ? body.notes : []
}

export async function saveCalendarNote(
  date: string,
  content: string,
): Promise<{ message: string; data: CalendarNoteItem }> {
  const response = await fetch(`/api/me/notes/calendar/${encodeURIComponent(date)}`, {
    method: 'PUT',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ content }),
  })
  const body = await readJsonOrThrow<{ message?: string; data?: CalendarNoteItem }>(
    response,
    'Gagal menyimpan catatan tanggal',
  )
  return {
    message: body.message ?? 'Catatan tanggal disimpan',
    data: {
      date: body.data?.date ?? date,
      content: body.data?.content ?? content,
      updatedAt: body.data?.updatedAt ?? null,
    },
  }
}

export async function deleteCalendarNote(date: string): Promise<string> {
  const response = await fetch(`/api/me/notes/calendar/${encodeURIComponent(date)}`, {
    method: 'DELETE',
    credentials: 'include',
  })
  const body = await readJsonOrThrow<{ message?: string }>(
    response,
    'Gagal menghapus catatan tanggal',
  )
  return body.message ?? 'Catatan tanggal dihapus'
}

export async function getCalendarMeta(): Promise<CalendarMeta> {
  const response = await fetch('/api/me/calendar-meta', {
    method: 'GET',
    credentials: 'include',
  })
  const body = await readJsonOrThrow<CalendarMeta>(
    response,
    'Gagal memuat data hari libur',
  )
  return {
    liburFixDays: Array.isArray(body.liburFixDays) ? body.liburFixDays : [],
    liburTambahan: Array.isArray(body.liburTambahan) ? body.liburTambahan : [],
    hariMasukOverride: Array.isArray(body.hariMasukOverride) ? body.hariMasukOverride : [],
  }
}
