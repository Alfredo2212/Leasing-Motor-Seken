import type { HelpGuide } from './types.ts'

/**
 * Guides visible to the current user:
 * - addonModule set and inactive → hidden for everyone, including SA
 * - menuCode null → always (Dashboard, meta-guide)
 * - otherwise → only if user has that menu (SA sees all)
 */
export function filterVisibleGuides<G extends Pick<HelpGuide, 'menuCode' | 'addonModule'>>(
  guides: G[],
  menus: string[] | undefined,
  sa: boolean | undefined,
  activeModules: readonly string[],
): G[] {
  const set = new Set(menus ?? [])
  return guides.filter(
    (g) =>
      (!g.addonModule || activeModules.includes(g.addonModule)) &&
      (sa || g.menuCode == null || set.has(g.menuCode)),
  )
}
