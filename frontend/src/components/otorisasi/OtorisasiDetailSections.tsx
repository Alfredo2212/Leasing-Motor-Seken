import type { ReactNode } from 'react'
import { Alert, Collapse, Table, Tag } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import type { OtorisasiDetail, OtorisasiJurnalBlock, OtorisasiJurnalLine } from '../../api/otorisasi'
import { renderClampedText } from '../table/ClampedText'
import journalDenseStyles from '../table/journalDenseTable.module.css'
import { formatOtorisasiRp } from './otorisasiUi'
import {
  buildOtorisasiPrimaryRows,
  buildOtorisasiSnapshotExtras,
  parseOtorisasiSnapshot,
} from './otorisasiDetailKv'
import styles from './OtorisasiDetailSections.module.css'

export const OTORISASI_DETAIL_SECTION_KEYS = {
  transaksi: 'transaksi',
  jurnal: 'jurnal',
  snapshot: 'snapshot',
} as const

export type OtorisasiDetailSectionKey =
  (typeof OTORISASI_DETAIL_SECTION_KEYS)[keyof typeof OTORISASI_DETAIL_SECTION_KEYS]

export type OtorisasiDetailSectionsProps = {
  detail: OtorisasiDetail
  /**
   * Panel yang terbuka awal. Default: hanya Info Transaksi.
   * Key: `transaksi` | `jurnal` | `snapshot`.
   */
  defaultActiveKeys?: OtorisasiDetailSectionKey[]
  /** Extra content under Info Transaksi KV (e.g. Preview Jadwal on pending page). */
  transaksiExtra?: ReactNode
  className?: string
}

function dash(v: string | null | undefined) {
  const t = v?.trim()
  return t ? t : '—'
}

function displayPengkinianValue(v: string | null | undefined) {
  const t = (v ?? '').trim()
  if (!t) return '—'
  const bar = t.indexOf('|')
  if (bar > 0 && /^\d+$/.test(t.slice(0, bar))) {
    const name = t.slice(bar + 1).trim()
    return name || t.slice(0, bar)
  }
  return t
}

type PengkinianPerubahan = { field: string; label: string; sebelum: string; sesudah: string }
type PengkinianFoto = { slot: string; aksi: string; namaFile: string }

const FOTO_SLOT_LABEL: Record<string, string> = {
  nasabah: 'Foto nasabah',
  ktp: 'Foto KTP',
  npwp: 'Foto NPWP',
}

const FOTO_AKSI_LABEL: Record<string, string> = {
  GANTI: 'Diganti',
  HAPUS: 'Dihapus',
}

function readPengkinianRows(snap: Record<string, unknown> | null): {
  perubahan: PengkinianPerubahan[]
  foto: PengkinianFoto[]
} {
  const perubahan: PengkinianPerubahan[] = []
  const foto: PengkinianFoto[] = []
  if (!snap) return { perubahan, foto }
  if (Array.isArray(snap.perubahan)) {
    for (const row of snap.perubahan) {
      if (!row || typeof row !== 'object') continue
      const item = row as Record<string, unknown>
      perubahan.push({
        field: String(item.field ?? ''),
        label: String(item.label ?? item.field ?? 'Field'),
        sebelum: item.sebelum == null ? '' : String(item.sebelum),
        sesudah: item.sesudah == null ? '' : String(item.sesudah),
      })
    }
  }
  if (Array.isArray(snap.foto)) {
    for (const row of snap.foto) {
      if (!row || typeof row !== 'object') continue
      const item = row as Record<string, unknown>
      const aksi = String(item.aksi ?? '')
      if (aksi !== 'GANTI' && aksi !== 'HAPUS') continue
      foto.push({
        slot: String(item.slot ?? ''),
        aksi,
        namaFile: item.namaFile == null ? '' : String(item.namaFile),
      })
    }
  }
  // Persediaan: hapusFotoIds + fotoStaged (bukan array `foto` Agunan/Nasabah).
  if (Array.isArray(snap.hapusFotoIds)) {
    for (const id of snap.hapusFotoIds) {
      if (id == null) continue
      foto.push({ slot: `hapus${id}`, aksi: 'HAPUS', namaFile: '' })
    }
  }
  if (Array.isArray(snap.fotoStaged)) {
    let i = 0
    for (const row of snap.fotoStaged) {
      i += 1
      let path = ''
      let original = ''
      if (typeof row === 'string') {
        path = row
      } else if (row && typeof row === 'object') {
        const item = row as Record<string, unknown>
        path = item.path == null ? '' : String(item.path)
        original = item.originalFilename == null ? '' : String(item.originalFilename)
      }
      const fromPath = path.includes('/') ? path.slice(path.lastIndexOf('/') + 1) : path
      foto.push({
        slot: `baru${i}`,
        aksi: 'GANTI',
        namaFile: original || fromPath || `foto baru ${i}`,
      })
    }
  }
  return { perubahan, foto }
}

