import { getReportColumnCatalog } from './reportColumnCatalog'
import type {
  LaporanReportKey,
  ReportColumnDef,
  ReportColumnPref,
} from './types'

export type ResolvedReportColumn = ReportColumnDef & {
  visible: boolean
  order: number
}

function positionRank(hint: ReportColumnDef['positionHint']): number {
  if (hint === 'alwaysFirst') return 0
  if (hint === 'alwaysLast') return 2
  return 1
}

function compareResolved(a: ResolvedReportColumn, b: ResolvedReportColumn): number {
  const pr = positionRank(a.positionHint) - positionRank(b.positionHint)
  if (pr !== 0) return pr
  if (a.order !== b.order) return a.order - b.order
  return a.defaultOrder - b.defaultOrder || a.key.localeCompare(b.key)
}

/**
 * Merge catalog + company prefs → ordered column defs for Table.
 * - Unknown keys in prefs: ignored
 * - New catalog keys not in prefs: use defaults
 * - Locked: always visible; positionHint still enforced
 */
export function resolveReportColumns(
  reportKey: LaporanReportKey,
  prefs: ReportColumnPref[] | null | undefined,
): ResolvedReportColumn[] {
  const catalog = getReportColumnCatalog(reportKey)
  if (catalog.length === 0) {
    return []
  }

  const prefByKey = new Map<string, ReportColumnPref>()
  if (prefs) {
    for (const p of prefs) {
      if (p?.key) {
        prefByKey.set(p.key, p)
      }
    }
  }

  const resolved: ResolvedReportColumn[] = catalog.map((def) => {
    const pref = prefByKey.get(def.key)
    const visible = def.locked ? true : pref ? pref.visible : def.defaultVisible
    const order = pref ? pref.order : def.defaultOrder
    return { ...def, visible, order }
  })

  // Enforce alwaysFirst / alwaysLast by sorting (order among same hint from prefs)
  return resolved.slice().sort(compareResolved)
}

/** Visible + exportable columns in resolved order (for Excel/PDF). */
export function resolveExportColumns(
  reportKey: LaporanReportKey,
  prefs: ReportColumnPref[] | null | undefined,
): ResolvedReportColumn[] {
  return resolveReportColumns(reportKey, prefs).filter((c) => c.visible && c.exportable)
}

/**
 * Build prefs payload from editor state for PUT.
 * Locked columns are forced visible; non-draggable hints keep relative order via order field.
 */
export function prefsFromResolved(columns: ResolvedReportColumn[]): ReportColumnPref[] {
  return columns.map((c, index) => ({
    key: c.key,
    visible: c.locked ? true : c.visible,
    order: index,
  }))
}
