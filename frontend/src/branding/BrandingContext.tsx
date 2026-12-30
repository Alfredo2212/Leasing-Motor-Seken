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
import { getLicenseStatus, type LicensePhase, type LicenseStatus } from '../api/license'
import { formatAppVersionLabel, getPublicVersion, type AppVersion } from '../api/version'
import { resolveLicenseDisplayName } from '../license/licenseDisplay'
import {
  applyBrandCssVars,
  resolveColorPrimary,
  resolveColorSidebar,
} from '../theme/motokreditTheme'
import { resolveSystemName, resolveTagline } from './brandingDefaults'

type BrandingContextValue = {
  branding: CompanyBranding | null
  loading: boolean
  /** Nama sistem untuk UI (fallback Xentrix). Tidak diganti saat trial. */
  namaSistem: string
  /** MODE TRIAL saat trialDisplay; selain itu sama dengan namaSistem. */
  displayName: string
  /** Fase lisensi publik, null bila status belum termuat. */
  licenseState: LicensePhase | null
  /** True hanya saat server menolak login (LOCKED). */
  loginBlocked: boolean
  /** True jika entitlement EDGE aktif. */
  edgeLicensed: boolean
  /** Kode modul add-on yang aktif; kosong bila status belum termuat. */
  activeModules: string[]
  /** True jika sudah ada ≥1 slot cabang tambahan (hasil redeem BRANCH). */
  branchLicensed: boolean
  /** Jumlah slot Master Cabang (termasuk 001); 0 bila status belum termuat. */
  branchSlotCount: number
  /** Seat BRANCH berikutnya; 2 bila status belum termuat. */
  nextBranchSeat: number
  /** Kode permintaan bertanda pisah, null bila status belum termuat. */
  requestCode: string | null
  /** Muat ulang status lisensi tanpa mengubah branding. */
  refreshLicense: () => Promise<void>
  /** Terapkan status yang baru dikembalikan server (misalnya setelah unlock). */
  applyLicense: (next: LicenseStatus) => void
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
  /** Label versi produk (contoh Xentrix v1.0.0), null jika gagal dimuat. */
  appVersionLabel: string | null
  refresh: () => Promise<void>
  /** Soft-apply hasil mutasi settings tanpa refetch. */
  apply: (next: CompanyBranding) => void
}

const BrandingContext = createContext<BrandingContextValue | undefined>(undefined)

const NO_MODULES: string[] = []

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
  const [license, setLicense] = useState<LicenseStatus | null>(null)
  const [appVersion, setAppVersion] = useState<AppVersion | null>(null)
  const [loading, setLoading] = useState(true)

  const apply = useCallback((next: CompanyBranding) => {
    setBranding(next)
  }, [])

  const applyLicense = useCallback((next: LicenseStatus) => {
    setLicense(next)
  }, [])

  const refreshLicense = useCallback(async () => {
    setLicense(await getLicenseStatus())
  }, [])

  const refresh = useCallback(async () => {
    const [brandingResult, licenseResult, versionResult] = await Promise.allSettled([
      getPublicBranding(),
      getLicenseStatus(),
      getPublicVersion(),
    ])
    if (licenseResult.status === 'fulfilled') {
      setLicense(licenseResult.value)
    }
    if (versionResult.status === 'fulfilled') {
      setAppVersion(versionResult.value)
    }
    if (brandingResult.status === 'fulfilled') {
      setBranding(brandingResult.value)
      return
    }
    setBranding(null)
    throw brandingResult.reason
  }, [])

  useEffect(() => {
    let cancelled = false
    ;(async () => {
      const [brandingResult, licenseResult, versionResult] = await Promise.allSettled([
        getPublicBranding(),
        getLicenseStatus(),
        getPublicVersion(),
      ])
      if (cancelled) {
        return
      }
      setLicense(licenseResult.status === 'fulfilled' ? licenseResult.value : null)
      setAppVersion(versionResult.status === 'fulfilled' ? versionResult.value : null)
      setBranding(brandingResult.status === 'fulfilled' ? brandingResult.value : null)
      setLoading(false)
    })()
    return () => {
      cancelled = true
    }
  }, [])

  const namaSistem = resolveSystemName(branding?.namaSistem)
  const trialDisplay = license?.trialDisplay === true
  const displayName = resolveLicenseDisplayName(namaSistem, trialDisplay)
  const licenseState = license?.state ?? null
  const loginBlocked = license?.loginBlocked === true
  const edgeLicensed = license?.edgeLicensed === true
  const activeModules = license?.activeModules ?? NO_MODULES
  const branchLicensed = license?.branchLicensed === true
  const branchSlotCount = license?.branchSlotCount ?? 0
  const nextBranchSeat = license?.nextBranchSeat ?? 2
  const requestCode = license?.requestCode ?? null
  const tagline = resolveTagline(branding?.tagline)
  const colorPrimary = resolveColorPrimary(branding?.colorPrimary)
  const colorSidebar = resolveColorSidebar(branding?.colorSidebar)
  const logoUrl = resolveLogoUrl(branding)
  const loginBackgroundUrl = resolveLoginBgUrl(branding)
  const emailIt = branding?.emailIt?.trim() || null
  const appVersionLabel = formatAppVersionLabel(appVersion)

  useEffect(() => {
    applyBrandCssVars(colorPrimary, colorSidebar)
  }, [colorPrimary, colorSidebar])

  useEffect(() => {
    document.title = displayName
  }, [displayName])

  const value = useMemo(
    () => ({
      branding,
      loading,
      namaSistem,
      displayName,
      licenseState,
      loginBlocked,
      edgeLicensed,
      activeModules,
      branchLicensed,
      branchSlotCount,
      nextBranchSeat,
      requestCode,
      refreshLicense,
      applyLicense,
      tagline,
      colorPrimary,
      colorSidebar,
      emailIt,
      logoUrl,
      loginBackgroundUrl,
      appVersionLabel,
      refresh,
      apply,
    }),
    [
      branding,
      loading,
      namaSistem,
      displayName,
      licenseState,
      loginBlocked,
      edgeLicensed,
      activeModules,
      branchLicensed,
      branchSlotCount,
      nextBranchSeat,
      requestCode,
      refreshLicense,
      applyLicense,
      tagline,
      colorPrimary,
      colorSidebar,
      emailIt,
      logoUrl,
      loginBackgroundUrl,
      appVersionLabel,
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