function fotoBerkasLabel(slot: string, namaFile: string) {
  const nama = namaFile.trim()
  if (nama) return nama
  if (FOTO_SLOT_LABEL[slot]) return FOTO_SLOT_LABEL[slot]
  if (/^baru\d+$/.test(slot)) return `Foto baru ${slot.slice(4)}`
  if (/^hapus\d+$/.test(slot)) return `Foto #${slot.slice(5)}`
  return slot || 'Foto'
}

function PengkinianNasabahPanel({ snap }: { snap: Record<string, unknown> | null }) {
  const { perubahan, foto } = readPengkinianRows(snap)
  const subjek = typeof snap?.subjek === 'string' ? snap.subjek : ''
  const agunan = subjek === 'AGUNAN'
  const persediaan = subjek === 'PERSEDIAAN'
  const cif = snap?.cif == null || String(snap.cif).trim() === '' ? '—' : String(snap.cif)
  const label = snap?.label == null || String(snap.label).trim() === '' ? '—' : String(snap.label)
  const persediaanId =
    snap?.persediaanId == null || String(snap.persediaanId).trim() === ''
      ? '—'
      : String(snap.persediaanId)
  const columns: ColumnsType<PengkinianPerubahan> = [
    { title: 'Field', dataIndex: 'label', width: 220 },
    {
      title: 'Sebelum',
      dataIndex: 'sebelum',
      render: (v: string) => displayPengkinianValue(v),
    },
    {
      title: 'Sesudah',
      dataIndex: 'sesudah',
      render: (v: string) => displayPengkinianValue(v),
    },
  ]
  const fotoColumns: ColumnsType<PengkinianFoto> = [
    {
      title: 'Berkas',
      dataIndex: 'slot',
      render: (v: string, row) => fotoBerkasLabel(v, row.namaFile),
    },
    {
      title: 'Aksi',
      dataIndex: 'aksi',
      width: 140,
      render: (v: string) =>
        persediaan && v === 'GANTI' ? 'Ditambah' : (FOTO_AKSI_LABEL[v] ?? v),
    },
  ]
  return (
    <>
      <p className={styles.hint}>
        {persediaan
          ? 'Data hidup berubah hanya setelah Setuju. Jika harga berubah, pasangan Dr/Cr tampil di panel Preview Jurnal dan diposting ke leaf create yang sama saat Setuju.'
          : 'Pengkinian data tidak memposting jurnal. Data hidup berubah hanya setelah Setuju.'}
      </p>
      <div className={styles.kvGrid}>
        {persediaan ? (
          <div>
            <span className={styles.kvLabel}>ID Persediaan</span>
            <div className={styles.kvValue}>{persediaanId}</div>
          </div>
        ) : (
          <div>
            <span className={styles.kvLabel}>CIF</span>
            <div className={styles.kvValue}>{cif}</div>
          </div>
        )}
        <div>
          <span className={styles.kvLabel}>
            {persediaan ? 'Persediaan' : agunan ? 'Agunan' : 'Nama'}
          </span>
          <div className={styles.kvValue}>{label}</div>
        </div>
      </div>
      {perubahan.length === 0 ? (
        <p className={styles.emptyNote}>Tidak ada perubahan field.</p>
      ) : (
        <Table<PengkinianPerubahan>
          size="small"
          pagination={false}
          rowKey={(row, i) => `${row.field}-${i}`}
          columns={columns}
          dataSource={perubahan}
          style={{ marginTop: 12 }}
          scroll={{ x: 640 }}
        />
      )}
      {foto.length > 0 ? (
        <Table<PengkinianFoto>
          size="small"
          pagination={false}
          rowKey={(row, i) => `${row.slot}-${i}`}
          columns={fotoColumns}
          dataSource={foto}
          style={{ marginTop: 12 }}
          scroll={{ x: 360 }}
        />
      ) : null}
    </>
  )
}

function formatLineAmount(n: number | null | undefined) {
  if (n == null || Number(n) === 0) return '—'
  return formatOtorisasiRp(Number(n))
}

function journalSectionTitle(jurnal: OtorisasiJurnalBlock | null | undefined): string {
  if (jurnal?.mode === 'PREVIEW') return 'Preview Jurnal'
  return 'Jurnal'
}

/** Username pengolah jurnal; null/kosong → SISTEM. */
function journalUserLabel(jurnal: OtorisasiJurnalBlock): string {
  return (jurnal.createdByUsername ?? '').trim() || 'SISTEM'
}

