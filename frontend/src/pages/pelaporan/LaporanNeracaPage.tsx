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
import { useCoaWarna } from '../../hooks/useCoaWarna'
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
  level: number
  saldo: number
  kind: 'data' | 'synthetic' | 'footer'
}

type ColorFor = (kode: string, level: number) => string | undefined

function periodLabel(yyyyMmDd: string): string {
  const d = dayjs(yyyyMmDd)
  if (!d.isValid()) return yyyyMmDd
  return d.format('DD MMMM YYYY')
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

function mapDataRows(rows: LaporanNeracaRow[]): TableRow[] {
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
      width: 140,
      align: 'right',
      render: (v: number) => formatRpParen(v),
    },
  ]

  if (display.pembanding) {
    const pembandingLabel = periodLabel(display.pembanding)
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
  section: NeracaSection
  rows: TableRow[]
  footerRows: TableRow[]
  display: DisplayFilters
  colorFor: ColorFor
  onOpenSection: (section: NeracaSection) => void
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
          if (row.kind === 'synthetic') parts.push(styles.syntheticRow)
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

export function LaporanNeracaPage() {
  const { message } = App.useApp()
  const navigate = useNavigate()
  const [searchParams, setSearchParams] = useSearchParams()
  const [form] = Form.useForm<FilterValues>()
  const { colorFor, colorForRoot } = useCoaWarna()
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
      periode: dayjs(periode),
      pembanding: pembanding ? dayjs(pembanding) : null,
    })
  }

  const load = async () => {
    setLoading(true)
    setLoadError(null)
    try {
      const res = await getLaporanNeracaLayer1()
      setData(res)

      const qPeriode = parseYmd(searchParams.get('periode'))
      const qPembanding = parseYmd(searchParams.get('pembanding'))
      const defaultPeriode = res.tanggalSistem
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
    const periode = toYmd(values.periode ?? null)
    if (!periode) {
      message.warning('Periode wajib diisi')
      return
    }
    const pembandingRaw = toYmd(values.pembanding ?? null)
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
            periodeLabel: periodLabel(display.periode),
            pembandingLabel: display.pembanding ? periodLabel(display.pembanding) : null,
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
            periodeLabel: periodLabel(display.periode),
            pembandingLabel: display.pembanding ? periodLabel(display.pembanding) : null,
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
          level: 0,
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
              <DatePicker format="DD/MM/YYYY" style={{ width: '100%' }} allowClear={false} />
            </Form.Item>
            <Form.Item name="pembanding" label="Pembanding" className={shared.filterItem}>
              <DatePicker format="DD/MM/YYYY" style={{ width: '100%' }} allowClear />
            </Form.Item>
            <Form.Item label=" " className={shared.filterActions}>
              <Space>
                <Button type="primary" htmlType="submit" loading={loading}>
                  Tampilkan
                </Button>
                <Button
                  onClick={() => {
                    if (!data) return
                    applyDisplay(data.tanggalSistem, null)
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
              barColor={colorForRoot('100000', 1)}
              section="aset"
              rows={asetRows}
              footerRows={[
                {
                  key: 'total-aset',
                  kode: '',
                  uraian: 'TOTAL ASET',
                  level: 0,
                  saldo: data.totalAset,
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
              title="Kewajiban"
              barClass={styles.sectionBarKewajiban}
              barColor={colorForRoot('200000', 1)}
              section="kewajiban"
              rows={kewajibanRows}
              footerRows={[
                {
                  key: 'total-kewajiban',
                  kode: '',
                  uraian: 'TOTAL KEWAJIBAN',
                  level: 0,
                  saldo: data.totalKewajiban,
                  kind: 'footer',
                },
              ]}
              display={display}
              colorFor={colorFor}
              onOpenSection={openSection}
            />
            <SectionTable
              title="Ekuitas"
              barClass={styles.sectionBarModal}
              barColor={colorForRoot('300000', 1)}
              section="modal"
              rows={modalRows}
              footerRows={[
                {
                  key: 'total-modal',
                  kode: '',
                  uraian: 'Total Ekuitas',
                  level: 0,
                  saldo: data.totalModal,
                  kind: 'footer',
                },
                {
                  key: 'total-kewajiban-modal',
                  kode: '',
                  uraian: 'TOTAL KEWAJIBAN DAN EKUITAS',
                  level: 0,
                  saldo: data.totalKewajibanDanModal,
                  kind: 'footer',
                },
              ]}
              display={display}
              colorFor={colorFor}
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
