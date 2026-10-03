import { Typography } from 'antd'
import type { OtorisasiDetail } from '../../api/otorisasi'
import {
  buildOtorisasiPrimaryRows,
  buildOtorisasiSnapshotExtras,
  parseOtorisasiSnapshot,
} from './otorisasiDetailKv'
import styles from './OtorisasiAssigneeModal.module.css'

const { Text } = Typography

/**
 * @deprecated Prefer {@link OtorisasiDetailSections} (Phase 3+). Kept as thin consumer of
 * shared KV helpers until Phase 4–6 migrate popup / pending / history call sites.
 * Read-only transaction summary for assignee popup (blueprint §0 11i / §12.6 D).
 */
export function OtorisasiTransactionReadonly({ detail }: { detail: OtorisasiDetail }) {
  const snap = parseOtorisasiSnapshot(detail.snapshotRingkas)
  const primary = buildOtorisasiPrimaryRows(detail, snap)
  const extras = buildOtorisasiSnapshotExtras(detail, snap)

  return (
    <div className={styles.txBlock}>
      <Text strong>Detail transaksi</Text>
      <p className={styles.hint} style={{ marginTop: 4, marginBottom: 8 }}>
        Data di bawah bersifat baca saja. Putusan tidak mengubah input transaksi di sini.
      </p>

      <div className={styles.kvGrid}>
        {primary.map((row, i) => (
          <div key={`${row.label}-${i}`}>
            <span className={styles.kvLabel}>{row.label}</span>
            <div>{row.value}</div>
          </div>
        ))}
      </div>

      {extras.length > 0 ? (
        <div className={styles.snapshotBlock}>
          <Text strong style={{ fontSize: 13 }}>
            Ringkasan snapshot
          </Text>
          <div className={styles.kvGrid} style={{ marginTop: 8 }}>
            {extras.map((row, i) => (
              <div key={`${row.label}-${i}`}>
                <span className={styles.kvLabel}>{row.label}</span>
                <div className={styles.kvValue}>{row.value}</div>
              </div>
            ))}
          </div>
        </div>
      ) : null}

      {!snap && detail.snapshotRingkas ? (
        <div className={styles.snapshotBlock}>
          <Text strong style={{ fontSize: 13 }}>
            Snapshot
          </Text>
          <pre className={styles.snapshotRaw}>{detail.snapshotRingkas}</pre>
        </div>
      ) : null}
    </div>
  )
}