/** Username otor; null/kosong → `-`. SISTEM selalu tanpa otor. */
function journalOtorLabel(jurnal: OtorisasiJurnalBlock): string {
  if (journalUserLabel(jurnal) === 'SISTEM') return '-'
  return (jurnal.authorizedByUsername ?? '').trim() || '-'
}

function JournalAttributionMeta({ jurnal }: { jurnal: OtorisasiJurnalBlock }) {
  return (
    <div className={styles.kvGrid} style={{ marginBottom: 8 }}>
      <div>
        <span className={styles.kvLabel}>User</span>
        <div className={styles.kvValue}>{journalUserLabel(jurnal)}</div>
      </div>
      <div>
        <span className={styles.kvLabel}>Otor</span>
        <div className={styles.kvValue}>{journalOtorLabel(jurnal)}</div>
      </div>
    </div>
  )
}

function JournalPanel({ jurnal }: { jurnal: OtorisasiJurnalBlock | null | undefined }) {
  if (!jurnal) {
    return (
      <Alert
        type="info"
        showIcon
        message="Tidak ada jurnal ter-post untuk request ini."
      />
    )
  }

  if (!jurnal.available) {
    const isPreviewFail = jurnal.mode === 'PREVIEW'
    return (
      <Alert
        type={isPreviewFail ? 'error' : 'info'}
        showIcon
        message={
          jurnal.message?.trim() ||
          (isPreviewFail
            ? 'Preview jurnal tidak dapat dibuat.'
            : 'Tidak ada jurnal ter-post untuk request ini.')
        }
      />
    )
  }

  const lines = jurnal.lines ?? []
  if (lines.length === 0) {
    return (
      <>
        <JournalAttributionMeta jurnal={jurnal} />
        <Alert
          type="info"
          showIcon
          message={
            jurnal.message?.trim() ||
            (jurnal.mode === 'PREVIEW'
              ? 'Preview jurnal kosong (tidak ada baris).'
              : 'Tidak ada jurnal ter-post untuk request ini.')
          }
        />
      </>
    )
  }

  const columns: ColumnsType<OtorisasiJurnalLine> = [
    {
      title: 'Kode/No COA',
      dataIndex: 'coaKode',
      width: 90,
      render: (v: string | null) => dash(v),
    },
    {
      title: 'Nama COA',
      dataIndex: 'coaNama',
      width: 140,
      ellipsis: { showTitle: false },
      render: (v: string | null) => renderClampedText(v),
    },
    {
      title: 'Cabang',
      dataIndex: 'kodeCabang',
      width: 72,
      render: (v: string | null) => dash(v),
    },
    {
      title: 'Debet',
      width: 128,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (_: unknown, row) => {
        if (row.debit != null && Number(row.debit) !== 0) return formatLineAmount(row.debit)
        if (row.side === 'D') return formatLineAmount(row.nominal)
        return '—'
      },
    },
    {
      title: 'Kredit',
      width: 128,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (_: unknown, row) => {
        if (row.kredit != null && Number(row.kredit) !== 0) return formatLineAmount(row.kredit)
        if (row.side === 'C') return formatLineAmount(row.nominal)
        return '—'
      },
    },
    {
      title: 'Keterangan sistem',
      dataIndex: 'keteranganSistem',
      width: 180,
      ellipsis: { showTitle: false },
      render: (v: string | null) => renderClampedText(v),
    },
    {
      title: 'Keterangan user',
      dataIndex: 'keteranganUser',
      width: 180,
      ellipsis: { showTitle: false },
      render: (v: string | null) => renderClampedText(v),
    },
  ]

  // Group by groupKey when pairs present (dropping: pencairan / PPKA / Pair1).
  const groups = new Map<string, OtorisasiJurnalLine[]>()
  for (const line of lines) {
    const key = line.groupKey?.trim() || ''
    const list = groups.get(key) ?? []
    list.push(line)
    groups.set(key, list)
  }
  const onlyAnonymous = groups.size === 1 && groups.has('')

  if (onlyAnonymous) {
    return (
      <div className={journalDenseStyles.root}>
        <JournalAttributionMeta jurnal={jurnal} />
        <Table<OtorisasiJurnalLine>
          size="small"
          pagination={false}
          rowKey={(_, i) => String(i)}
          columns={columns}
          dataSource={lines}
          scroll={{ x: 860 }}
        />
      </div>
    )
  }

  return (
    <div className={journalDenseStyles.root}>
      <JournalAttributionMeta jurnal={jurnal} />
      {[...groups.entries()].map(([key, groupLines], gi) => (
        <div key={key || `g-${gi}`} style={{ marginBottom: gi < groups.size - 1 ? 10 : 0 }}>
          {key ? (
            <Tag className={styles.groupTag} color="default">
              {key}
            </Tag>
          ) : null}
          <Table<OtorisasiJurnalLine>
            size="small"
            pagination={false}
            rowKey={(_, i) => `${key}-${i}`}
            columns={columns}
            dataSource={groupLines}
            scroll={{ x: 860 }}
          />
        </div>
      ))}
    </div>
  )
}

