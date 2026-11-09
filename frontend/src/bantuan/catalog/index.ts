import type { HelpGuide } from '../types'
import { DASHBOARD_GUIDE } from './dashboard'

/** Full help catalog. Only published guides live here; grow one-by-one with the checklist. */
export const HELP_CATALOG: HelpGuide[] = [DASHBOARD_GUIDE].sort((a, b) => a.order - b.order)

export function getHelpGuide(id: string): HelpGuide | undefined {
  return HELP_CATALOG.find((g) => g.id === id)
}

/**
 * Guides visible to the current user:
 * - menuCode null → always (Dashboard, meta-guide)
 * - otherwise → only if user has that menu (SA sees all)
 */
export function listVisibleGuides(
  menus: string[] | undefined,
  sa?: boolean,
): HelpGuide[] {
  if (sa) return HELP_CATALOG
  const set = new Set(menus ?? [])
  return HELP_CATALOG.filter((g) => g.menuCode == null || set.has(g.menuCode))
}
