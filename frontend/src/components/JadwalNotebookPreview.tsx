import { useEffect, useState } from 'react'
import { Alert, App, Button, Modal, Space, Spin, Table, Tag, Typography } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import {
  getJadwal,
  getJadwalPreview,
  getKredit,
  type InstallmentScheduleItem,
  type JadwalPreview,
  type Kredit,
  type LoanAgunanRingkas,
  type LoanBiayaStub,
} from '../api/kredit'
import { exportJadwalAngsuranPdf } from '../utils/jadwalExport'
import styles from './JadwalNotebookPreview.module.css'

const { Title, Text } = Typography

export type JadwalNotebookMode = 'preview' | 'live'

function formatRp(n: number | null | undefined): string {
  if (n == null || Number.isNaN(n)) return '—'
  return `Rp ${n.toLocaleString('id-ID')}`
}

function formatDate(iso: string | null | undefined): string {
  if (!iso) return '—'
  const d = new Date(iso)
  if (Number.isNaN(d.getTime())) {
    const m = /^(\d{4})-(\d{2})-(\d{2})/.exec(iso)
    if (!m) return iso
    return `${m[3]}/${m[2]}/${m[1]}`
  }
  return d.toLocaleDateString('id-ID')
}

/** Label status installment live → Bahasa Indonesia. */
export function labelStatusAngsuran(status: string | null | undefined): string {
  switch ((status ?? '').toUpperCase()) {
    case 'BEFOREDUE':
      return 'Belum Jatuh Tempo'
    case 'DUE':
      return 'Jatuh Tempo'
    case 'OVERDUE':
      return 'Tunggak'
    case 'PARTIAL':
      return 'Sebagian'
    case 'PAID':
      return 'Lunas'
    default:
      return status && status.trim() !== '' ? status : '—'
  }
}

/** Warna Tag Ant Design untuk status installment live. */
export function statusTagColorAngsuran(status: string | null | undefined): string {
  switch ((status ?? '').toUpperCase()) {
    case 'BEFOREDUE':
      return 'blue'
    case 'DUE':
      return 'orange'
    case 'OVERDUE':
      return 'red'
    case 'PARTIAL':
      return 'gold'
    case 'PAID':
      return 'green'
    default:
      return 'default'
  }
}

type NotebookRow = {
  noAngsuran: number
  tglJatuhTempo: string
  pokok: number
  bunga: number
  total: number
  sisaPokokSetelah: number
  statusCode: string | null
  statusLabel: string
}

type NotebookView = {
  noReferensiInternal: string
  nomorKontrakDisplay: string
  nomorKontrakMuted: boolean
  nomorRekeningKredit: string | null
  debtorCif: string | null
  debtorNama: string | null
  productKode: string | null
  productNama: string | null
  loanStatus: string
  metodeBunga: string
  hargaKendaraan: number | null
  uangMuka: number | null
  plafon: number | null
  tenorBulan: number | null
  sukuBungaFlat: number | null
  tanggalPengajuan: string | null
  targetPencairan: string | null
  tanggalMulai: string | null
  biaya: LoanBiayaStub[]
  agunan: LoanAgunanRingkas[]
  totalAngsuran: number
  angsuranPokokBulan: number
  angsuranBungaBulan: number
  totalAngsuranBulan: number
  jadwal: NotebookRow[]
  catatan: string | null
}

