import { readJsonOrThrow } from './http'

export type IntegrationSettings = {
  smtpHost: string | null
  smtpPort: number | null
  smtpUsername: string | null
  hasSmtpPassword: boolean
  smtpFromEmail: string | null
  smtpFromName: string | null
  smtpUseTls: boolean
  hasGoogleApiKey: boolean
  updatedAt: string | null
}

export type UpdateIntegrationSettingsPayload = {
  smtpHost?: string | null
  smtpPort?: number | null
  smtpUsername?: string | null
  smtpPassword?: string
  clearSmtpPassword?: boolean
  smtpFromEmail?: string | null
  smtpFromName?: string | null
  smtpUseTls?: boolean
  googleApiKey?: string
  clearGoogleApiKey?: boolean
}

export async function getIntegrationSettings(): Promise<IntegrationSettings> {
  const response = await fetch('/api/settings/integration', { credentials: 'include' })
  return readJsonOrThrow(response, 'Gagal memuat pengaturan SMTP / Google.')
}

export async function updateIntegrationSettings(
  payload: UpdateIntegrationSettingsPayload,
): Promise<IntegrationSettings> {
  const response = await fetch('/api/settings/integration', {
    method: 'PUT',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  return readJsonOrThrow(response, 'Gagal menyimpan pengaturan.')
}
