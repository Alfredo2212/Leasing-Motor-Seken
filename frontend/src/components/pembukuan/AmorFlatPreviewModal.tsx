import { Alert, Modal, Spin, Table, Tag, Typography } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import type { AmorFlatPreviewResponse, AmorFlatPreviewRow } from '../../api/pembukuanAmor'
import styles from '../JadwalNotebookPreview.module.css'

const { Title, Text } = Typography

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

type CoaLabelMap = Map<number, string>

type Props = {
  open: boolean
  title: string
  loading?: boolean
  data: AmorFlatPreviewResponse | null
  coaLabels?: CoaLabelMap
  keterangan?: string | null
  onClose: () => void
}

function coaLabel(map: CoaLabelMap | undefined, id: number | null | undefined): string {
  if (id == null) return '—'
  return map?.get(id) ?? `COA #${id}`
}

/**
 * Preview jadwal amortisasi flat Inventaris/BDD — watermark PREVIEW (reuse JadwalNotebook CSS).
 */
export function AmorFlatPreviewModal({
  open,
  title,
  loading = false,
  data,
  coaLabels,
  keterangan,
  onClose,
}: Props) {
  const columns: ColumnsType<AmorFlatPreviewRow> = [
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

  const totalJadwal = data
    ? data.jadwal.reduce((acc, row) => acc + Number(row.nominal ?? 0), 0)
    : 0
  const seimbang = data
    ? data.seimbang && Number(data.nominal) === Number(data.totalJadwal)
    : false

  return (
    <Modal
      open={open}
      onCancel={onClose}
      footer={null}
      width="min(880px, 96vw)"
      destroyOnClose
      title={null}
      styles={{ body: { paddingTop: 12 } }}
    >
      <Spin spinning={loading}>
        {!loading && data == null ? (
          <Alert
            type="warning"
            showIcon
            message="Preview tidak tersedia"
            description="Isi form lalu klik Preview Jadwal untuk melihat estimasi amortisasi flat."
          />
        ) : data ? (
          <div className={styles.shell}>
            <div className={styles.watermark} aria-hidden>
              <span className={styles.watermarkText}>PREVIEW</span>
            </div>

            <div className={styles.header}>
              <div>
                <Title level={3} className={styles.title}>
                  {title}
                </Title>
                <p className={styles.subtitle}>
                  Estimasi jadwal amortisasi flat — belum resmi sampai otorisasi dan jurnal Pair 1.
                </p>
              </div>
              <div className={styles.badgeRow}>
                <Tag color="gold">PREVIEW</Tag>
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
                    <span className={styles.fieldLabel}>Pair 2 Kredit (terkunci)</span>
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
                <div className={styles.kpi}>
                  <span className={styles.kpiLabel}>Σ Baris</span>
                  <div className={styles.kpiValue}>{formatRp(totalJadwal)}</div>
                </div>
                <div className={styles.kpi}>
                  <span className={styles.kpiLabel}>Jumlah Bulan</span>
                  <div className={styles.kpiValue}>{data.jadwal.length}</div>
                </div>
              </div>
            </div>

            <div className={styles.tableCard}>
              <h4 className={styles.tableTitle}>Tabel Jadwal Amortisasi (Estimasi)</h4>
              <Table
                size="small"
                rowKey="noBulan"
                columns={columns}
                dataSource={data.jadwal}
                pagination={{ pageSize: 12, showSizeChanger: false }}
                scroll={{ x: 480 }}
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
                      </Table.Summary.Row>
                      <Table.Summary.Row>
                        <Table.Summary.Cell index={0} colSpan={2} align="right">
                          <Text type="secondary">Nominal transaksi</Text>
                        </Table.Summary.Cell>
                        <Table.Summary.Cell index={2} align="right">
                          <Text type="secondary">{formatRp(data.nominal)}</Text>
                        </Table.Summary.Cell>
                      </Table.Summary.Row>
                    </Table.Summary>
                  )
                }
              />
            </div>

            <p className={styles.note}>
              Setiap JT = akhir bulan. Pair 1 di-jurnal saat otorisasi disetujui; Pair 2 di-jurnal
              EOD per baris jadwal. Footer total harus sama dengan nominal.
            </p>
          </div>
        ) : (
          <div style={{ minHeight: 160 }} />
        )}
      </Spin>
    </Modal>
  )
}
