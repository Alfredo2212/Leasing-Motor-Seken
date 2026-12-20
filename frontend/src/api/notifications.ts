import { readJsonOrThrow } from './http'

export type MeNotificationSeverity = 'info' | 'warning' | 'error'

export type MeNotificationCode =
  | 'PASSWORD'
  | 'ACCESS_END'
  | 'ABA_DEPOSITO_PERPANJANG'
  | 'KREDIT_TANPA_AGUNAN'

export type MeNotificationItem = {
  code: MeNotificationCode
  title?: string | null
  message: string
  severity: MeNotificationSeverity
  ctaLabel: string
  ctaPath: string
  count?: number | null
}

type MeNotificationsResponse = {
  items?: MeNotificationItem[]
}

export async function fetchMeNotifications(): Promise<MeNotificationItem[]> {
  const response = await fetch('/api/me/notifications', {
    method: 'GET',
    credentials: 'include',
  })
  const body = await readJsonOrThrow<MeNotificationsResponse>(
    response,
    'Gagal memuat notifikasi',
  )
  return body.items ?? []
}
