import { useCallback, useEffect, useMemo, useState, type ReactNode } from 'react'
import { Link, useNavigate, useParams, useSearchParams } from 'react-router-dom'
import {
  Alert,
  App,
  Button,
  Dropdown,
  Space,
  Spin,
  Table,
  Tag,
  Typography,
} from 'antd'
import type { ColumnsType } from 'antd/es/table'
import type { MenuProps } from 'antd'
import {
  getLaporanTransaksiDetail,
  type LaporanTransaksiDetail,
  type LaporanTransaksiJournalLine,
} from '../../api/laporanTransaksi'
import { renderClampedText } from '../../components/table/ClampedText'
import journalDenseStyles from '../../components/table/journalDenseTable.module.css'
import {
  exportLaporanTransaksiDetailExcel,
  exportLaporanTransaksiDetailPdf,
} from '../../utils/laporanTransaksiExport'
import { formatRp } from '../../utils/formatMoney'
import styles from './NominatifKredit.module.css'

const { Title, Text } = Typography

function formatDateId(iso: string | null | undefined) {
  if (!iso) return '—'
  const datePart = iso.includes('T') ? iso.slice(0, 10) : iso
  const [y, m, d] = datePart.split('-')
  if (!y || !m || !d) return iso
  return `${d}/${m}/${y}`
}

function formatDateTimeId(iso: string | null | undefined) {
  if (!iso) return '—'
  try {
    const dt = new Date(iso)
    if (Number.isNaN(dt.getTime())) return iso
    return dt.toLocaleString('id-ID', {
      day: '2-digit',
      month: '2-digit',
      year: 'numeric',
      hour: '2-digit',
      minute: '2-digit',
      second: '2-digit',
    })
  } catch {
    return iso
  }
}

function dash(v: string | number | null | undefined) {
  if (v == null || v === '') return '—'
  return String(v)
}

/** Prefer trx.keterangan; fallback journal user note. */
function keteranganUserOf(data: LaporanTransaksiDetail): string | null {
  const fromTrx = data.keterangan?.trim()
  if (fromTrx) return fromTrx
  const fromJournal = data.keteranganUser?.trim()
  if (fromJournal) return fromJournal
  return null
}

function userDisplay(data: LaporanTransaksiDetail) {
  const nama = data.userNama?.trim()
  const username = data.userUsername?.trim()
  if (nama && username) return `${nama} (${username})`
  return nama || username || (data.userId != null ? `#${data.userId}` : '—')
}

/** Username pengolah jurnal; null/kosong → SISTEM. */
function journalUserLabel(data: LaporanTransaksiDetail): string {
  return (data.journalCreatedByUsername ?? '').trim() || 'SISTEM'
}

/** Username otor jurnal; null/kosong → `-`. SISTEM selalu tanpa otor. */
function journalOtorLabel(data: LaporanTransaksiDetail): string {
  if (journalUserLabel(data) === 'SISTEM') return '-'
  return (data.journalAuthorizedByUsername ?? '').trim() || '-'
}

function statusTag(status: string) {
  if (status === 'POSTED') return <Tag color="success">POSTED</Tag>
  if (status === 'REVERSED') return <Tag color="volcano">REVERSED</Tag>
  return <Tag>{status}</Tag>
}

function coaLabel(kode: string | null | undefined, nama: string | null | undefined) {
  const k = kode?.trim()
  const n = nama?.trim()
  if (k && n) return `${k} — ${n}`
  return k || n || '—'
}

function hasNasabahSection(data: LaporanTransaksiDetail) {
  return Boolean(
    data.debiturId != null ||
      data.cif?.trim() ||
      data.namaNasabah?.trim() ||
      data.norek?.trim() ||
      data.norekTujuan?.trim() ||
      data.loanContractId != null ||
      data.loanContractIdTujuan != null ||
      data.noKontrak?.trim() ||
      data.noKontrakTujuan?.trim(),
  )
}

