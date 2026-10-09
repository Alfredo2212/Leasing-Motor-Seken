import { useCallback, useEffect, useMemo, useState } from 'react'
import { getKolomLaporanPrefs } from '../api/kolomLaporan'
import {
  resolveExportColumns,
  resolveReportColumns,
  type LaporanReportKey,
  type ReportColumnPref,
  type ResolvedReportColumn,
} from '../reportColumns'

export type UseLaporanColumnPrefsResult = {
  prefs: ReportColumnPref[] | null
  loading: boolean
  /**
   * Fetch latest prefs from API and update state (no loading spinner).
   * Returns prefs snapshot for immediate use (e.g. export).
   */
  reload: () => Promise<ReportColumnPref[] | null>
  /** Ordered resolved defs (includes hidden). */
  resolved: ResolvedReportColumn[]
  /** Visible columns for Ant Design Table. */
  tableColumns: ResolvedReportColumn[]
  /** Visible + exportable columns for Excel/PDF. */
  exportColumns: ResolvedReportColumn[]
  /** Resolve export columns from a prefs snapshot (e.g. after reload). */
  resolveExport: (prefsSnapshot: ReportColumnPref[] | null) => ResolvedReportColumn[]
}

/**
 * Load company-wide column prefs for one report.
 * Falls back to catalog defaults if API fails or prefs empty.
 */
export function useLaporanColumnPrefs(
  reportKey: LaporanReportKey,
): UseLaporanColumnPrefsResult {
  const [prefs, setPrefs] = useState<ReportColumnPref[] | null>(null)
  const [loading, setLoading] = useState(true)

  const reload = useCallback(async (): Promise<ReportColumnPref[] | null> => {
    try {
      const data = await getKolomLaporanPrefs(reportKey)
      const next = data.columns?.length ? data.columns : null
      setPrefs(next)
      return next
    } catch {
      setPrefs(null)
      return null
    }
  }, [reportKey])

  useEffect(() => {
    let cancelled = false
    setLoading(true)
    void (async () => {
      try {
        const data = await getKolomLaporanPrefs(reportKey)
        if (cancelled) return
        setPrefs(data.columns?.length ? data.columns : null)
      } catch {
        if (!cancelled) setPrefs(null)
      } finally {
        if (!cancelled) setLoading(false)
      }
    })()
    return () => {
      cancelled = true
    }
  }, [reportKey])

  const resolved = useMemo(
    () => resolveReportColumns(reportKey, prefs),
    [reportKey, prefs],
  )

  const tableColumns = useMemo(
    () => resolved.filter((c) => c.visible),
    [resolved],
  )

  const exportColumns = useMemo(
    () => resolveExportColumns(reportKey, prefs),
    [reportKey, prefs],
  )

  const resolveExport = useCallback(
    (prefsSnapshot: ReportColumnPref[] | null) =>
      resolveExportColumns(reportKey, prefsSnapshot),
    [reportKey],
  )

  return {
    prefs,
    loading,
    reload,
    resolved,
    tableColumns,
    exportColumns,
    resolveExport,
  }
}
