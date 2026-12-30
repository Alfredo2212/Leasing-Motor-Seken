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
  /** True jika sudah ada ≥1 slot cabang tambahan (hasil redeem BRANCH). */
  branchLicensed: boolean
  /** Jumlah baris Master Cabang (termasuk 001). */
  branchSlotCount: number
  /** Seat BRANCH berikutnya yang boleh di-redeem (≥ 2). */
  nextBranchSeat: number
  /** Kode modul add-on yang aktif di instalasi ini. */
  activeModules?: string[]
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
