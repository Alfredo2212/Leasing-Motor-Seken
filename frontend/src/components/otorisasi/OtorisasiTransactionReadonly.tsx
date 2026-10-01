import { Typography } from 'antd'
import type { OtorisasiDetail } from '../../api/otorisasi'
import { formatOtorisasiDt, formatOtorisasiRp, jenisOtorisasiLabel } from './otorisasiUi'
import styles from './OtorisasiAssigneeModal.module.css'

const { Text } = Typography

function formatRpUnknown(n: unknown) {
  if (n == null || n === '') return '-'
  const num = typeof n === 'number' ? n : Number(n)
  if (Number.isNaN(num)) return String(n)
  return `Rp ${num.toLocaleString('id-ID')}`
}

function parseSnapshot(json: string | null | undefined): Record<string, unknown> | null {
  if (!json) return null
  try {
    const v = JSON.parse(json) as unknown
    if (v && typeof v === 'object' && !Array.isArray(v)) {
      return v as Record<string, unknown>
    }
    return null
  } catch {
    return null
  }
}

/** Keys already covered by detail header / primary grid — skip in snapshot extras. */
const SKIP_SNAPSHOT_KEYS = new Set([
  'pengajuId',
  'pengajuUsername',
  'pengajuNama',
  'assigneeId',
  'assigneeUsername',
  'assigneeNama',
  'jenis',
])

const MONEY_KEYS = new Set([
  'plafon',
  'nominal',
  'pokokComponent',
  'bungaComponent',
  'dasarPenalty',
  'penaltyAmount',
  'dendaComponent',
  'total',
])

const SNAPSHOT_LABELS: Record<string, string> = {
  loanId: 'ID Kredit',
  loanContractId: 'ID Kredit',
  noReferensiInternal: 'No. Referensi',
  nomorKontrak: 'No. Kontrak',
  nomorRekeningKredit: 'No. Rekening Kredit',
  debtorId: 'ID Debitur',
  plafon: 'Plafon',
  tenorBulan: 'Tenor (bulan)',
  sukuBungaFlat: 'Bunga flat (% p.a.)',
  statusSaatAjukan: 'Status saat diajukan',
  nominal: 'Nominal',
  metode: 'Metode pembayaran',
  keterangan: 'Keterangan transaksi',
  tanggalSistem: 'Tanggal sistem',
  limitJenis: 'Jenis limit / transaksi',
  alasan: 'Alasan',
  kode: 'Kode transaksi',
  sourceTxnCode: 'Kode transaksi asal',
  sourceTable: 'Tabel sumber',
  sourceId: 'ID sumber',
  reversalId: 'ID Reversal',
  earlyPayoffId: 'ID Pelunasan',
  modeBunga: 'Mode bunga',
  penaltyPct: 'Penalty (%)',
  pokokComponent: 'Komponen pokok',
  bungaComponent: 'Komponen bunga',
  dasarPenalty: 'Dasar penalty',
  penaltyAmount: 'Jumlah penalty',
  dendaComponent: 'Komponen denda',
  total: 'Total pelunasan',
  cutoffJto: 'Cutoff JTO',
  n: 'Angsuran ke (n)',
  N: 'Total tenor (N)',
  coaBankLeafId: 'COA Bank (leaf)',
}

function labelFor(key: string) {
  return SNAPSHOT_LABELS[key] ?? key
}

function formatSnapValue(key: string, value: unknown): string {
  if (value == null) return '-'
  if (MONEY_KEYS.has(key)) return formatRpUnknown(value)
  if (key === 'tenorBulan') return `${value} bulan`
  if (key === 'sukuBungaFlat' || key === 'penaltyPct') return `${value}%`
  if (typeof value === 'boolean') return value ? 'Ya' : 'Tidak'
  if (typeof value === 'object') {
    try {
      return JSON.stringify(value)
    } catch {
      return String(value)
    }
  }
  return String(value)
}

type Kv = { label: string; value: string }

/**
 * Read-only transaction summary for assignee popup (blueprint §0 11i / §12.6 D).
 * Clarity over pixel layout — uses detail fields + parsed snapshotRingkas.
 */
