import { Alert, Modal, Spin, Table, Tag, Typography } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import type { AmorFlatPreviewResponse, AmorFlatPreviewRow } from '../../api/pembukuanAmor'
import styles from '../JadwalNotebookPreview.module.css'

const { Title, Text } = Typography

/** Baris jadwal — field status/posted opsional untuk mode live (laporan). */
export type AmorScheduleRow = AmorFlatPreviewRow & {
  status?: string | null
  postedAt?: string | null
  journalEntryId?: number | null
}

export type AmorScheduleData = Omit<AmorFlatPreviewResponse, 'jadwal'> & {
  jadwal: AmorScheduleRow[]
  bulanKe?: number
  sudahDiamor?: number
  sisa?: number
}

function formatRp(n: number | null | undefined): string {
  if (n == null || Number.isNaN(n)) return '—'
  return `Rp ${Number(n).toLocaleString('id-ID')}`
}

function formatDate(iso: string | null | undefined): string {
  if (!iso) return '—'
  const m = /^(\d{4})-(\d{2})-(\d{2})/.exec(iso)
  if (m) return `${m[3]}/${m[2]}/${m[1]}`
  const d = new Date(iso)
  if (Number.isNaN(d.getTime())) return iso
  return d.toLocaleDateString('id-ID')
}

function formatDateTime(iso: string | null | undefined): string {
  if (!iso) return '—'
  const d = new Date(iso)
  if (Number.isNaN(d.getTime())) return iso
  return d.toLocaleString('id-ID', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  })
}

function labelAmorMulai(code: string | null | undefined): string {
  switch ((code ?? '').toUpperCase()) {
    case 'AKHIR_BULAN_INI':
      return 'Akhir bulan ini'
    case 'AKHIR_BULAN_BERIKUTNYA':
      return 'Akhir bulan berikutnya'
    default:
      return code && code.trim() !== '' ? code : '—'
  }
}

function labelModeAmor(code: string | null | undefined): string {
  if ((code ?? '').toUpperCase() === 'FLAT') return 'Amor flat'
  return code && code.trim() !== '' ? code : 'Amor flat'
}

function lineStatusTag(status: string | null | undefined) {
  const s = (status ?? '').toUpperCase()
  if (s === 'POSTED') return <Tag color="success">POSTED</Tag>
  if (s === 'PENDING') return <Tag color="default">PENDING</Tag>
  return status ? <Tag>{status}</Tag> : <Tag>—</Tag>
}

type CoaLabelMap = Map<number, string>

type Props = {
  open: boolean
  title: string
  loading?: boolean
  data: AmorScheduleData | null
  /** Error fetch jadwal — modal tetap terbuka, toast boleh paralel. */
  error?: string | null
  coaLabels?: CoaLabelMap
  keterangan?: string | null
  /**
   * `preview` (default): watermark PREVIEW + copy estimasi (form transaksi).
   * `live`: jadwal tersimpan Pair 2 EOD — tanpa watermark.
   */
  mode?: 'preview' | 'live'
  /** Override eksplisit; jika diisi mengalahkan `mode`. */
  showPreviewWatermark?: boolean
  onClose: () => void
}

function coaLabel(map: CoaLabelMap | undefined, id: number | null | undefined): string {
  if (id == null) return '—'
  return map?.get(id) ?? `COA #${id}`
}

/**
 * Preview / live jadwal amortisasi flat Inventaris/BDD — reuse JadwalNotebook CSS.
 */