function fromPreview(data: JadwalPreview): NotebookView {
  return {
    noReferensiInternal: data.noReferensiInternal,
    nomorKontrakDisplay: data.nomorKontrakNote,
    nomorKontrakMuted: true,
    nomorRekeningKredit: null,
    debtorCif: data.debtorCif,
    debtorNama: data.debtorNama,
    productKode: data.productKode,
    productNama: data.productNama,
    loanStatus: data.loanStatus,
    metodeBunga: data.metodeBunga,
    hargaKendaraan: data.hargaKendaraan,
    uangMuka: data.uangMuka,
    plafon: data.plafon,
    tenorBulan: data.tenorBulan,
    sukuBungaFlat: data.sukuBungaFlat,
    tanggalPengajuan: data.tanggalPengajuan,
    targetPencairan: data.targetPencairan,
    tanggalMulai: data.tanggalMulai,
    biaya: data.biaya,
    agunan: data.agunan,
    totalAngsuran: data.totalAngsuran,
    angsuranPokokBulan: data.angsuranPokokBulan,
    angsuranBungaBulan: data.angsuranBungaBulan,
    totalAngsuranBulan: data.totalAngsuranBulan,
    jadwal: data.jadwal.map((r) => ({
      noAngsuran: r.noAngsuran,
      tglJatuhTempo: r.tglJatuhTempo,
      pokok: r.pokok,
      bunga: r.bunga,
      total: r.total,
      sisaPokokSetelah: r.sisaPokokSetelah,
      statusCode: null,
      statusLabel: r.statusLabel,
    })),
    catatan: data.catatan,
  }
}

/** Hitung sisa pokok kumulatif (mirip preview) dari plafon − Σ pokok. */
function runningSisaPokok(
  plafon: number | null,
  rows: InstallmentScheduleItem[],
): number[] {
  let sisa = plafon ?? 0
  return rows.map((r) => {
    sisa -= r.pokok
    return sisa
  })
}

function fromLive(loan: Kredit, rows: InstallmentScheduleItem[]): NotebookView {
  const sorted = [...rows].sort((a, b) => a.noAngsuran - b.noAngsuran)
  const sisaList = runningSisaPokok(loan.plafon, sorted)
  const totalAngsuran = sorted.reduce((acc, r) => acc + r.total, 0)
  const first = sorted[0]
  const angsuranPokokBulan = first?.pokok ?? 0
  const angsuranBungaBulan = first?.bunga ?? 0
  const totalAngsuranBulan = first?.total ?? 0

  return {
    noReferensiInternal: loan.noReferensiInternal,
    nomorKontrakDisplay: loan.nomorKontrak ?? '—',
    nomorKontrakMuted: false,
    nomorRekeningKredit: loan.nomorRekeningKredit,
    debtorCif: loan.debtorCif,
    debtorNama: loan.debtorNama,
    productKode: loan.productKode,
    productNama: loan.productNama,
    loanStatus: loan.status,
    metodeBunga: loan.metodeBunga,
    hargaKendaraan: loan.hargaKendaraan,
    uangMuka: loan.uangMuka,
    plafon: loan.plafon,
    tenorBulan: loan.tenorBulan,
    sukuBungaFlat: loan.sukuBungaFlat,
    tanggalPengajuan: loan.tanggalPengajuan,
    targetPencairan: loan.targetPencairan,
    tanggalMulai: loan.tanggalMulai,
    biaya: loan.biaya,
    agunan: loan.agunan,
    totalAngsuran,
    angsuranPokokBulan,
    angsuranBungaBulan,
    totalAngsuranBulan,
    jadwal: sorted.map((r, i) => ({
      noAngsuran: r.noAngsuran,
      tglJatuhTempo: r.tglJatuhTempo,
      pokok: r.pokok,
      bunga: r.bunga,
      total: r.total,
      sisaPokokSetelah: sisaList[i] ?? r.sisaPokok,
      statusCode: r.status,
      statusLabel: labelStatusAngsuran(r.status),
    })),
    catatan: null,
  }
}

type Props = {
  open: boolean
  loanId: number | null
  onClose: () => void
  /** preview = estimasi Dropping/Otor; live = jadwal resmi ACTIVE */
  mode?: JadwalNotebookMode
}

