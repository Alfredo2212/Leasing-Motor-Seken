import { readJsonOrThrow } from './http'

export type LicensePhase = 'PRE_TRIAL' | 'TRIAL' | 'LOCKED' | 'UNLOCKED'

export type LicenseStatus = {
  state: LicensePhase
  trialDisplay: boolean
  loginBlocked: boolean
  /** Kode permintaan bertanda pisah, untuk disalin ke PC pemilik. */
  requestCode: string
  /** Entitlement modul EDGE aktif. */
  edgeLicensed: boolean
  /** Stub BRANCH — selalu false sampai phase Cabang. */
  branchLicensed: boolean
}

async function apiJson<T>(url: string, init?: RequestInit): Promise<T> {
  const response = await fetch(url, {
    credentials: 'include',
    headers: { 'Content-Type': 'application/json', ...(init?.headers ?? {}) },
    ...init,
  })
  return readJsonOrThrow<T>(response, 'Permintaan gagal')
}

/** Status lisensi publik — tersedia di layar login. */
export function getLicenseStatus(): Promise<LicenseStatus> {
  return apiJson<LicenseStatus>('/api/public/license/status')
}

/** Tukar token (kind CORE / EDGE / BRANCH sesuai payload). */
export function unlockLicense(token: string): Promise<LicenseStatus> {
  return apiJson<LicenseStatus>('/api/public/license/unlock', {
    method: 'POST',
    body: JSON.stringify({ token }),
  })
}
