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
  getLaporanLabaRugiLayer1,
  type LabaRugiSection,
  type LaporanLabaRugiLayer1,
  type LaporanLabaRugiRow,
} from '../../api/laporanLabaRugi'
import {
  exportLaporanLabaRugiLayer1Excel,
  exportLaporanLabaRugiLayer1Pdf,
} from '../../utils/laporanLabaRugiExport'
import { useCoaWarna } from '../../hooks/useCoaWarna'
import shared from './NominatifKredit.module.css'
import styles from './LaporanLabaRugi.module.css'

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
  level: number
  saldo: number
  kind: 'data' | 'footer'
}

type ColorFor = (kode: string, level: number) => string | undefined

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

function mapDataRows(rows: LaporanLabaRugiRow[]): TableRow[] {
  return rows.map((r) => ({
    key: `coa-${r.coaId}`,
    kode: r.kode,
    uraian: r.nama,
    level: r.level,
    saldo: r.saldo,
    kind: 'data' as const,
  }))
}

function accentText(value: string, accent: string | undefined) {
  if (!accent) return value
  return <span style={{ color: accent }}>{value}</span>
}

function buildColumns(display: DisplayFilters, colorFor: ColorFor): ColumnsType<TableRow> {
  const periodeLabel = monthLabel(display.periode)
  const cols: ColumnsType<TableRow> = [
    {
      title: 'Kode',
      dataIndex: 'kode',
      width: 100,
      render: (v: string, row) =>
        row.kind === 'data' ? accentText(v, colorFor(row.kode, row.level)) : '',
    },
    {
      title: 'Uraian',
      dataIndex: 'uraian',
      ellipsis: true,
      render: (v: string, row) => {
        if (row.kind === 'footer') return <strong>{v}</strong>
        if (row.kind === 'data') return accentText(v, colorFor(row.kode, row.level))
        return v
      },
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
  barColor,
  section,
  rows,
  footerRows,
  display,
  colorFor,
  onOpenSection,
}: {
  title: string
  barClass: string
  barColor?: string
  section: LabaRugiSection
  rows: TableRow[]
  footerRows: TableRow[]
  display: DisplayFilters
  colorFor: ColorFor
  onOpenSection: (section: LabaRugiSection) => void
}) {
  const columns = useMemo(() => buildColumns(display, colorFor), [display, colorFor])
  const dataSource = [...rows, ...footerRows]

  return (
    <div className={styles.sectionCard}>
      <button
        type="button"
        className={`${styles.sectionBar} ${barClass}`}
        style={barColor ? { background: barColor } : undefined}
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
          const parts: string[] = []
          if (row.kind === 'footer') parts.push(styles.footerRow)
          if (row.kind === 'data' && colorFor(row.kode, row.level)) {
            parts.push(styles.coaAccentRow)
          }
          return parts.join(' ')
        }}
        onRow={(row) => {
          if (row.kind !== 'data') return {}
          const accent = colorFor(row.kode, row.level)
          if (!accent) return {}
          return { style: { ['--coa-accent' as string]: accent } }
        }}
        locale={{ emptyText: 'Tidak ada akun aktif' }}
      />
    </div>
  )
}

export function LaporanLabaRugiPage() {
  const { message } = App.useApp()
  const navigate = useNavigate()
  const [searchParams, setSearchParams] = useSearchParams()
  const [form] = Form.useForm<FilterValues>()
  const { colorFor, colorForRoot } = useCoaWarna()
  const [data, setData] = useState<LaporanLabaRugiLayer1 | null>(null)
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
      const res = await getLaporanLabaRugiLayer1()
      setData(res)

      const qPeriode = parseYm(searchParams.get('periode'))
      const qPembanding = parseYm(searchParams.get('pembanding'))
      const defaultPeriode = res.tanggalSistem.slice(0, 7)
      const periode = qPeriode ?? defaultPeriode
      const pembanding = qPembanding && qPembanding !== periode ? qPembanding : null
      applyDisplay(periode, pembanding)
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Gagal memuat laporan laba rugi'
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

  const openSection = (section: LabaRugiSection) => {
    if (!display) return
    const qs = new URLSearchParams()
    qs.set('periode', display.periode)
    if (display.pembanding) qs.set('pembanding', display.pembanding)
    navigate(`/pelaporan/laba-rugi/${section}?${qs.toString()}`)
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
          exportLaporanLabaRugiLayer1Excel(data, {
            periode: display.periode,
            pembanding: display.pembanding,
            periodeLabel: monthLabel(display.periode),
            pembandingLabel: display.pembanding ? monthLabel(display.pembanding) : null,
          })
          message.success('Excel laporan laba rugi berhasil diunduh')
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
          exportLaporanLabaRugiLayer1Pdf(data, {
            periode: display.periode,
            pembanding: display.pembanding,
            periodeLabel: monthLabel(display.periode),
            pembandingLabel: display.pembanding ? monthLabel(display.pembanding) : null,
          })
          message.success('PDF laporan laba rugi berhasil diunduh')
        } catch (err) {
          message.error(err instanceof Error ? err.message : 'Gagal export PDF')
        }
      },
    },
  ]

  const pendapatanRows = data ? mapDataRows(data.pendapatanRows) : []
  const bebanRows = data ? mapDataRows(data.bebanRows) : []

  return (
    <div className={shared.page}>
      <div className={shared.header}>
        <div>
          <Title level={3} className={shared.title}>
            Laporan Laba Rugi
          </Title>
          <p className={shared.subtitle}>
            Ringkasan pendapatan dan beban. Klik judul seksi untuk melihat rincian akun.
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
        <>
          <div className={styles.columns}>
            <div>
              <SectionTable
                title="Pendapatan"
                barClass={styles.sectionBarPendapatan}
                barColor={colorForRoot('400000', 1)}
                section="pendapatan"
                rows={pendapatanRows}
                footerRows={[
                  {
                    key: 'total-pendapatan',
                    kode: '',
                    uraian: 'TOTAL PENDAPATAN',
                    level: 0,
                    saldo: data.totalPendapatan,
                    kind: 'footer',
                  },
                ]}
                display={display}
                colorFor={colorFor}
                onOpenSection={openSection}
              />
            </div>
            <div>
              <SectionTable
                title="Beban"
                barClass={styles.sectionBarBeban}
                barColor={colorForRoot('500000', 1)}
                section="beban"
                rows={bebanRows}
                footerRows={[
                  {
                    key: 'total-beban',
                    kode: '',
                    uraian: 'TOTAL BEBAN',
                    level: 0,
                    saldo: data.totalBeban,
                    kind: 'footer',
                  },
                ]}
                display={display}
                colorFor={colorFor}
                onOpenSection={openSection}
              />
            </div>
          </div>

          <div className={styles.summaryBar}>
            <span className={styles.summaryBarLabel}>Laba Rugi Tahun Berjalan</span>
            {formatRpParen(data.labaRugiTahunBerjalan)}
          </div>
        </>
      ) : loading ? (
        <div className={shared.loadingPlaceholder}>Memuat laporan laba rugi…</div>
      ) : null}
    </div>
  )
}
