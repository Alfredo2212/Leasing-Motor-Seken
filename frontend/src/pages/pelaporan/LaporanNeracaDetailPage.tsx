import { useEffect, useMemo, useState } from 'react'
import { Link, useNavigate, useParams, useSearchParams } from 'react-router-dom'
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
  getLaporanNeracaLayer2,
  type LaporanNeracaLayer2,
  type LaporanNeracaTreeNode,
  type NeracaSection,
} from '../../api/laporanNeraca'
import {
  exportLaporanNeracaLayer2Excel,
  exportLaporanNeracaLayer2Pdf,
} from '../../utils/laporanNeracaExport'
import { useCoaWarna } from '../../hooks/useCoaWarna'
import shared from './NominatifKredit.module.css'
import styles from './LaporanNeraca.module.css'

dayjs.locale('id')

const { Title } = Typography

const VALID_SECTIONS: NeracaSection[] = ['aset', 'kewajiban', 'modal']

const SECTION_META: Record<
  NeracaSection,
  { label: string; title: string; barClass: string; rootKode: string }
> = {
  aset: {
    label: 'Aset',
    title: 'ASET',
    barClass: styles.sectionBarAset,
    rootKode: '100000',
  },
  kewajiban: {
    label: 'Kewajiban',
    title: 'KEWAJIBAN',
    barClass: styles.sectionBarKewajiban,
    rootKode: '200000',
  },
  modal: {
    label: 'Ekuitas',
    title: 'EKUITAS',
    barClass: styles.sectionBarModal,
    rootKode: '300000',
  },
}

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
  depth: number
  saldo: number
  kind: 'node' | 'synthetic' | 'footer'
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

function isNeracaSection(value: string): value is NeracaSection {
  return (VALID_SECTIONS as string[]).includes(value)
}

