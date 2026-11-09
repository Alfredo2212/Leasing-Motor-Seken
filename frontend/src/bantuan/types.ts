/** Structured help-guide content (pola A: satu guide = satu halaman menu). */

export type GuideBlock =
  | { type: 'p'; text: string }
  | { type: 'ul'; items: string[] }
  | { type: 'ol'; items: string[] }
  | { type: 'table'; headers: string[]; rows: string[][] }
  | { type: 'note'; text: string }

export type GuideSection = {
  id: string
  title: string
  blocks: GuideBlock[]
}

export type HelpGuide = {
  /** Stable id for route `/bantuan/:guideId` */
  id: string
  /** Display order in hub (ascending) */
  order: number
  title: string
  /** App route documented by this guide */
  route: string
  /**
   * Menu grant required to see this guide in the catalog.
   * `null` = always visible for any logged-in user (Dashboard, meta-guide).
   */
  menuCode: string | null
  summary: string
  sections: GuideSection[]
}