function hasReversalSection(data: LaporanTransaksiDetail) {
  return Boolean(
    data.kodeTransaksiAsal?.trim() ||
      data.kodeTransaksiReversal?.trim() ||
      data.sourceTable?.trim() ||
      data.sourceId != null ||
      data.sourceTxnCode?.trim(),
  )
}

function classifyLoadError(msg: string): { type: 'warning' | 'error'; title: string } {
  const lower = msg.toLowerCase()
  if (lower.includes('tidak ditemukan') || lower.includes('not found')) {
    return { type: 'error', title: 'Transaksi tidak ditemukan' }
  }
  if (lower.includes('akses') || lower.includes('izin') || lower.includes('forbidden')) {
    return { type: 'error', title: 'Akses ditolak' }
  }
  return { type: 'error', title: 'Gagal memuat detail' }
}

function Field({ label, children }: { label: string; children: ReactNode }) {
  return (
    <div>
      <span className={styles.fieldLabel}>{label}</span>
      <div className={styles.fieldValue}>{children}</div>
    </div>
  )
}

function TransaksiLink({ kode }: { kode: string }) {
  return (
    <Link
      to={`/pelaporan/transaksi/${encodeURIComponent(kode)}`}
      className={styles.detailLink}
    >
      <span className={styles.cif}>{kode}</span>
    </Link>
  )
}

