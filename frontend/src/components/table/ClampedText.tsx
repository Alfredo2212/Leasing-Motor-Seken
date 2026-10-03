import { Tooltip } from 'antd'
import styles from './ClampedText.module.css'

const DEFAULT_TOOLTIP_MAX_WIDTH = 440

export type ClampedTextProps = {
  value: string | null | undefined
  /** Shown when value is empty/whitespace. Default: em dash. */
  empty?: string
  tooltipMaxWidth?: number
}

/**
 * 2–3 line clamp in a table cell; Tooltip shows full text (no native title).
 * Pair with `ellipsis: { showTitle: false }` on the column, and wrap the Table
 * in `journalDenseTable` / `clampTableCells` so ant ellipsis nowrap is lifted.
 */
export function ClampedText({
  value,
  empty = '—',
  tooltipMaxWidth = DEFAULT_TOOLTIP_MAX_WIDTH,
}: ClampedTextProps) {
  const text = value?.trim()
  if (!text) return <>{empty}</>
  return (
    <Tooltip
      title={<span style={{ whiteSpace: 'pre-wrap' }}>{text}</span>}
      styles={{ root: { maxWidth: tooltipMaxWidth } }}
    >
      <span className={styles.clampText}>{text}</span>
    </Tooltip>
  )
}

/** Column `render` helper. */
export function renderClampedText(value: string | null | undefined) {
  return <ClampedText value={value} />
}
