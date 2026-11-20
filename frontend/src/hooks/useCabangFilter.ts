import { useCallback, useEffect, useMemo, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import {
  fetchLaporanFilterScope,
  type LaporanFilterScope,
} from '../api/laporanScope'

const KODE_KONSOL = '000'

export type UseCabangFilterResult = {
  loading: boolean
  scope: LaporanFilterScope | null
  /** Nilai filter aktif (00X atau 000). Null jika scope kosong. */
  cabang: string | null
  setCabang: (kode: string) => void
  /** Reset Cabang → default (home / terkecil). */
  resetCabang: () => void
  empty: boolean
  emptyMessage: string
  options: { label: string; value: string }[]
  /** Mode 000 → tampilkan kolom Cabang di tabel. */
  showKolomCabang: boolean
  /** Sync `cabang=` ke URL tanpa menghapus param lain. */
  syncUrl: boolean
}

type Options = {
  /** Default true — tulis/baca `cabang=` di query string. */
  syncUrl?: boolean
}

/**
 * Kerangka filter Cabang §18 / PHASE 15.3.
 * Dropdown angka saja; 000 paling atas bila ML; default home; URL `cabang=`.
 */
export function useCabangFilter(opts: Options = {}): UseCabangFilterResult {
  const syncUrl = opts.syncUrl !== false
  const [searchParams, setSearchParams] = useSearchParams()
  const [loading, setLoading] = useState(true)
  const [scope, setScope] = useState<LaporanFilterScope | null>(null)
  const [cabang, setCabangState] = useState<string | null>(null)

  useEffect(() => {
    let cancelled = false
    const load = async () => {
      setLoading(true)
      try {
        const data = await fetchLaporanFilterScope()
        if (cancelled) return
        setScope(data)
        if (data.empty) {
          setCabangState(null)
          return
        }
        const fromUrl = syncUrl ? searchParams.get('cabang')?.trim() : null
        const allowed = new Set(data.options)
        let next: string | null = null
        if (fromUrl && allowed.has(fromUrl)) {
          next = fromUrl
        } else if (data.defaultCabang && allowed.has(data.defaultCabang)) {
          next = data.defaultCabang
        } else if (data.options.length > 0) {
          next = data.options.find((o) => o !== KODE_KONSOL) ?? data.options[0]
        }
        setCabangState(next)
        if (syncUrl && next) {
          setSearchParams(
            (prev) => {
              const p = new URLSearchParams(prev)
              if (p.get('cabang') !== next) {
                p.set('cabang', next!)
              }
              return p
            },
            { replace: true },
          )
        }
      } catch {
        if (!cancelled) {
          setScope(null)
          setCabangState(null)
        }
      } finally {
        if (!cancelled) setLoading(false)
      }
    }
    void load()
    return () => {
      cancelled = true
    }
    // Hanya load sekali saat mount — URL sync setelahnya via setCabang
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  const setCabang = useCallback(
    (kode: string) => {
      if (!scope || scope.empty) return
      if (!scope.options.includes(kode)) return
      setCabangState(kode)
      if (syncUrl) {
        setSearchParams(
          (prev) => {
            const p = new URLSearchParams(prev)
            p.set('cabang', kode)
            return p
          },
          { replace: true },
        )
      }
    },
    [scope, syncUrl, setSearchParams],
  )

  const resetCabang = useCallback(() => {
    if (!scope || scope.empty) return
    const def =
      scope.defaultCabang && scope.options.includes(scope.defaultCabang)
        ? scope.defaultCabang
        : scope.options.find((o) => o !== KODE_KONSOL) ?? scope.options[0]
    if (def) setCabang(def)
  }, [scope, setCabang])

  const options = useMemo(
    () => (scope?.options ?? []).map((v) => ({ label: v, value: v })),
    [scope],
  )

  return {
    loading,
    scope,
    cabang,
    setCabang,
    resetCabang,
    empty: Boolean(scope?.empty),
    emptyMessage:
      scope?.emptyMessage ??
      'Scope laporan belum diatur. Minta Super Admin mengaktifkan cabang di Master → Master Laporan.',
    options,
    showKolomCabang: cabang === KODE_KONSOL,
    syncUrl,
  }
}

export { KODE_KONSOL as CABANG_KONSOL }
