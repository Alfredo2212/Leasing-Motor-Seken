import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from 'react'
import {
  brandingLoginBackgroundUrl,
  brandingLogoUrl,
  getPublicBranding,
  type CompanyBranding,
} from '../api/branding'
import {
  applyBrandCssVars,
  resolveColorPrimary,
  resolveColorSidebar,
} from '../theme/motokreditTheme'
import { resolveSystemName, resolveTagline } from './brandingDefaults'

type BrandingContextValue = {
  branding: CompanyBranding | null
  loading: boolean
  /** Nama sistem untuk UI (fallback MotoKredit). */
  namaSistem: string
  /** Tagline tampilan (custom atau default). */
  tagline: string
  colorPrimary: string
  /** Warna sidebar + overlay login (fallback navy deep). */
  colorSidebar: string
  emailIt: string | null
  /** URL logo publik + cache-bust, atau null jika belum diunggah. */
  logoUrl: string | null
  /** URL latar login + cache-bust, atau null jika belum diunggah. */
  loginBackgroundUrl: string | null
  refresh: () => Promise<void>
  /** Soft-apply hasil mutasi settings tanpa refetch. */
  apply: (next: CompanyBranding) => void
}

const BrandingContext = createContext<BrandingContextValue | undefined>(undefined)

function cacheBust(branding: CompanyBranding | null): string | undefined {
  return branding?.updatedAt ?? undefined
}

function resolveLogoUrl(branding: CompanyBranding | null): string | null {
  if (!branding?.hasLogo) {
    return null
  }
  // Always cache-bust via updatedAt so soft-refresh after upload shows the new file.
  return brandingLogoUrl(cacheBust(branding))
}

function resolveLoginBgUrl(branding: CompanyBranding | null): string | null {
  if (!branding?.hasLoginBackground) {
    return null
  }
  return brandingLoginBackgroundUrl(cacheBust(branding))
}

export function BrandingProvider({ children }: { children: ReactNode }) {
  const [branding, setBranding] = useState<CompanyBranding | null>(null)
  const [loading, setLoading] = useState(true)

  const apply = useCallback((next: CompanyBranding) => {
    setBranding(next)
  }, [])

  const refresh = useCallback(async () => {
    const data = await getPublicBranding()
    setBranding(data)
  }, [])

  useEffect(() => {
    let cancelled = false
    ;(async () => {
      try {
        const data = await getPublicBranding()
        if (!cancelled) {
          setBranding(data)
        }
      } catch {
        if (!cancelled) {
          setBranding(null)
        }
      } finally {
        if (!cancelled) {
          setLoading(false)
        }
      }
    })()
    return () => {
      cancelled = true
    }
  }, [])

  const namaSistem = resolveSystemName(branding?.namaSistem)
  const tagline = resolveTagline(branding?.tagline)
  const colorPrimary = resolveColorPrimary(branding?.colorPrimary)
  const colorSidebar = resolveColorSidebar(branding?.colorSidebar)
  const logoUrl = resolveLogoUrl(branding)
  const loginBackgroundUrl = resolveLoginBgUrl(branding)
  const emailIt = branding?.emailIt?.trim() || null

  useEffect(() => {
    applyBrandCssVars(colorPrimary, colorSidebar)
  }, [colorPrimary, colorSidebar])

  useEffect(() => {
    document.title = namaSistem
  }, [namaSistem])

  const value = useMemo(
    () => ({
      branding,
      loading,
      namaSistem,
      tagline,
      colorPrimary,
      colorSidebar,
      emailIt,
      logoUrl,
      loginBackgroundUrl,
      refresh,
      apply,
    }),
    [
      branding,
      loading,
      namaSistem,
      tagline,
      colorPrimary,
      colorSidebar,
      emailIt,
      logoUrl,
      loginBackgroundUrl,
      refresh,
      apply,
    ],
  )

  return <BrandingContext.Provider value={value}>{children}</BrandingContext.Provider>
}

export function useBranding() {
  const ctx = useContext(BrandingContext)
  if (!ctx) {
    throw new Error('useBranding harus dipakai di dalam BrandingProvider')
  }
  return ctx
}
