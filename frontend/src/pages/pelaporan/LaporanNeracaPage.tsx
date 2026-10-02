import { useEffect, useMemo, useState } from 'react'
import { useNavigate, useSearchParams } from 'react-router-dom'
import {
  Alert,
  App,
  Button,
  DatePicker,
  Dropdown,
  Form,
  Space,
  Table,
  Typography,
} from 'antd'
import type { ColumnsType } from 'antd/es/table'
import type { MenuProps } from 'antd'
import dayjs, { type Dayjs } from 'dayjs'
import 'dayjs/locale/id'
import {
  getLaporanNeracaLayer1,
  type LaporanNeracaLayer1,
  type LaporanNeracaRow,
  type NeracaSection,
} from '../../api/laporanNeraca'
import {
  exportLaporanNeracaLayer1Excel,
  exportLaporanNeracaLayer1Pdf,
} from '../../utils/laporanNeracaExport'
import shared from './NominatifKredit.module.css'
import styles from './LaporanNeraca.module.css'

dayjs.locale('id')

const { Title } = Typography

type FilterValues = {
  periode?: Dayjs | null
  pembanding?: Dayjs | null
}

type DisplayFilters = {
  periode: string
  pembanding: string | null
}

type TableRow = {
  key: string
  kode: string
  uraian: string
  saldo: number
  kind: 'data' | 'synthetic' | 'footer'
}

function monthLabel(yyyyMm: string): string {
  const d = dayjs(`${yyyyMm}-01`)
  if (!d.isValid()) return yyyyMm
  return d.format('MMMM YYYY')
}

function formatRpParen(n: number | null | undefined) {
  if (n == null || Number.isNaN(Number(n))) return '—'
  const v = Number(n)
  const abs = Math.abs(v).toLocaleString('id-ID')
  if (v < 0) {
    return <span className={`${styles.amountCell} ${styles.amountNeg}`}>({abs})</span>
  }
  return <span className={styles.amountCell}>{abs}</span>
}

function formatDateId(iso: string | null | undefined) {
  if (!iso) return '—'
  const [y, m, d] = iso.split('-')
  if (!y || !m || !d) return iso
  return `${d}/${m}/${y}`
}

function pctOf(selisih: number, pembanding: number): number | null {
  if (pembanding === 0) return selisih === 0 ? 0 : null
  return (selisih / pembanding) * 100
}

function formatPct(pct: number | null) {
  if (pct == null || Number.isNaN(pct)) return '—'
  return `${pct.toLocaleString('id-ID', { maximumFractionDigits: 2 })}%`
}

function parseYm(value: string | null): string | null {
  if (!value) return null
  return /^\d{4}-\d{2}$/.test(value) ? value : null
}

function toYm(d: Dayjs | null | undefined): string | null {
  if (!d || !d.isValid()) return null
  return d.format('YYYY-MM')
}

function mapDataRows(rows: LaporanNeracaRow[]): TableRow[] {
  return rows.map((r) => ({
    key: `coa-${r.coaId}`,
    kode: r.kode,
    uraian: r.nama,
    saldo: r.saldo,
    kind: 'data' as const,
  }))
}

function buildColumns(display: DisplayFilters): ColumnsType<TableRow> {
  const periodeLabel = monthLabel(display.periode)
  const cols: ColumnsType<TableRow> = [
    {
      title: 'Kode',
      dataIndex: 'kode',
      width: 100,
      render: (v: string, row) => (row.kind === 'data' ? v : ''),
    },
    {
      title: 'Uraian',
      dataIndex: 'uraian',
      ellipsis: true,
      render: (v: string, row) =>
        row.kind === 'footer' ? <strong>{v}</strong> : v,
    },
    {
      title: periodeLabel,
      dataIndex: 'saldo',
      width: 140,
      align: 'right',
      render: (v: number) => formatRpParen(v),
    },
  ]

  if (display.pembanding) {
    const pembandingLabel = monthLabel(display.pembanding)
    cols.push(
      {
        title: pembandingLabel,
        key: 'pembanding',
        width: 140,
        align: 'right',
        // Phase-1: kolom pembanding menampilkan saldo berjalan yang sama
        render: (_v, row) => formatRpParen(row.saldo),
      },
      {
        title: 'Selisih',
        key: 'selisih',
        width: 120,
        align: 'right',
        render: () => formatRpParen(0),
      },
      {
        title: '%',
        key: 'pct',
        width: 80,
        align: 'right',
        render: (_v, row) => formatPct(pctOf(0, row.saldo)),
      },
    )
  }

  return cols
}