export function AmorFlatPreviewModal({
  open,
  title,
  loading = false,
  data,
  error = null,
  coaLabels,
  keterangan,
  mode = 'preview',
  showPreviewWatermark,
  onClose,
}: Props) {
  const isPreview =
    showPreviewWatermark !== undefined ? showPreviewWatermark : mode === 'preview'
  const isLive = !isPreview
  const errorMessage = error?.trim() || null

  const hasLineStatus = Boolean(data?.jadwal.some((r) => r.status != null && r.status !== ''))
  const hasPostedMeta = Boolean(
    data?.jadwal.some((r) => r.postedAt != null || r.journalEntryId != null),
  )

  const columns: ColumnsType<AmorScheduleRow> = [
    { title: 'No.', dataIndex: 'noBulan', width: 64, align: 'center' },
    {
      title: 'Tanggal Jatuh Tempo',
      dataIndex: 'tglJatuhTempo',
      render: (v: string) => formatDate(v),
    },
    {
      title: 'Nominal (Rp)',
      dataIndex: 'nominal',
      align: 'right',
      render: (v: number) => formatRp(v),
    },
  ]

  if (isLive && hasLineStatus) {
    columns.push({
      title: 'Status',
      dataIndex: 'status',
      width: 110,
      align: 'center',
      render: (v: string | null | undefined) => lineStatusTag(v),
    })
  }

  if (isLive && hasPostedMeta) {
    columns.push(
      {
        title: 'Posted At',
        dataIndex: 'postedAt',
        width: 150,
        render: (v: string | null | undefined) => formatDateTime(v),
      },
      {
        title: 'Jurnal',
        dataIndex: 'journalEntryId',
        width: 100,
        align: 'center',
        render: (v: number | null | undefined) => (v != null ? String(v) : '—'),
      },
    )
  }

  const totalJadwal = data
    ? data.jadwal.reduce((acc, row) => acc + Number(row.nominal ?? 0), 0)
    : 0
  const penyisihanAsetAktif = data ? Number(data.penyisihanAsetAktif ?? 0) : 0
  const hasPenyisihan = penyisihanAsetAktif > 0
  const expectedTotalJadwal = data ? Number(data.nominal) - penyisihanAsetAktif : 0
  const seimbang = data
    ? Boolean(data.seimbang) && Number(data.totalJadwal) === expectedTotalJadwal
    : false

  const trailingEmpty =
    (isLive && hasLineStatus ? 1 : 0) + (isLive && hasPostedMeta ? 2 : 0)

  return (
    <Modal
      open={open}
      onCancel={onClose}
      footer={null}
      width="min(960px, 96vw)"
      destroyOnClose
      title={null}
      styles={{ body: { paddingTop: 12 } }}
    >
      <Spin spinning={loading}>
        {!loading && errorMessage ? (
          <Alert
            type="error"
            showIcon
            message="Gagal memuat jadwal"
            description={errorMessage}
          />
        ) : !loading && data == null ? (
          <Alert
            type="warning"
            showIcon
            message={isPreview ? 'Preview tidak tersedia' : 'Jadwal tidak tersedia'}
            description={
              isPreview
                ? 'Isi form lalu klik Preview Jadwal untuk melihat estimasi amortisasi flat.'
                : 'Jadwal amortisasi tersimpan tidak ditemukan untuk dokumen ini.'
            }
          />
        ) : data ? (
          <div className={styles.shell}>
            {isPreview ? (
              <div className={styles.watermark} aria-hidden>
                <span className={styles.watermarkText}>PREVIEW</span>
              </div>
            ) : null}

            <div className={styles.header}>
              <div>
                <Title level={3} className={styles.title}>
                  {title}
                </Title>
                <p className={styles.subtitle}>
                  {isPreview
                    ? 'Estimasi jadwal amortisasi flat — belum resmi sampai otorisasi dan jurnal Pair 1.'
                    : 'Jadwal amortisasi flat tersimpan. Pair 2 di-jurnal EOD per baris (POSTED).'}
                </p>
              </div>
              <div className={styles.badgeRow}>
                {isPreview ? <Tag color="gold">PREVIEW</Tag> : <Tag color="geekblue">TERSIMPAN</Tag>}
                <Tag color="blue">{labelModeAmor(data.modeAmor)}</Tag>
                <Tag color={seimbang ? 'green' : 'red'}>
                  {seimbang ? 'Seimbang' : 'Tidak seimbang'}
                </Tag>
              </div>
            </div>

            <div className={styles.summary}>
              <div className={styles.detailCard}>
                <div className={styles.detailGrid}>
                  <div>
                    <span className={styles.fieldLabel}>Tanggal Set</span>
                    <div className={styles.fieldValue}>{formatDate(data.tanggalSet)}</div>
                  </div>
                  <div>
                    <span className={styles.fieldLabel}>Amor Mulai</span>
                    <div className={styles.fieldValue}>{labelAmorMulai(data.amorMulai)}</div>
                  </div>
                  <div>
                    <span className={styles.fieldLabel}>Jangka Waktu</span>
                    <div className={styles.fieldValue}>{data.jangkaWaktuBulan} Bulan</div>
                  </div>
                  <div>
                    <span className={styles.fieldLabel}>Mode</span>
                    <div className={styles.fieldValue}>{labelModeAmor(data.modeAmor)}</div>
                  </div>
                  <div>
                    <span className={styles.fieldLabel}>Pair 1 Debet</span>
                    <div className={styles.fieldValue}>
                      {coaLabel(coaLabels, data.coaPair1DebetId)}
                    </div>
                  </div>
                  <div>
                    <span className={styles.fieldLabel}>Pair 1 Kredit</span>
                    <div className={styles.fieldValue}>
                      {coaLabel(coaLabels, data.coaPair1KreditId)}
                    </div>
                  </div>
                  <div>
                    <span className={styles.fieldLabel}>Pair 2 Debet</span>
                    <div className={styles.fieldValue}>
                      {coaLabel(coaLabels, data.coaPair2DebetId)}
                    </div>
                  </div>
                  <div>
                    <span className={styles.fieldLabel}>Pair 2 Kredit</span>
                    <div className={styles.fieldValue}>
                      {coaLabel(coaLabels, data.coaPair2KreditId)}
                    </div>
                  </div>
                </div>
                {keterangan ? (
                  <div className={styles.agunanLine}>
                    <Text strong>Keterangan: </Text>
                    {keterangan}
                  </div>
                ) : null}
              </div>

              <div className={styles.kpiGrid}>
                <div className={`${styles.kpi} ${styles.kpiPrimary}`}>
                  <span className={styles.kpiLabel}>Nominal</span>
                  <div className={styles.kpiValue}>{formatRp(data.nominal)}</div>
                </div>
                <div className={styles.kpi}>
                  <span className={styles.kpiLabel}>Total Jadwal</span>
                  <div className={styles.kpiValue}>{formatRp(data.totalJadwal)}</div>
                </div>
                {hasPenyisihan ? (
                  <div className={styles.kpi}>
                    <span className={styles.kpiLabel}>Residual buku</span>
                    <div className={styles.kpiValue}>{formatRp(penyisihanAsetAktif)}</div>
                    <div className={styles.kpiHint}>Penyisihan aset aktif</div>
                  </div>
                ) : isLive && data.sudahDiamor != null ? (
                  <div className={styles.kpi}>
                    <span className={styles.kpiLabel}>Sudah Diamor</span>
                    <div className={styles.kpiValue}>{formatRp(data.sudahDiamor)}</div>
                  </div>
                ) : (
                  <div className={styles.kpi}>
                    <span className={styles.kpiLabel}>Σ Baris</span>
                    <div className={styles.kpiValue}>{formatRp(totalJadwal)}</div>
                  </div>
                )}
                {isLive && data.sisa != null ? (
                  <div className={styles.kpi}>
                    <span className={styles.kpiLabel}>
                      Sisa
                      {data.bulanKe != null
                        ? ` · bln ke-${data.bulanKe}/${data.jangkaWaktuBulan}`
                        : ''}
                    </span>
                    <div className={styles.kpiValue}>{formatRp(data.sisa)}</div>
                  </div>
                ) : (
                  <div className={styles.kpi}>
                    <span className={styles.kpiLabel}>Jumlah Bulan</span>
                    <div className={styles.kpiValue}>{data.jadwal.length}</div>
                  </div>
                )}
              </div>
            </div>

            <div className={styles.tableCard}>
              <h4 className={styles.tableTitle}>
                {isPreview
                  ? 'Tabel Jadwal Amortisasi (Estimasi)'
                  : 'Tabel Jadwal Amortisasi (Tersimpan)'}
              </h4>
              <Table
                size="small"
                rowKey="noBulan"
                columns={columns}
                dataSource={data.jadwal}
                pagination={{ pageSize: 12, showSizeChanger: false }}
                scroll={{ x: isLive && hasPostedMeta ? 720 : 480 }}
                locale={{ emptyText: 'Belum ada baris jadwal' }}
                summary={() =>
                  data.jadwal.length === 0 ? null : (
                    <Table.Summary>
                      <Table.Summary.Row className={styles.totalRow}>
                        <Table.Summary.Cell index={0} colSpan={2} align="right">
                          <Text strong>Total</Text>
                        </Table.Summary.Cell>
                        <Table.Summary.Cell index={2} align="right">
                          <Text strong>{formatRp(totalJadwal)}</Text>
                        </Table.Summary.Cell>
                        {Array.from({ length: trailingEmpty }, (_, i) => (
                          <Table.Summary.Cell key={`t-${i}`} index={3 + i} />
                        ))}
                      </Table.Summary.Row>
                      <Table.Summary.Row>
                        <Table.Summary.Cell index={0} colSpan={2} align="right">
                          <Text type="secondary">Nominal transaksi</Text>
                        </Table.Summary.Cell>
                        <Table.Summary.Cell index={2} align="right">
                          <Text type="secondary">{formatRp(data.nominal)}</Text>
                        </Table.Summary.Cell>
                        {Array.from({ length: trailingEmpty }, (_, i) => (
                          <Table.Summary.Cell key={`n-${i}`} index={3 + i} />
                        ))}
                      </Table.Summary.Row>
                      {hasPenyisihan ? (
                        <Table.Summary.Row>
                          <Table.Summary.Cell index={0} colSpan={2} align="right">
                            <Text type="secondary">Penyisihan aset aktif</Text>
                          </Table.Summary.Cell>
                          <Table.Summary.Cell index={2} align="right">
                            <Text type="secondary">{formatRp(penyisihanAsetAktif)}</Text>
                          </Table.Summary.Cell>
                          {Array.from({ length: trailingEmpty }, (_, i) => (
                            <Table.Summary.Cell key={`p-${i}`} index={3 + i} />
                          ))}
                        </Table.Summary.Row>
                      ) : null}
                    </Table.Summary>
                  )
                }
              />
            </div>

            <p className={styles.note}>
              {isPreview
                ? hasPenyisihan
                  ? 'Setiap JT = akhir bulan. Pair 1 di-jurnal saat otorisasi disetujui; Pair 2 di-jurnal EOD per baris jadwal. Total jadwal = nominal − Rp1; Rp1 residual = penyisihan aset aktif (tidak diamortisasi lewat jadwal).'
                  : 'Setiap JT = akhir bulan. Pair 1 di-jurnal saat otorisasi disetujui; Pair 2 di-jurnal EOD per baris jadwal. Footer total harus sama dengan nominal.'
                : hasPenyisihan
                  ? 'Setiap JT = akhir bulan. Status POSTED = Pair 2 sudah di-jurnal EOD; PENDING menunggu EOD. Total jadwal = nominal − Rp1 (penyisihan aset aktif).'
                  : 'Setiap JT = akhir bulan. Status POSTED = Pair 2 sudah di-jurnal EOD; PENDING menunggu EOD. Total jadwal harus sama dengan nominal.'}
            </p>
          </div>
        ) : (
          <div style={{ minHeight: 160 }} />
        )}
      </Spin>
    </Modal>
  )
}