export function OtorisasiTransactionReadonly({ detail }: { detail: OtorisasiDetail }) {
  const snap = parseSnapshot(detail.snapshotRingkas)
  const primary = buildPrimaryRows(detail, snap)
  const extras = buildSnapshotExtras(detail, snap)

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

function buildPrimaryRows(
  detail: OtorisasiDetail,
  snap: Record<string, unknown> | null,
): Kv[] {
  const rows: Kv[] = [
    { label: 'Jenis', value: jenisOtorisasiLabel(detail.jenis) },
    { label: 'Status request', value: detail.status },
    { label: 'Jalur', value: detail.jalur || '-' },
    { label: 'Pengaju', value: detail.pengajuNama ?? '-' },
    { label: 'Assignee', value: detail.assigneeNama ?? '-' },
    { label: 'Diajukan', value: formatOtorisasiDt(detail.createdAt) },
  ]

  const ref =
    detail.noReferensiInternal ??
    (snap?.noReferensiInternal != null ? String(snap.noReferensiInternal) : null)
  if (ref) rows.push({ label: 'No. Referensi', value: ref })

  if (detail.debtorNama) {
    rows.push({ label: 'Debitur / Nasabah', value: detail.debtorNama })
  }

  if (detail.jenis === 'DROPPING_KREDIT') {
    if (detail.plafon != null) rows.push({ label: 'Plafon', value: formatOtorisasiRp(detail.plafon) })
    if (detail.tenorBulan != null) {
      rows.push({ label: 'Tenor', value: `${detail.tenorBulan} bulan` })
    }
    if (detail.sukuBungaFlat != null) {
      rows.push({ label: 'Bunga flat', value: `${detail.sukuBungaFlat}% p.a.` })
    }
    if (detail.loanStatus) {
      rows.push({ label: 'Status kredit', value: detail.loanStatus })
    }
    if (detail.loanContractId != null) {
      rows.push({ label: 'ID Kredit', value: String(detail.loanContractId) })
    }
  } else {
    const nominal = snap?.nominal
    const total = snap?.total
    if (nominal != null) {
      rows.push({ label: 'Nominal', value: formatRpUnknown(nominal) })
    } else if (total != null) {
      rows.push({ label: 'Total', value: formatRpUnknown(total) })
    } else if (detail.plafon != null) {
      rows.push({ label: 'Plafon / nominal', value: formatOtorisasiRp(detail.plafon) })
    }

    const norek = snap?.nomorRekeningKredit
    if (norek != null) rows.push({ label: 'No. Rekening Kredit', value: String(norek) })

    const kontrak = snap?.nomorKontrak
    if (kontrak != null) rows.push({ label: 'No. Kontrak', value: String(kontrak) })

    const metode = snap?.metode
    if (metode != null) rows.push({ label: 'Metode', value: String(metode) })

    const limitJenis = snap?.limitJenis
    if (limitJenis != null) rows.push({ label: 'Jenis limit', value: String(limitJenis) })

    const alasan = snap?.alasan
    if (alasan != null) rows.push({ label: 'Alasan', value: String(alasan) })

    if (detail.loanStatus) {
      rows.push({ label: 'Status kredit', value: detail.loanStatus })
    }
  }

  if (detail.lastOtorKeterangan) {
    rows.push({ label: 'Keterangan otor terakhir', value: detail.lastOtorKeterangan })
  }

  return rows
}

function buildSnapshotExtras(
  detail: OtorisasiDetail,
  snap: Record<string, unknown> | null,
): Kv[] {
  if (!snap) return []

  const shown = new Set<string>(['noReferensiInternal', 'pengajuNama', 'assigneeNama'])
  if (detail.jenis === 'DROPPING_KREDIT') {
    shown.add('plafon')
    shown.add('tenorBulan')
    shown.add('sukuBungaFlat')
    shown.add('loanId')
    shown.add('loanContractId')
    shown.add('statusSaatAjukan')
    shown.add('debtorId')
  } else {
    shown.add('nominal')
    shown.add('total')
    shown.add('nomorRekeningKredit')
    shown.add('nomorKontrak')
    shown.add('metode')
    shown.add('limitJenis')
    shown.add('alasan')
  }

  const extras: Kv[] = []
  for (const [key, value] of Object.entries(snap)) {
    if (SKIP_SNAPSHOT_KEYS.has(key) || shown.has(key)) continue
    if (value == null || value === '') continue
    extras.push({ label: labelFor(key), value: formatSnapValue(key, value) })
  }
  return extras
}