export function JadwalNotebookPreview({
  open,
  loanId,
  onClose,
  mode = 'preview',
}: Props) {
  const { message } = App.useApp()
  const isLive = mode === 'live'
  const [loading, setLoading] = useState(false)
  const [data, setData] = useState<NotebookView | null>(null)

  useEffect(() => {
    if (!open || loanId == null) {
      setData(null)
      return
    }
    let cancelled = false
    const run = async () => {
      setLoading(true)
      try {
        if (isLive) {
          const [loan, jadwal] = await Promise.all([getKredit(loanId), getJadwal(loanId)])
          if (!cancelled) setData(fromLive(loan, jadwal))
        } else {
          const preview = await getJadwalPreview(loanId)
          if (!cancelled) setData(fromPreview(preview))
        }
      } catch (err) {
        if (!cancelled) {
          setData(null)
          message.error(
            err instanceof Error
              ? err.message
              : isLive
                ? 'Gagal memuat jadwal angsuran'
                : 'Gagal memuat preview',
          )
        }
      } finally {
        if (!cancelled) setLoading(false)
      }
    }
    void run()
    return () => {
      cancelled = true
    }
  }, [open, loanId, isLive])

  const columns: ColumnsType<NotebookRow> = [
    { title: 'No.', dataIndex: 'noAngsuran', width: 64, align: 'center' },
    {
      title: 'Tanggal Jatuh Tempo',
      dataIndex: 'tglJatuhTempo',
      render: (v: string) => formatDate(v),
    },
    {
      title: 'Angsuran Pokok (Rp)',
      dataIndex: 'pokok',
      align: 'right',
      render: (v: number) => formatRp(v),
    },
    {
      title: 'Angsuran Bunga (Rp)',
      dataIndex: 'bunga',
      align: 'right',
      render: (v: number) => formatRp(v),
    },
    {
      title: 'Total Angsuran (Rp)',
      dataIndex: 'total',
      align: 'right',
      render: (v: number) => formatRp(v),
    },
    {
      title: 'Sisa Pokok (Rp)',
      dataIndex: 'sisaPokokSetelah',
      align: 'right',
      render: (v: number) => formatRp(v),
    },
    {
      title: 'Status',
      dataIndex: 'statusLabel',
      render: (_: string, row) => (
        <Tag color={isLive ? statusTagColorAngsuran(row.statusCode) : 'blue'}>{row.statusLabel}</Tag>
      ),
    },
  ]

  const agunan = data?.agunan?.[0]
  const merkTipe =
    agunan == null
      ? null
      : [agunan.merk, agunan.tipe].filter(Boolean).join(' ') || null

  const onCetakPdf = () => {
    if (!data || !isLive) return
    void (async () => {
      try {
        await exportJadwalAngsuranPdf({
          nomorKontrak: data.nomorKontrakDisplay,
          nomorRekeningKredit: data.nomorRekeningKredit,
          noReferensiInternal: data.noReferensiInternal,
          debtorNama: data.debtorNama,
          debtorCif: data.debtorCif,
          productNama: data.productNama,
          plafon: data.plafon,
          tenorBulan: data.tenorBulan,
          sukuBungaFlat: data.sukuBungaFlat,
          metodeBunga: data.metodeBunga,
          totalAngsuran: data.totalAngsuran,
          angsuranPokokBulan: data.angsuranPokokBulan,
          angsuranBungaBulan: data.angsuranBungaBulan,
          totalAngsuranBulan: data.totalAngsuranBulan,
          jadwal: data.jadwal,
        })
        message.success('PDF jadwal angsuran berhasil diunduh')
      } catch (err) {
        message.error(err instanceof Error ? err.message : 'Gagal mencetak PDF')
      }
    })()
  }

  const emptyMessage = isLive ? 'Jadwal tidak tersedia' : 'Preview tidak tersedia'
  const emptyDescription = isLive
    ? 'Kredit mungkin belum aktif atau jadwal belum digenerate setelah otorisasi.'
    : 'Pastikan plafon, tenor, suku bunga, dan tanggal mulai sudah diisi.'

  const jadwalTotals = data
    ? data.jadwal.reduce(
        (acc, row) => ({
          pokok: acc.pokok + row.pokok,
          bunga: acc.bunga + row.bunga,
          total: acc.total + row.total,
        }),
        { pokok: 0, bunga: 0, total: 0 },
      )
    : { pokok: 0, bunga: 0, total: 0 }

  return (
    <Modal
      open={open}
      onCancel={onClose}
      footer={null}
      width="min(1120px, 96vw)"
      destroyOnClose
      title={null}
      zIndex={1100}
      styles={{ body: { paddingTop: 12 } }}
    >
      <Spin spinning={loading}>
        {!loading && data == null ? (
          <Alert type="warning" showIcon message={emptyMessage} description={emptyDescription} />
        ) : data ? (
          <div className={styles.shell}>
            {!isLive ? (
              <div className={styles.watermark} aria-hidden>
                <span className={styles.watermarkText}>PREVIEW</span>
              </div>
            ) : null}

            <div className={styles.header}>
              <div>
                <Title level={3} className={styles.title}>
                  Jadwal Angsuran Kredit
                </Title>
                <p className={styles.subtitle}>
                  {isLive
                    ? 'Jadwal resmi setelah otorisasi Setuju — data dari database.'
                    : 'Estimasi jadwal berdasarkan data draft — belum resmi setelah otorisasi.'}
                </p>
              </div>
              <div className={styles.badgeRow}>
                {!isLive ? <Tag color="gold">PREVIEW</Tag> : null}
                <Tag color={isLive ? 'green' : undefined}>{data.loanStatus}</Tag>
                {isLive ? (
                  <Button type="primary" onClick={onCetakPdf}>
                    Cetak Tabel Angsuran (PDF)
                  </Button>
                ) : null}
              </div>
            </div>

            <div className={styles.summary}>
              <div className={styles.detailCard}>
                <div className={styles.detailGrid}>
                  <div>
                    <span className={styles.fieldLabel}>No. Referensi</span>
                    <div className={styles.fieldValue}>{data.noReferensiInternal}</div>
                  </div>
                  <div>
                    <span className={styles.fieldLabel}>Nomor Kontrak</span>
                    <div
                      className={`${styles.fieldValue}${data.nomorKontrakMuted ? ` ${styles.muted}` : ''}`}
                    >
                      {data.nomorKontrakDisplay}
                    </div>
                  </div>
                  {isLive ? (
                    <div>
                      <span className={styles.fieldLabel}>No. Rekening Kredit</span>
                      <div className={styles.fieldValue}>
                        {data.nomorRekeningKredit ?? '—'}
                      </div>
                    </div>
                  ) : null}
                  <div>
                    <span className={styles.fieldLabel}>Nama Nasabah</span>
                    <div className={styles.fieldValue}>
                      {data.debtorNama ?? '—'}
                      {data.debtorCif ? (
                        <Text type="secondary"> · {data.debtorCif}</Text>
                      ) : null}
                    </div>
                  </div>
                  <div>
                    <span className={styles.fieldLabel}>Produk</span>
                    <div className={styles.fieldValue}>
                      {data.productNama ?? '—'}
                      {data.productKode ? (
                        <Text type="secondary"> ({data.productKode})</Text>
                      ) : null}
                    </div>
                  </div>
                  <div>
                    <span className={styles.fieldLabel}>Harga Kendaraan</span>
                    <div className={styles.fieldValue}>{formatRp(data.hargaKendaraan)}</div>
                  </div>
                  <div>
                    <span className={styles.fieldLabel}>Uang Muka</span>
                    <div className={styles.fieldValue}>{formatRp(data.uangMuka)}</div>
                  </div>
                  <div>
                    <span className={styles.fieldLabel}>Plafon Kredit</span>
                    <div className={styles.fieldValue}>{formatRp(data.plafon)}</div>
                  </div>
                  <div>
                    <span className={styles.fieldLabel}>Jangka Waktu</span>
                    <div className={styles.fieldValue}>
                      {data.tenorBulan != null ? `${data.tenorBulan} Bulan` : '—'}
                    </div>
                  </div>
                  <div>
                    <span className={styles.fieldLabel}>Suku Bunga</span>
                    <div className={styles.fieldValue}>
                      {data.sukuBungaFlat != null
                        ? `${data.sukuBungaFlat} % p.a. (${data.metodeBunga || 'FLAT'})`
                        : '—'}
                    </div>
                  </div>
                  <div>
                    <span className={styles.fieldLabel}>Tanggal Mulai / JT Pertama</span>
                    <div className={styles.fieldValue}>{formatDate(data.tanggalMulai)}</div>
                  </div>
                  <div>
                    <span className={styles.fieldLabel}>Tanggal Pengajuan</span>
                    <div className={styles.fieldValue}>{formatDate(data.tanggalPengajuan)}</div>
                  </div>
                  <div>
                    <span className={styles.fieldLabel}>Target Pencairan</span>
                    <div className={styles.fieldValue}>{formatDate(data.targetPencairan)}</div>
                  </div>
                </div>

                {merkTipe || agunan?.nomorPolisi ? (
                  <div className={styles.agunanLine}>
                    <Text strong>Agunan: </Text>
                    {merkTipe ?? '—'}
                    {agunan?.nomorPolisi ? ` · ${agunan.nomorPolisi}` : ''}
                    {agunan?.jenisKendaraan ? ` · ${agunan.jenisKendaraan}` : ''}
                  </div>
                ) : null}

                {data.biaya.length > 0 ? (
                  <div className={styles.agunanLine}>
                    <Text strong>Biaya</Text>
                    <ul className={styles.biayaList}>
                      {data.biaya.map((b, i) => (
                        <li key={`${b.nama ?? 'biaya'}-${i}`}>
                          <span>{b.nama ?? 'Biaya'}</span>
                          <span>{formatRp(b.nominal)}</span>
                        </li>
                      ))}
                    </ul>
                  </div>
                ) : null}
              </div>

              <div className={styles.kpiGrid}>
                <div className={`${styles.kpi} ${styles.kpiPrimary}`}>
                  <span className={styles.kpiLabel}>Total Angsuran</span>
                  <div className={styles.kpiValue}>{formatRp(data.totalAngsuran)}</div>
                </div>
                <div className={styles.kpi}>
                  <span className={styles.kpiLabel}>Angsuran Pokok / Bulan</span>
                  <div className={styles.kpiValue}>{formatRp(data.angsuranPokokBulan)}</div>
                </div>
                <div className={styles.kpi}>
                  <span className={styles.kpiLabel}>Angsuran Bunga / Bulan</span>
                  <div className={styles.kpiValue}>{formatRp(data.angsuranBungaBulan)}</div>
                </div>
                <div className={styles.kpi}>
                  <span className={styles.kpiLabel}>Total Angsuran / Bulan</span>
                  <div className={styles.kpiValue}>{formatRp(data.totalAngsuranBulan)}</div>
                </div>
              </div>
            </div>

            <div className={styles.tableCard}>
              <Space
                style={{ width: '100%', justifyContent: 'space-between', marginBottom: 10 }}
                wrap
              >
                <h4 className={styles.tableTitle} style={{ margin: 0 }}>
                  {isLive ? 'Tabel Angsuran' : 'Tabel Angsuran (Estimasi)'}
                </h4>
              </Space>
              <Table
                size="small"
                rowKey="noAngsuran"
                columns={columns}
                dataSource={data.jadwal}
                pagination={{ pageSize: 12, showSizeChanger: false }}
                scroll={{ x: 900 }}
                locale={{ emptyText: 'Belum ada baris angsuran' }}
                summary={() =>
                  data.jadwal.length === 0 ? null : (
                    <Table.Summary>
                      <Table.Summary.Row className={styles.totalRow}>
                        <Table.Summary.Cell index={0} colSpan={2} align="right">
                          <Text strong>Total</Text>
                        </Table.Summary.Cell>
                        <Table.Summary.Cell index={2} align="right">
                          <Text strong>{formatRp(jadwalTotals.pokok)}</Text>
                        </Table.Summary.Cell>
                        <Table.Summary.Cell index={3} align="right">
                          <Text strong>{formatRp(jadwalTotals.bunga)}</Text>
                        </Table.Summary.Cell>
                        <Table.Summary.Cell index={4} align="right">
                          <Text strong>{formatRp(jadwalTotals.total)}</Text>
                        </Table.Summary.Cell>
                        <Table.Summary.Cell index={5} align="right">
                          —
                        </Table.Summary.Cell>
                        <Table.Summary.Cell index={6} />
                      </Table.Summary.Row>
                    </Table.Summary>
                  )
                }
              />
            </div>

            {data.catatan ? <p className={styles.note}>{data.catatan}</p> : null}
          </div>
        ) : (
          <div style={{ minHeight: 160 }} />
        )}
      </Spin>
    </Modal>
  )
}