/**
 * Shared readonly detail composition for otorisasi:
 * Info Transaksi (open) · Preview Jurnal / Jurnal (closed) · Ringkasan Snapshot (closed).
 * Putusan / cabut tetap di parent.
 */
export function OtorisasiDetailSections({
  detail,
  defaultActiveKeys = [OTORISASI_DETAIL_SECTION_KEYS.transaksi],
  transaksiExtra,
  className,
}: OtorisasiDetailSectionsProps) {
  const snap = parseOtorisasiSnapshot(detail.snapshotRingkas)
  const primary = buildOtorisasiPrimaryRows(detail, snap)
  const extras = buildOtorisasiSnapshotExtras(detail, snap)
  const jurnal = detail.jurnal
  const jurnalTitle = journalSectionTitle(jurnal)
  const isPengkinian =
    detail.jenis === 'PENGKINIAN_DATA' || detail.jenis === 'OTOR_PERSEDIAAN'
  const subjek = typeof snap?.subjek === 'string' ? snap.subjek : ''
  const isConvertPersediaan = subjek === 'PERSEDIAAN_CONVERT'
  const isMutasiPersediaan = subjek === 'PERSEDIAAN_MUTASI'
  const isPengkinianPanel =
    isPengkinian &&
    !isConvertPersediaan &&
    (subjek === 'NASABAH' || subjek === 'AGUNAN' || subjek === 'PERSEDIAAN')
  const isPengkinianPersediaan = isPengkinianPanel && subjek === 'PERSEDIAAN'

  const transaksiItem = {
    key: OTORISASI_DETAIL_SECTION_KEYS.transaksi,
    label: 'Info Transaksi',
    children: (
      <>
        <p className={styles.hint}>
          Data baca saja. Putusan tidak mengubah input transaksi di sini.
        </p>
        <div className={styles.kvGrid}>
          {primary.map((row, i) => (
            <div key={`tx-${row.label}-${i}`}>
              <span className={styles.kvLabel}>{row.label}</span>
              <div className={styles.kvValue}>{row.value}</div>
            </div>
          ))}
        </div>
        {transaksiExtra ? <div className={styles.transaksiExtra}>{transaksiExtra}</div> : null}
      </>
    ),
  }
  const jurnalItem = {
    key: OTORISASI_DETAIL_SECTION_KEYS.jurnal,
    label: jurnalTitle,
    children: <JournalPanel jurnal={jurnal} />,
  }
  const snapshotItem = {
    key: OTORISASI_DETAIL_SECTION_KEYS.snapshot,
    label: 'Ringkasan Snapshot',
    children: (
      <>
        {extras.length > 0 ? (
          <div className={styles.kvGrid}>
            {extras.map((row, i) => (
              <div key={`snap-${row.label}-${i}`}>
                <span className={styles.kvLabel}>{row.label}</span>
                <div className={styles.kvValue}>{row.value}</div>
              </div>
            ))}
          </div>
        ) : null}

        {!snap && detail.snapshotRingkas ? (
          <>
            {extras.length > 0 ? <div style={{ height: 8 }} /> : null}
            <p className={styles.hint}>Snapshot tidak dapat diparse — menampilkan teks mentah.</p>
            <pre className={styles.snapshotRaw}>{detail.snapshotRingkas}</pre>
          </>
        ) : null}

        {extras.length === 0 && (snap || !detail.snapshotRingkas) ? (
          <p className={styles.emptyNote}>Tidak ada ringkasan snapshot tambahan.</p>
        ) : null}
      </>
    ),
  }

  const perubahanItem = {
    key: 'perubahan',
    label: 'Perubahan Data',
    children: <PengkinianNasabahPanel snap={snap} />,
  }

  const items = isPengkinianPersediaan
    ? [perubahanItem, jurnalItem]
    : isPengkinianPanel
      ? [perubahanItem]
      : isConvertPersediaan || isMutasiPersediaan
        ? [transaksiItem, jurnalItem, snapshotItem]
        : isPengkinian
          ? [transaksiItem, snapshotItem]
          : [transaksiItem, jurnalItem, snapshotItem]

  return (
    <div className={[styles.root, className].filter(Boolean).join(' ')}>
      <Collapse
        size="small"
        bordered={false}
        defaultActiveKey={
          isPengkinianPersediaan
            ? ['perubahan', OTORISASI_DETAIL_SECTION_KEYS.jurnal]
            : isPengkinianPanel
              ? ['perubahan']
              : defaultActiveKeys
        }
        items={items}
      />
    </div>
  )
}