function SectionTable({
  title,
  barClass,
  section,
  rows,
  footerRows,
  display,
  onOpenSection,
}: {
  title: string
  barClass: string
  section: NeracaSection
  rows: TableRow[]
  footerRows: TableRow[]
  display: DisplayFilters
  onOpenSection: (section: NeracaSection) => void
}) {
  const columns = useMemo(() => buildColumns(display), [display])
  const dataSource = [...rows, ...footerRows]

  return (
    <div className={styles.sectionCard}>
      <button
        type="button"
        className={`${styles.sectionBar} ${barClass}`}
        onClick={() => onOpenSection(section)}
      >
        <span>{title}</span>
        <span className={styles.sectionBarHint}>Detail →</span>
      </button>
      <Table
        rowKey="key"
        size="small"
        pagination={false}
        columns={columns}
        dataSource={dataSource}
        rowClassName={(row) => {
          if (row.kind === 'footer') return styles.footerRow
          if (row.kind === 'synthetic') return styles.syntheticRow
          return ''
        }}
        locale={{ emptyText: 'Tidak ada akun aktif' }}
      />
    </div>
  )
}

export function LaporanNeracaPage() {
  const { message } = App.useApp()
  const navigate = useNavigate()
  const [searchParams, setSearchParams] = useSearchParams()
  const [form] = Form.useForm<FilterValues>()
  const [data, setData] = useState<LaporanNeracaLayer1 | null>(null)
  const [loading, setLoading] = useState(false)
  const [loadError, setLoadError] = useState<string | null>(null)
  const [display, setDisplay] = useState<DisplayFilters | null>(null)

  const syncUrl = (filters: DisplayFilters) => {
    const next = new URLSearchParams()
    next.set('periode', filters.periode)
    if (filters.pembanding) next.set('pembanding', filters.pembanding)
    setSearchParams(next, { replace: true })
  }

  const applyDisplay = (periode: string, pembanding: string | null) => {
    const filters: DisplayFilters = { periode, pembanding }
    setDisplay(filters)
    syncUrl(filters)
    form.setFieldsValue({
      periode: dayjs(`${periode}-01`),
      pembanding: pembanding ? dayjs(`${pembanding}-01`) : null,
    })
  }

  const load = async () => {
    setLoading(true)
    setLoadError(null)
    try {
      const res = await getLaporanNeracaLayer1()
      setData(res)

      const qPeriode = parseYm(searchParams.get('periode'))
      const qPembanding = parseYm(searchParams.get('pembanding'))
      const defaultPeriode = res.tanggalSistem.slice(0, 7)
      const periode = qPeriode ?? defaultPeriode
      const pembanding = qPembanding && qPembanding !== periode ? qPembanding : null
      applyDisplay(periode, pembanding)
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Gagal memuat laporan neraca'
      setLoadError(msg)
      setData(null)
      message.error(msg)
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  const onTampilkan = (values: FilterValues) => {
    const periode = toYm(values.periode ?? null)
    if (!periode) {
      message.warning('Periode wajib diisi')
      return
    }
    const pembandingRaw = toYm(values.pembanding ?? null)
    const pembanding = pembandingRaw && pembandingRaw !== periode ? pembandingRaw : null
    applyDisplay(periode, pembanding)
  }

  const openSection = (section: NeracaSection) => {
    if (!display) return
    const qs = new URLSearchParams()
    qs.set('periode', display.periode)
    if (display.pembanding) qs.set('pembanding', display.pembanding)
    navigate(`/pelaporan/neraca/${section}?${qs.toString()}`)
  }

  const exportMenu: MenuProps['items'] = [
    {
      key: 'excel',
      label: 'Export Excel',
      onClick: () => {
        if (!data || !display) {
          message.warning('Tidak ada data untuk diekspor')
          return
        }
        try {
          exportLaporanNeracaLayer1Excel(data, {
            periode: display.periode,
            pembanding: display.pembanding,
            periodeLabel: monthLabel(display.periode),
            pembandingLabel: display.pembanding ? monthLabel(display.pembanding) : null,
          })
          message.success('Excel laporan neraca berhasil diunduh')
        } catch (err) {
          message.error(err instanceof Error ? err.message : 'Gagal export Excel')
        }
      },
    },
    {
      key: 'pdf',
      label: 'Export PDF',
      onClick: () => {
        if (!data || !display) {
          message.warning('Tidak ada data untuk diekspor')
          return
        }
        try {
          exportLaporanNeracaLayer1Pdf(data, {
            periode: display.periode,
            pembanding: display.pembanding,
            periodeLabel: monthLabel(display.periode),
            pembandingLabel: display.pembanding ? monthLabel(display.pembanding) : null,
          })
          message.success('PDF laporan neraca berhasil diunduh')
        } catch (err) {
          message.error(err instanceof Error ? err.message : 'Gagal export PDF')
        }
      },
    },
  ]

  const asetRows = data ? mapDataRows(data.asetRows) : []
  const kewajibanRows = data ? mapDataRows(data.kewajibanRows) : []
  const modalRows = data
    ? [
        ...mapDataRows(data.modalRows),
        {
          key: 'laba-tahun-berjalan',
          kode: '',
          uraian: 'Laba Tahun Berjalan',
          saldo: data.labaTahunBerjalan,
          kind: 'synthetic' as const,
        },
      ]
    : []

  return (
    <div className={shared.page}>
      <div className={shared.header}>
        <div>
          <Title level={3} className={shared.title}>
            Laporan Neraca
          </Title>
          <p className={shared.subtitle}>
            Ringkasan posisi keuangan: Aset, Kewajiban, dan Ekuitas (termasuk Laba Tahun Berjalan).
            Klik judul seksi untuk melihat rincian akun.
          </p>
        </div>
        <Dropdown menu={{ items: exportMenu }} placement="bottomRight">
          <Button type="primary" disabled={!data}>
            Export
          </Button>
        </Dropdown>
      </div>

      <Alert
        type="info"
        showIcon
        className={shared.posisiAlert}
        message={
          data?.tanggalSistem
            ? `Posisi per tanggal sistem: ${formatDateId(data.tanggalSistem)}`
            : loading
              ? 'Memuat tanggal sistem…'
              : 'Tanggal sistem belum tersedia'
        }
        description="Nominal memakai saldo berjalan (gl_balances). Periode / pembanding hanya label kolom pada fase ini."
      />

      {data && !data.balanced ? (
        <Alert
          type="warning"
          showIcon
          className={shared.errorAlert}
          message="Neraca belum seimbang"
          description={`Aset ≠ Kewajiban + Ekuitas (incl. laba). Selisih: ${
            data.selisihNeraca < 0
              ? `(${Math.abs(data.selisihNeraca).toLocaleString('id-ID')})`
              : data.selisihNeraca.toLocaleString('id-ID')
          }`}
        />
      ) : null}

      {loadError ? (
        <Alert
          type="error"
          showIcon
          className={shared.errorAlert}
          message="Gagal memuat data"
          description={loadError}
          action={
            <Button size="small" onClick={() => void load()}>
              Coba lagi
            </Button>
          }
        />
      ) : null}

      <div className={shared.filterCard}>
        <Form form={form} layout="vertical" onFinish={onTampilkan}>
          <div className={shared.filterGrid}>
            <Form.Item
              name="periode"
              label="Periode"
              className={shared.filterItem}
              rules={[{ required: true, message: 'Periode wajib diisi' }]}
            >
              <DatePicker picker="month" format="MMMM YYYY" style={{ width: '100%' }} allowClear={false} />
            </Form.Item>
            <Form.Item name="pembanding" label="Pembanding" className={shared.filterItem}>
              <DatePicker picker="month" format="MMMM YYYY" style={{ width: '100%' }} allowClear />
            </Form.Item>
            <Form.Item label=" " className={shared.filterActions}>
              <Space>
                <Button type="primary" htmlType="submit" loading={loading}>
                  Tampilkan
                </Button>
                <Button
                  onClick={() => {
                    if (!data) return
                    const defaultPeriode = data.tanggalSistem.slice(0, 7)
                    applyDisplay(defaultPeriode, null)
                  }}
                >
                  Reset
                </Button>
              </Space>
            </Form.Item>
          </div>
        </Form>
      </div>

      {display && data ? (
        <div className={styles.columns}>
          <div>
            <SectionTable
              title="Aset"
              barClass={styles.sectionBarAset}
              section="aset"
              rows={asetRows}
              footerRows={[
                {
                  key: 'total-aset',
                  kode: '',
                  uraian: 'TOTAL ASET',
                  saldo: data.totalAset,
                  kind: 'footer',
                },
              ]}
              display={display}
              onOpenSection={openSection}
            />
          </div>
          <div>
            <SectionTable
              title="Kewajiban"
              barClass={styles.sectionBarKewajiban}
              section="kewajiban"
              rows={kewajibanRows}
              footerRows={[
                {
                  key: 'total-kewajiban',
                  kode: '',
                  uraian: 'TOTAL KEWAJIBAN',
                  saldo: data.totalKewajiban,
                  kind: 'footer',
                },
              ]}
              display={display}
              onOpenSection={openSection}
            />
            <SectionTable
              title="Ekuitas"
              barClass={styles.sectionBarModal}
              section="modal"
              rows={modalRows}
              footerRows={[
                {
                  key: 'total-modal',
                  kode: '',
                  uraian: 'Total Ekuitas',
                  saldo: data.totalModal,
                  kind: 'footer',
                },
                {
                  key: 'total-kewajiban-modal',
                  kode: '',
                  uraian: 'TOTAL KEWAJIBAN DAN EKUITAS',
                  saldo: data.totalKewajibanDanModal,
                  kind: 'footer',
                },
              ]}
              display={display}
              onOpenSection={openSection}
            />
          </div>
        </div>
      ) : loading ? (
        <div className={shared.loadingPlaceholder}>Memuat laporan neraca…</div>
      ) : null}
    </div>
  )
}