function flattenTree(nodes: LaporanNeracaTreeNode[], depth = 0): TableRow[] {
  const out: TableRow[] = []
  for (const n of nodes) {
    out.push({
      key: `coa-${n.coaId}`,
      kode: n.kode,
      uraian: n.nama,
      level: n.level,
      depth,
      saldo: n.saldo,
      kind: 'node',
    })
    if (n.children?.length) {
      out.push(...flattenTree(n.children, depth + 1))
    }
  }
  return out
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
      width: 110,
      render: (v: string, row) =>
        row.kind === 'node' ? accentText(v, colorFor(row.kode, row.level)) : '',
    },
    {
      title: 'Uraian',
      dataIndex: 'uraian',
      ellipsis: true,
      render: (v: string, row) => {
        if (row.kind === 'footer') return <strong>{v}</strong>
        if (row.kind === 'synthetic') {
          return <span className={styles.indentUraian}>{v}</span>
        }
        const accent = colorFor(row.kode, row.level)
        return (
          <span
            className={`${styles.indentUraian} ${row.depth === 0 ? styles.uraianL2 : ''}`}
            style={{ paddingLeft: row.depth * 18, ...(accent ? { color: accent } : {}) }}
          >
            {v}
          </span>
        )
      },
    },
    {
      title: periodeLabel,
      dataIndex: 'saldo',
      width: 150,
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
        width: 150,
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

export function LaporanNeracaDetailPage() {
  const { message } = App.useApp()
  const { section: sectionParam } = useParams<{ section: string }>()
  const [searchParams, setSearchParams] = useSearchParams()
  const navigate = useNavigate()
  const [form] = Form.useForm<FilterValues>()
  const { colorFor, colorForRoot } = useCoaWarna()

  const sectionKey = (sectionParam ?? '').toLowerCase()
  const sectionValid = isNeracaSection(sectionKey)
  const meta = sectionValid ? SECTION_META[sectionKey] : null

  const [data, setData] = useState<LaporanNeracaLayer2 | null>(null)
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

  const load = async (section: NeracaSection) => {
    setLoading(true)
    setLoadError(null)
    try {
      const res = await getLaporanNeracaLayer2(section)
      setData(res)

      const qPeriode = parseYmd(searchParams.get('periode'))
      const qPembanding = parseYmd(searchParams.get('pembanding'))
      const defaultPeriode = res.tanggalSistem
      const periode = qPeriode ?? defaultPeriode
      const pembanding = qPembanding && qPembanding !== periode ? qPembanding : null
      applyDisplay(periode, pembanding)
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Gagal memuat rincian neraca'
      setLoadError(msg)
      setData(null)
      message.error(msg)
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    if (!sectionValid) {
      setData(null)
      setLoadError('Seksi neraca tidak valid. Gunakan: aset, kewajiban, atau modal.')
      return
    }
    void load(sectionKey)
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [sectionKey])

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

  const backQs = useMemo(() => {
    const qs = new URLSearchParams()
    if (display?.periode) qs.set('periode', display.periode)
    else {
      const p = parseYmd(searchParams.get('periode'))
      if (p) qs.set('periode', p)
    }
    const pembanding =
      display?.pembanding ?? parseYmd(searchParams.get('pembanding'))
    if (pembanding) qs.set('pembanding', pembanding)
    return qs
  }, [display, searchParams])

  const backTo = `/pelaporan/neraca${backQs.toString() ? `?${backQs.toString()}` : ''}`

  const exportMenu: MenuProps['items'] = [
    {
      key: 'excel',
      label: 'Export Excel',
      onClick: () => {
        if (!data || !display || !sectionValid) {
          message.warning('Tidak ada data untuk diekspor')
          return
        }
        try {
          exportLaporanNeracaLayer2Excel(data, {
            periode: display.periode,
            pembanding: display.pembanding,
            periodeLabel: periodLabel(display.periode),
            pembandingLabel: display.pembanding ? periodLabel(display.pembanding) : null,
          })
          message.success('Excel rincian neraca berhasil diunduh')
        } catch (err) {
          message.error(err instanceof Error ? err.message : 'Gagal export Excel')
        }
      },
    },
    {
      key: 'pdf',
      label: 'Export PDF',
      onClick: () => {
        if (!data || !display || !sectionValid) {
          message.warning('Tidak ada data untuk diekspor')
          return
        }
        try {
          exportLaporanNeracaLayer2Pdf(data, {
            periode: display.periode,
            pembanding: display.pembanding,
            periodeLabel: periodLabel(display.periode),
            pembandingLabel: display.pembanding ? periodLabel(display.pembanding) : null,
          })
          message.success('PDF rincian neraca berhasil diunduh')
        } catch (err) {
          message.error(err instanceof Error ? err.message : 'Gagal export PDF')
        }
      },
    },
  ]

  const columns = useMemo(
    () => (display ? buildColumns(display, colorFor) : []),
    [display, colorFor],
  )

  const tableRows: TableRow[] = useMemo(() => {
    if (!data) return []
    const rows = flattenTree(data.tree)
    if (sectionKey === 'modal' && data.labaTahunBerjalan != null) {
      rows.push({
        key: 'laba-tahun-berjalan',
        kode: '',
        uraian: 'Laba Tahun Berjalan',
        level: 0,
        depth: 0,
        saldo: data.labaTahunBerjalan,
        kind: 'synthetic',
      })
    }
    rows.push({
      key: 'total-section',
      kode: '',
      uraian: meta ? `TOTAL ${meta.title}` : 'TOTAL',
      level: 0,
      depth: 0,
      saldo:
        sectionKey === 'modal' && data.labaTahunBerjalan != null
          ? data.totalSaldo + data.labaTahunBerjalan
          : data.totalSaldo,
      kind: 'footer',
    })
    return rows
  }, [data, sectionKey, meta])

  return (
    <div className={shared.page}>
      <div className={shared.header}>
        <div>
          <Title level={3} className={shared.title}>
            Laporan Neraca — {meta?.label ?? sectionParam ?? '—'}
          </Title>
          <p className={shared.subtitle}>
            Rincian hierarki akun aktif (L2→L5) untuk seksi {meta?.label ?? '—'}. Saldo non-leaf
            adalah roll-up dari leaf aktif.
          </p>
        </div>
        <Space wrap>
          <Link to={backTo}>
            <Button>Kembali</Button>
          </Link>
          <Dropdown menu={{ items: exportMenu }} placement="bottomRight">
            <Button type="primary" disabled={!data || !display}>
              Export
            </Button>
          </Dropdown>
        </Space>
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
            sectionValid ? (
              <Space>
                <Button size="small" onClick={() => void load(sectionKey)}>
                  Coba lagi
                </Button>
                <Button size="small" onClick={() => navigate(backTo)}>
                  Kembali
                </Button>
              </Space>
            ) : (
              <Button size="small" onClick={() => navigate('/pelaporan/neraca')}>
                Kembali
              </Button>
            )
          }
        />
      ) : null}

      {sectionValid ? (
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
      ) : null}

      {display && data && meta ? (
        <div className={styles.sectionCard}>
          <div
            className={`${styles.sectionBar} ${styles.sectionBarStatic} ${meta.barClass}`}
            style={{ background: colorForRoot(meta.rootKode, 1) ?? undefined }}
          >
            <span>
              {meta.title}
              {data.rootKode ? ` · ${data.rootKode} ${data.rootNama}` : ''}
            </span>
          </div>
          <Table
            rowKey="key"
            size="small"
            pagination={false}
            columns={columns}
            dataSource={tableRows}
            rowClassName={(row) => {
              const parts: string[] = []
              if (row.kind === 'footer') parts.push(styles.footerRow)
              if (row.kind === 'synthetic') parts.push(styles.syntheticRow)
              if (row.kind === 'node' && row.depth === 0) parts.push(styles.l2Row)
              if (row.kind === 'node' && colorFor(row.kode, row.level)) {
                parts.push(styles.coaAccentRow)
              }
              return parts.join(' ')
            }}
            onRow={(row) => {
              if (row.kind !== 'node') return {}
              const accent = colorFor(row.kode, row.level)
              if (!accent) return {}
              return { style: { ['--coa-accent' as string]: accent } }
            }}
            locale={{ emptyText: 'Tidak ada akun aktif' }}
            scroll={{ x: true }}
          />
        </div>
      ) : loading ? (
        <div className={shared.loadingPlaceholder}>Memuat rincian neraca…</div>
      ) : null}
    </div>
  )
}