export function LaporanTransaksiDetailPage() {
  const { message } = App.useApp()
  const [searchParams] = useSearchParams()
  const { kodeTransaksi: rawKode } = useParams()
  const navigate = useNavigate()
  const kodeTransaksi = (rawKode ?? '').trim()
  const kodeValid = Boolean(kodeTransaksi)

  const [loading, setLoading] = useState(false)
  const [data, setData] = useState<LaporanTransaksiDetail | null>(null)
  const [loadError, setLoadError] = useState<string | null>(null)

  const load = useCallback(async () => {
    if (!kodeValid) {
      setData(null)
      setLoadError('Kode transaksi tidak valid.')
      return
    }
    setLoading(true)
    setLoadError(null)
    try {
      const detail = await getLaporanTransaksiDetail(kodeTransaksi)
      setData(detail)
    } catch (err) {
      setData(null)
      const msg =
        err instanceof Error ? err.message : 'Gagal memuat detail transaksi'
      setLoadError(msg)
      message.error(msg)
    } finally {
      setLoading(false)
    }
  }, [kodeValid, kodeTransaksi])

  useEffect(() => {
    void load()
  }, [load])

  const lines = data?.lines ?? []
  const keteranganUser = data ? keteranganUserOf(data) : null

  const { totalDebit, totalKredit } = useMemo(() => {
    let debit = 0
    let kredit = 0
    for (const line of lines) {
      const n = Number(line.nominal) || 0
      if (line.side === 'D') debit += n
      else if (line.side === 'C') kredit += n
    }
    return { totalDebit: debit, totalKredit: kredit }
  }, [lines])

  const lineColumns: ColumnsType<LaporanTransaksiJournalLine> = [
    {
      title: 'No',
      width: 56,
      align: 'center',
      render: (_v, _r, index) => index + 1,
    },
    {
      title: 'Kode COA',
      dataIndex: 'coaKode',
      width: 120,
      render: (v: string | null) => dash(v),
    },
    {
      title: 'Nama COA',
      dataIndex: 'coaNama',
      ellipsis: { showTitle: false },
      render: (v: string | null) => renderClampedText(v),
    },
    {
      title: 'Cabang',
      dataIndex: 'kodeCabang',
      width: 80,
      render: (v: string | null) => dash(v),
    },
    {
      title: 'Debit',
      width: 150,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (_, row) => (row.side === 'D' ? formatRp(row.nominal) : '—'),
    },
    {
      title: 'Kredit',
      width: 150,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (_, row) => (row.side === 'C' ? formatRp(row.nominal) : '—'),
    },
    {
      title: 'Keterangan sistem',
      dataIndex: 'keteranganSistem',
      ellipsis: { showTitle: false },
      render: (v: string | null) => renderClampedText(v),
    },
    {
      title: 'Keterangan User',
      dataIndex: 'keteranganUser',
      ellipsis: { showTitle: false },
      render: (v: string | null) => renderClampedText(v),
    },
  ]

  const errMeta = loadError ? classifyLoadError(loadError) : null
  const cabangQuery = searchParams.get('cabang')?.trim() || null
  const consoleHref = cabangQuery
    ? `/pelaporan/transaksi?cabang=${encodeURIComponent(cabangQuery)}`
    : '/pelaporan/transaksi'
  const backToList = () => navigate(consoleHref)

  const exportMenu: MenuProps['items'] = [
    {
      key: 'excel',
      label: 'Export Excel',
      disabled: !data,
      onClick: () => {
        if (!data) {
          message.warning('Data detail belum tersedia untuk diekspor')
          return
        }
        void (async () => {
          try {
            await exportLaporanTransaksiDetailExcel(data)
            message.success('Excel detail transaksi berhasil diunduh')
          } catch (err) {
            message.error(err instanceof Error ? err.message : 'Gagal export Excel')
          }
        })()
      },
    },
    {
      key: 'pdf',
      label: 'Export PDF',
      disabled: !data,
      onClick: () => {
        if (!data) {
          message.warning('Data detail belum tersedia untuk diekspor')
          return
        }
        void (async () => {
          try {
            await exportLaporanTransaksiDetailPdf(data)
            message.success('PDF detail transaksi berhasil diunduh')
          } catch (err) {
            message.error(err instanceof Error ? err.message : 'Gagal export PDF')
          }
        })()
      },
    },
  ]

  return (
    <div className={styles.page}>
      <div className={styles.header}>
        <div>
          <Title level={3} className={styles.title}>
            Laporan Transaksi — Detail
          </Title>
          <p className={styles.subtitle}>
            Rincian No. Transaksi beserta posting COA (Debit/Kredit).
          </p>
        </div>
        <Space wrap>
          {data ? statusTag(data.status) : null}
          {data?.txnCode ? (
            <Tag color="blue">
              {data.txnCode} — {data.jenisLabel || data.txnCode}
            </Tag>
          ) : null}
          <Dropdown menu={{ items: exportMenu }} placement="bottomRight" disabled={!data}>
            <Button type="primary" disabled={!data}>
              Export
            </Button>
          </Dropdown>
          <Button onClick={backToList}>Kembali</Button>
        </Space>
      </div>

      {!kodeValid && !loading ? (
        <Alert
          type="error"
          showIcon
          className={styles.errorAlert}
          message="Kode transaksi tidak valid"
          description="Parameter kode transaksi pada URL kosong. Buka ulang dari console laporan transaksi."
          action={
            <Button size="small" onClick={backToList}>
              Kembali
            </Button>
          }
        />
      ) : null}

      {loadError && kodeValid && !loading ? (
        <Alert
          type={errMeta?.type ?? 'error'}
          showIcon
          className={styles.errorAlert}
          message={errMeta?.title ?? 'Gagal memuat detail'}
          description={loadError}
          action={
            <Space wrap>
              <Button size="small" onClick={() => void load()}>
                Coba lagi
              </Button>
              <Button size="small" onClick={backToList}>
                Kembali
              </Button>
            </Space>
          }
        />
      ) : null}

      <Spin spinning={loading}>
        {data ? (
          <>
            {data.peringatan ? (
              <Alert
                type="warning"
                showIcon
                className={styles.errorAlert}
                message="Peringatan"
                description={data.peringatan}
              />
            ) : null}

            {data.journalMissing ? (
              <Alert
                type="warning"
                showIcon
                className={styles.errorAlert}
                message="Jurnal tidak ditemukan"
                description="Header transaksi berhasil dimuat, tetapi posting COA terkait tidak tersedia."
              />
            ) : null}

            <div className={`${styles.detailCard} ${styles.blockGap}`}>
              <p className={styles.sectionTitle}>Identitas Transaksi</p>
              <div className={styles.detailGrid}>
                <Field label="No. Transaksi">{data.kodeTransaksi}</Field>
                <Field label="Status">{statusTag(data.status)}</Field>
                <Field label="Menu / Jenis">
                  <Tag color="blue">
                    {data.txnCode} — {data.jenisLabel || data.txnCode}
                  </Tag>
                </Field>
                <Field label="User">{userDisplay(data)}</Field>
                <Field label="Tanggal Bisnis">{formatDateId(data.tanggal)}</Field>
                <Field label="Waktu">{formatDateTimeId(data.waktu)}</Field>
                <Field label="Nominal">{formatRp(data.nominal)}</Field>
                {data.metode?.trim() ? (
                  <Field label="Metode">{dash(data.metode)}</Field>
                ) : null}
                {data.channel?.trim() ? (
                  <Field label="Channel">{dash(data.channel)}</Field>
                ) : null}
                {data.jenis?.trim() ? (
                  <Field label="Varian Jenis">{dash(data.jenis)}</Field>
                ) : null}
                {data.keteranganSistem?.trim() ? (
                  <Field label="Keterangan Sistem">{dash(data.keteranganSistem)}</Field>
                ) : null}
                {keteranganUser ? (
                  <Field label="Keterangan User">{keteranganUser}</Field>
                ) : null}
                {(data.coaDebitKode || data.coaDebitNama) && (
                  <Field label="COA Debit (header)">
                    {coaLabel(data.coaDebitKode, data.coaDebitNama)}
                  </Field>
                )}
                {(data.coaCreditKode || data.coaCreditNama) && (
                  <Field label="COA Kredit (header)">
                    {coaLabel(data.coaCreditKode, data.coaCreditNama)}
                  </Field>
                )}
                {data.journalEntryId != null ? (
                  <Field label="ID Jurnal">{data.journalEntryId}</Field>
                ) : null}
                {data.journalBusinessDate ? (
                  <Field label="Tgl. Jurnal">
                    {formatDateId(data.journalBusinessDate)}
                  </Field>
                ) : null}
                {data.journalEventType?.trim() ? (
                  <Field label="Event Jurnal">{dash(data.journalEventType)}</Field>
                ) : null}
              </div>
            </div>

            {hasNasabahSection(data) ? (
              <div className={`${styles.detailCard} ${styles.blockGap}`}>
                <p className={styles.sectionTitle}>Nasabah / Rekening</p>
                <div className={styles.detailGrid}>
                  {data.cif?.trim() || data.namaNasabah?.trim() || data.debiturId != null ? (
                    <>
                      <Field label="CIF">{dash(data.cif)}</Field>
                      <Field label="Nama Nasabah">{dash(data.namaNasabah)}</Field>
                      {data.debiturId != null ? (
                        <Field label="ID Debitur">{data.debiturId}</Field>
                      ) : null}
                    </>
                  ) : null}
                  {data.norek?.trim() ? (
                    <Field label="No. Rekening">{dash(data.norek)}</Field>
                  ) : null}
                  {data.norekTujuan?.trim() ? (
                    <Field label="No. Rekening Tujuan">{dash(data.norekTujuan)}</Field>
                  ) : null}
                  {data.noKontrak?.trim() || data.loanContractId != null ? (
                    <>
                      <Field label="No. Kontrak">{dash(data.noKontrak)}</Field>
                      {data.loanContractId != null ? (
                        <Field label="ID Kontrak">{data.loanContractId}</Field>
                      ) : null}
                    </>
                  ) : null}
                  {data.noKontrakTujuan?.trim() || data.loanContractIdTujuan != null ? (
                    <>
                      <Field label="No. Kontrak Tujuan">{dash(data.noKontrakTujuan)}</Field>
                      {data.loanContractIdTujuan != null ? (
                        <Field label="ID Kontrak Tujuan">{data.loanContractIdTujuan}</Field>
                      ) : null}
                    </>
                  ) : null}
                </div>
              </div>
            ) : null}

            {hasReversalSection(data) ? (
              <div className={`${styles.detailCard} ${styles.blockGap}`}>
                <p className={styles.sectionTitle}>Reversal</p>
                <div className={styles.detailGrid}>
                  {data.kodeTransaksiAsal?.trim() ? (
                    <Field label="No. Transaksi Asal (di-reversal)">
                      <TransaksiLink kode={data.kodeTransaksiAsal} />
                    </Field>
                  ) : null}
                  {data.kodeTransaksiReversal?.trim() ? (
                    <Field label="No. Transaksi Reversal">
                      <TransaksiLink kode={data.kodeTransaksiReversal} />
                    </Field>
                  ) : null}
                  {data.sourceTxnCode?.trim() ? (
                    <Field label="XX Sumber">{dash(data.sourceTxnCode)}</Field>
                  ) : null}
                  {data.sourceTable?.trim() ? (
                    <Field label="Tabel Sumber">{dash(data.sourceTable)}</Field>
                  ) : null}
                  {data.sourceId != null ? (
                    <Field label="ID Sumber">{data.sourceId}</Field>
                  ) : null}
                </div>
              </div>
            ) : null}

            <div className={`${styles.detailCard} ${styles.blockGap}`}>
              <p className={styles.sectionTitle}>Posting COA</p>
              {!data.journalMissing ? (
                <div className={styles.detailGrid} style={{ marginBottom: 12 }}>
                  <Field label="User">{journalUserLabel(data)}</Field>
                  <Field label="Otor">{journalOtorLabel(data)}</Field>
                </div>
              ) : null}
              {!lines.length ? (
                <Alert
                  type="info"
                  showIcon
                  message="Tidak ada baris posting"
                  description={
                    data.journalMissing
                      ? 'Jurnal terkait tidak ditemukan, sehingga tabel Debit/Kredit kosong.'
                      : 'Transaksi ini tidak memiliki baris journal line.'
                  }
                />
              ) : (
                <div className={journalDenseStyles.root}>
                  <Table
                    rowKey={(r) => `${r.lineNo}-${r.coaKode}-${r.side}`}
                    columns={lineColumns}
                    dataSource={lines}
                    pagination={false}
                    size="small"
                    scroll={{ x: 740 }}
                    summary={() => (
                      <Table.Summary.Row>
                        <Table.Summary.Cell index={0} colSpan={4}>
                          <Text strong>Total</Text>
                        </Table.Summary.Cell>
                        <Table.Summary.Cell index={4} align="right">
                          <Text strong className={journalDenseStyles.amountCell}>
                            {formatRp(totalDebit)}
                          </Text>
                        </Table.Summary.Cell>
                        <Table.Summary.Cell index={5} align="right">
                          <Text strong className={journalDenseStyles.amountCell}>
                            {formatRp(totalKredit)}
                          </Text>
                        </Table.Summary.Cell>
                      </Table.Summary.Row>
                    )}
                  />
                </div>
              )}
            </div>

            <div className={styles.footerBar}>
              <Button onClick={backToList}>Kembali</Button>
              <Text type="secondary">
                Atau buka{' '}
                <Link to={consoleHref}>console laporan transaksi</Link>
              </Text>
            </div>
          </>
        ) : loading ? (
          <div className={styles.loadingPlaceholder}>
            <Text type="secondary">Memuat detail transaksi…</Text>
          </div>
        ) : null}
      </Spin>
    </div>
  )
}
