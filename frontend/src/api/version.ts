import { readJsonOrThrow } from './http'

export type AppVersion = {
  product: string
  version: string
}

/** Public product version — available on login (unauthenticated). */
export async function getPublicVersion(): Promise<AppVersion> {
  const response = await fetch('/api/public/version', {
    credentials: 'include',
    headers: { 'Content-Type': 'application/json' },
  })
  return readJsonOrThrow<AppVersion>(response, 'Gagal memuat versi aplikasi')
}

/** Label tampilan footer, contoh: "Xentrix v1.0.0". */
export function formatAppVersionLabel(info: AppVersion | null | undefined): string | null {
  if (!info?.version?.trim()) {
    return null
  }
  const product = info.product?.trim() || 'Xentrix'
  return `${product} v${info.version.trim()}`
}
