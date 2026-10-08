import { readJsonOrThrow } from './http'

export type CompanyBranding = {
  namaSistem: string | null
  namaPdf: string | null
  tagline: string | null
  colorPrimary: string | null
  colorSidebar: string | null
  alamat: string | null
  telepon: string | null
  emailPerusahaan: string | null
  emailIt: string | null
  /** When false, PDF/Excel exports omit company letterhead. Default ON. */
  kopSuratAktif: boolean
  hasLogo: boolean
  hasLoginBackground: boolean
  logoUrl: string | null
  loginBackgroundUrl: string | null
  updatedAt: string | null
}

export type UpdateBrandingPayload = {
  namaSistem: string
  namaPdf: string
  tagline: string
  colorPrimary: string
  colorSidebar: string
  alamat: string
  telepon: string
  emailPerusahaan: string
  emailIt: string
  kopSuratAktif: boolean
}

export type BrandingMutationResult = {
  message: string
  branding: CompanyBranding
}

const PUBLIC_LOGO_URL = '/api/public/branding/logo'
const PUBLIC_LOGIN_BG_URL = '/api/public/branding/login-background'

async function apiJson<T>(url: string, init?: RequestInit): Promise<T> {
  const response = await fetch(url, {
    credentials: 'include',
    headers: { 'Content-Type': 'application/json', ...(init?.headers ?? {}) },
    ...init,
  })
  return readJsonOrThrow<T>(response, 'Permintaan gagal')
}

async function apiMultipart<T>(url: string, form: FormData, method = 'POST'): Promise<T> {
  const response = await fetch(url, {
    method,
    credentials: 'include',
    body: form,
  })
  return readJsonOrThrow<T>(response, 'Permintaan gagal')
}

/** Public branding — available on login (unauthenticated). */
export async function getPublicBranding(): Promise<CompanyBranding> {
  return apiJson<CompanyBranding>('/api/public/branding')
}

export async function getBranding(): Promise<CompanyBranding> {
  return apiJson<CompanyBranding>('/api/setting/branding')
}

export async function updateBranding(
  payload: UpdateBrandingPayload,
): Promise<BrandingMutationResult> {
  return apiJson<BrandingMutationResult>('/api/setting/branding', {
    method: 'PUT',
    body: JSON.stringify(payload),
  })
}

export async function uploadBrandingLogo(file: File): Promise<BrandingMutationResult> {
  const form = new FormData()
  form.append('logo', file)
  return apiMultipart<BrandingMutationResult>('/api/setting/branding/logo', form)
}

export async function deleteBrandingLogo(): Promise<BrandingMutationResult> {
  return apiJson<BrandingMutationResult>('/api/setting/branding/logo', { method: 'DELETE' })
}

export async function uploadLoginBackground(file: File): Promise<BrandingMutationResult> {
  const form = new FormData()
  form.append('loginBackground', file)
  return apiMultipart<BrandingMutationResult>('/api/setting/branding/login-background', form)
}

export async function deleteLoginBackground(): Promise<BrandingMutationResult> {
  return apiJson<BrandingMutationResult>('/api/setting/branding/login-background', {
    method: 'DELETE',
  })
}

/** Public logo URL with optional cache-bust for preview. */
export function brandingLogoUrl(cacheBust?: number | string | null): string {
  const qs = cacheBust != null && cacheBust !== '' ? `?t=${cacheBust}` : ''
  return `${PUBLIC_LOGO_URL}${qs}`
}

/** Public login background URL with optional cache-bust for preview. */
export function brandingLoginBackgroundUrl(cacheBust?: number | string | null): string {
  const qs = cacheBust != null && cacheBust !== '' ? `?t=${cacheBust}` : ''
  return `${PUBLIC_LOGIN_BG_URL}${qs}`
}
