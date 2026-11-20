import { useEffect, useMemo, useRef, useState } from 'react'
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
  getLaporanLabaRugiLayer2,
  type LabaRugiSection,
  type LaporanLabaRugiLayer1,
  type LaporanLabaRugiRow,
} from '../../api/laporanLabaRugi'
import {
  exportLaporanLabaRugiConsoleExcel,
  exportLaporanLabaRugiConsolePdf,
} from '../../utils/laporanLabaRugiExport'
import { CabangFilterSelect } from '../../components/CabangFilterSelect'
import { useCabangFilter } from '../../hooks/useCabangFilter'
import { useCoaWarna } from '../../hooks/useCoaWarna'
import { formatRpParen as formatRpParenValue } from '../../utils/formatMoney'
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
  saldoPembanding: number | null
  kind: 'data' | 'footer'
}

type ColorFor = (kode: string, level: number) => string | undefined

function periodLabel(yyyyMmDd: string): string {
  const d = dayjs(yyyyMmDd)
  if (!d.isValid()) return yyyyMmDd
  return d.format('DD MMMM YYYY')
}

function formatRpParen(n: number | null | undefined) {
  const text = formatRpParenValue(n)
  if (n == null || Number.isNaN(Number(n))) return text
  if (Number(n) < 0) {
    return <span className={`${styles.amountCell} ${styles.amountNeg}`}>{text}</span>
  }
  return <span className={styles.amountCell}>{text}</span>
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

/** Terima YYYY-MM-DD; URL lama YYYY-MM dinormalisasi ke hari pertama bulan. */
function parseYmd(value: string | null): string | null {
  if (!value) return null
  if (/^\d{4}-\d{2}-\d{2}$/.test(value)) {
    const d = dayjs(value)
    return d.isValid() ? value : null
  }
  if (/^\d{4}-\d{2}$/.test(value)) {
    const d = dayjs(`${value}-01`)
    return d.isValid() ? d.format('YYYY-MM-DD') : null
  }
  return null
}

function toYmd(d: Dayjs | null | undefined): string | null {
  if (!d || !d.isValid()) return null
  return d.format('YYYY-MM-DD')
}

function mapDataRows(rows: LaporanLabaRugiRow[]): TableRow[] {
  return rows.map((r) => ({
    key: `coa-${r.coaId}`,
    kode: r.kode,
    uraian: r.nama,
    level: r.level,
    saldo: r.saldo,
    saldoPembanding: r.saldoPembanding,
    kind: 'data' as const,
  }))
}

function accentText(value: string, accent: string | undefined) {
  if (!accent) return value
  return <span style={{ color: accent }}>{value}</span>
}

function buildColumns(display: DisplayFilters, colorFor: ColorFor): ColumnsType<TableRow> {
  const periodeLabel = periodLabel(display.periode)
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
      width: 160,
      align: 'right',
      onCell: () => ({ className: styles.amountCell }),
      render: (v: number) => formatRpParen(v),
    },
  ]

  if (display.pembanding) {
    const pembandingLabel = periodLabel(display.pembanding)
    cols.push(
      {
        title: pembandingLabel,
        key: 'pembanding',
        width: 160,
        align: 'right',
        onCell: () => ({ className: styles.amountCell }),
        render: (_v, row) => formatRpParen(row.saldoPembanding),
      },
      {
        title: 'Selisih',
        key: 'selisih',
        width: 160,
        align: 'right',
        onCell: () => ({ className: styles.amountCell }),
        render: (_v, row) => {
          if (row.saldoPembanding == null) return formatRpParen(null)
          return formatRpParen(row.saldo - row.saldoPembanding)
        },
      },
      {
        title: '%',
        key: 'pct',
        width: 80,
        align: 'right',
        render: (_v, row) => {
          if (row.saldoPembanding == null) return formatPct(null)
          return formatPct(pctOf(row.saldo - row.saldoPembanding, row.saldoPembanding))
        },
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
  const cabangFilter = useCabangFilter()
  const { colorFor, colorForRoot } = useCoaWarna()
  const [data, setData] = useState<LaporanLabaRugiLayer1 | null>(null)
  const [loading, setLoading] = useState(false)
  const [exporting, setExporting] = useState(false)
  const [loadError, setLoadError] = useState<string | null>(null)
  const [display, setDisplay] = useState<DisplayFilters | null>(null)
  const initialLoadDone = useRef(false)

  const syncUrl = (filters: DisplayFilters, cabang: string | null) => {
    setSearchParams(
      (prev) => {
        const next = new URLSearchParams(prev)
        next.set('periode', filters.periode)
        if (filters.pembanding) next.set('pembanding', filters.pembanding)
        else next.delete('pembanding')
        if (cabang) next.set('cabang', cabang)
        return next
      },
      { replace: true },
    )
  }

  const applyDisplay = (
    periode: string,
    pembanding: string | null,
    cabang: string | null,
  ) => {
    const filters: DisplayFilters = { periode, pembanding }
    setDisplay(filters)
    syncUrl(filters, cabang)
    form.setFieldsValue({
      periode: dayjs(periode),
      pembanding: pembanding ? dayjs(pembanding) : null,
    })
  }

  const load = async (
    periode?: string | null,
    pembanding?: string | null,
    cabang?: string | null,
  ) => {
    if (cabangFilter.empty) {
      setData(null)
      setDisplay(null)
      return
    }
    if (!cabang) return
    setLoading(true)
    setLoadError(null)
    try {
      const res = await getLaporanLabaRugiLayer1({
        periode: periode ?? undefined,
        pembanding: pembanding ?? undefined,
        cabang,
      })
      setData(res)

      const resolvedPeriode = res.periode
      const resolvedPembanding =
        res.pembanding && res.pembanding !== resolvedPeriode ? res.pembanding : null
      applyDisplay(resolvedPeriode, resolvedPembanding, cabang)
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
    if (cabangFilter.loading || initialLoadDone.current) return
    if (cabangFilter.empty) {
      initialLoadDone.current = true
      return
    }
    if (!cabangFilter.cabang) return
    initialLoadDone.current = true
    const qPeriode = parseYmd(searchParams.get('periode'))
    const qPembanding = parseYmd(searchParams.get('pembanding'))
    void load(qPeriode, qPembanding, cabangFilter.cabang)
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [cabangFilter.loading, cabangFilter.cabang, cabangFilter.empty])

  const onTampilkan = (values: FilterValues) => {
    if (cabangFilter.empty || !cabangFilter.cabang) return
    const periode = toYmd(values.periode ?? null)
    if (!periode) {
      message.warning('Periode wajib diisi')
      return
    }
    if (data?.tanggalSistem && dayjs(periode).isAfter(dayjs(data.tanggalSistem), 'day')) {
      message.warning('Periode tidak boleh setelah tanggal sistem')
      return
    }
    const pembandingRaw = toYmd(values.pembanding ?? null)
    if (
      pembandingRaw &&
      data?.tanggalSistem &&
      dayjs(pembandingRaw).isAfter(dayjs(data.tanggalSistem), 'day')
    ) {
      message.warning('Pembanding tidak boleh setelah tanggal sistem')
      return
    }
    const pembanding = pembandingRaw && pembandingRaw !== periode ? pembandingRaw : null
    void load(periode, pembanding, cabangFilter.cabang)
  }

  const onReset = () => {
    if (cabangFilter.empty) return
    cabangFilter.resetCabang()
    const cab =
      cabangFilter.scope?.defaultCabang &&
      cabangFilter.options.some((o) => o.value === cabangFilter.scope?.defaultCabang)
        ? cabangFilter.scope.defaultCabang
        : cabangFilter.options.find((o) => o.value !== '000')?.value ??
          cabangFilter.options[0]?.value ??
          null
    if (!data?.tanggalSistem || !cab) return
    cabangFilter.setCabang(cab)
    form.setFieldsValue({ periode: dayjs(data.tanggalSistem), pembanding: null })
    void load(data.tanggalSistem, null, cab)
  }

  const openSection = (section: LabaRugiSection) => {
    if (!display) return
    const qs = new URLSearchParams()
    if (cabangFilter.cabang) qs.set('cabang', cabangFilter.cabang)
    qs.set('periode', display.periode)
    if (display.pembanding) qs.set('pembanding', display.pembanding)
    navigate(`/pelaporan/laba-rugi/${section}?${qs.toString()}`)
  }

  const runConsoleExport = async (format: 'excel' | 'pdf') => {
    if (!data || !display) {
      message.warning('Tidak ada data untuk diekspor')
      return
    }
    if (exporting) return

    setExporting(true)
    try {
      const query = {
        periode: display.periode,
        pembanding: display.pembanding ?? undefined,
        cabang: cabangFilter.cabang ?? undefined,
      }
      const [pendapatan, beban] = await Promise.all([
        getLaporanLabaRugiLayer2('pendapatan', query),
        getLaporanLabaRugiLayer2('beban', query),
      ])

      const filters = {
        cabang: cabangFilter.cabang ?? '001',
        periode: display.periode,
        pembanding: display.pembanding,
        periodeLabel: periodLabel(display.periode),
        pembandingLabel: display.pembanding ? periodLabel(display.pembanding) : null,
      }
      const layer2 = { pendapatan, beban }

      if (format === 'excel') {
        await exportLaporanLabaRugiConsoleExcel(data, layer2, filters)
        message.success('Excel laporan laba rugi berhasil diunduh')
      } else {
        await exportLaporanLabaRugiConsolePdf(data, layer2, filters)
        message.success('PDF laporan laba rugi berhasil diunduh')
      }
    } catch (err) {
      const fallback = format === 'excel' ? 'Gagal export Excel' : 'Gagal export PDF'
      message.error(err instanceof Error ? err.message : fallback)
    } finally {
      setExporting(false)
    }
  }

  const exportMenu: MenuProps['items'] = [
    {
      key: 'excel',
      label: 'Export Excel',
      disabled: exporting,
      onClick: () => {
        void runConsoleExport('excel')
      },
    },
    {
      key: 'pdf',
      label: 'Export PDF',
      disabled: exporting,
      onClick: () => {
        void runConsoleExport('pdf')
      },
    },
  ]

  const disabledDate = (current: Dayjs) => {
    if (!data?.tanggalSistem) return false
    return current.isAfter(dayjs(data.tanggalSistem), 'day')
  }

  const pendapatanRows = data ? mapDataRows(data.pendapatanRows) : []
  const bebanRows = data ? mapDataRows(data.bebanRows) : []

  const posisiMessage = (() => {
    if (!data?.tanggalSistem) {
      return loading ? 'Memuat tanggal sistem…' : 'Tanggal sistem belum tersedia'
    }
    const sistem = formatDateId(data.tanggalSistem)
    if (display?.periode && display.periode !== data.tanggalSistem) {
      return `Tanggal sistem: ${sistem} · Menampilkan posisi per ${formatDateId(display.periode)}`
    }
    return `Posisi per tanggal sistem: ${sistem}`
  })()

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
        <Dropdown
          menu={{ items: exportMenu }}
          placement="bottomRight"
          disabled={!data || exporting || cabangFilter.empty}
        >
          <Button type="primary" disabled={!data || exporting} loading={exporting}>
            Export
          </Button>
        </Dropdown>
      </div>

      <Alert
        type="info"
        showIcon
        className={shared.posisiAlert}
        message={posisiMessage}
        description="Nominal posisi per tanggal Periode (dan Pembanding bila diisi). Tanggal setelah tanggal sistem tidak diizinkan."
      />

      {cabangFilter.empty ? (
        <Alert
          type="warning"
          showIcon
          className={shared.errorAlert}
          message={cabangFilter.emptyMessage}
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
            <Button
              size="small"
              onClick={() =>
                void load(
                  display?.periode ?? parseYmd(searchParams.get('periode')),
                  display?.pembanding,
                  cabangFilter.cabang,
                )
              }
            >
              Coba lagi
            </Button>
          }
        />
      ) : null}

      {!cabangFilter.empty ? (
      <div className={shared.filterCard}>
        <Form form={form} layout="vertical" onFinish={onTampilkan}>
          <div className={shared.filterGrid}>
            <Form.Item label=" " className={shared.filterItem}>
              <CabangFilterSelect
                value={cabangFilter.cabang}
                options={cabangFilter.options}
                loading={cabangFilter.loading}
                onChange={(kode) => cabangFilter.setCabang(kode)}
              />
            </Form.Item>
            <Form.Item
              name="periode"
              label="Periode"
              className={shared.filterItem}
              rules={[{ required: true, message: 'Periode wajib diisi' }]}
            >
              <DatePicker
                format="DD/MM/YYYY"
                style={{ width: '100%' }}
                allowClear={false}
                disabledDate={disabledDate}
              />
            </Form.Item>
            <Form.Item name="pembanding" label="Pembanding" className={shared.filterItem}>
              <DatePicker
                format="DD/MM/YYYY"
                style={{ width: '100%' }}
                allowClear
                disabledDate={disabledDate}
              />
            </Form.Item>
            <Form.Item label=" " className={shared.filterActions}>
              <Space>
                <Button type="primary" htmlType="submit" loading={loading}>
                  Tampilkan
                </Button>
                <Button onClick={onReset} disabled={!data}>
                  Reset
                </Button>
              </Space>
            </Form.Item>
          </div>
        </Form>
      </div>
      ) : null}

      {display && data && !cabangFilter.empty ? (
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
                    saldoPembanding: data.totalPendapatanPembanding,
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
                    saldoPembanding: data.totalBebanPembanding,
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
