import { useEffect, useMemo, useRef, useState } from 'react'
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
import { CabangFilterSelect } from '../../components/CabangFilterSelect'
import { useCabangFilter } from '../../hooks/useCabangFilter'
import { useCoaWarna } from '../../hooks/useCoaWarna'
import { formatRpParen as formatRpParenValue } from '../../utils/formatMoney'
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
  saldoPembanding: number | null
  kind: 'node' | 'synthetic' | 'footer'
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
      saldoPembanding: n.saldoPembanding,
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

export function LaporanNeracaDetailPage() {
  const { message } = App.useApp()
  const { section: sectionParam } = useParams<{ section: string }>()
  const [searchParams, setSearchParams] = useSearchParams()
  const navigate = useNavigate()
  const [form] = Form.useForm<FilterValues>()
  const cabangFilter = useCabangFilter()
  const { colorFor, colorForRoot } = useCoaWarna()
  const initialLoadDone = useRef(false)

  const sectionKey = (sectionParam ?? '').toLowerCase()
  const sectionValid = isNeracaSection(sectionKey)
  const meta = sectionValid ? SECTION_META[sectionKey] : null

  const [data, setData] = useState<LaporanNeracaLayer2 | null>(null)
  const [loading, setLoading] = useState(false)
  const [loadError, setLoadError] = useState<string | null>(null)
  const [display, setDisplay] = useState<DisplayFilters | null>(null)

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
    section: NeracaSection,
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
      const res = await getLaporanNeracaLayer2(section, {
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
      const msg = err instanceof Error ? err.message : 'Gagal memuat rincian neraca'
      setLoadError(msg)
      setData(null)
      message.error(msg)
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    initialLoadDone.current = false
  }, [sectionKey])

  useEffect(() => {
    if (!sectionValid) {
      setData(null)
      setLoadError('Seksi neraca tidak valid. Gunakan: aset, kewajiban, atau modal.')
      return
    }
    if (cabangFilter.loading || initialLoadDone.current) return
    if (cabangFilter.empty) {
      initialLoadDone.current = true
      return
    }
    if (!cabangFilter.cabang) return
    initialLoadDone.current = true
    const qPeriode = parseYmd(searchParams.get('periode'))
    const qPembanding = parseYmd(searchParams.get('pembanding'))
    void load(sectionKey, qPeriode, qPembanding, cabangFilter.cabang)
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [sectionKey, cabangFilter.loading, cabangFilter.cabang, cabangFilter.empty])

  const onTampilkan = (values: FilterValues) => {
    if (!sectionValid || cabangFilter.empty || !cabangFilter.cabang) return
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
    void load(sectionKey, periode, pembanding, cabangFilter.cabang)
  }

  const onReset = () => {
    if (!sectionValid || cabangFilter.empty || !data) return
    cabangFilter.resetCabang()
    const cab =
      cabangFilter.scope?.defaultCabang &&
      cabangFilter.options.some((o) => o.value === cabangFilter.scope?.defaultCabang)
        ? cabangFilter.scope.defaultCabang
        : cabangFilter.options.find((o) => o.value !== '000')?.value ??
          cabangFilter.options[0]?.value ??
          null
    if (!cab) return
    cabangFilter.setCabang(cab)
    form.setFieldsValue({ periode: dayjs(data.tanggalSistem), pembanding: null })
    void load(sectionKey, data.tanggalSistem, null, cab)
  }

  const backQs = useMemo(() => {
    const qs = new URLSearchParams()
    if (cabangFilter.cabang) qs.set('cabang', cabangFilter.cabang)
    if (display?.periode) qs.set('periode', display.periode)
    else {
      const p = parseYmd(searchParams.get('periode'))
      if (p) qs.set('periode', p)
    }
    const pembanding =
      display?.pembanding ?? parseYmd(searchParams.get('pembanding'))
    if (pembanding) qs.set('pembanding', pembanding)
    return qs
  }, [display, searchParams, cabangFilter.cabang])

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
        void (async () => {
          try {
            await exportLaporanNeracaLayer2Excel(data, {
              cabang: cabangFilter.cabang ?? '001',
              periode: display.periode,
              pembanding: display.pembanding,
              periodeLabel: periodLabel(display.periode),
              pembandingLabel: display.pembanding ? periodLabel(display.pembanding) : null,
            })
            message.success('Excel rincian neraca berhasil diunduh')
          } catch (err) {
            message.error(err instanceof Error ? err.message : 'Gagal export Excel')
          }
        })()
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
        void (async () => {
          try {
            await exportLaporanNeracaLayer2Pdf(data, {
              cabang: cabangFilter.cabang ?? '001',
              periode: display.periode,
              pembanding: display.pembanding,
              periodeLabel: periodLabel(display.periode),
              pembandingLabel: display.pembanding ? periodLabel(display.pembanding) : null,
            })
            message.success('PDF rincian neraca berhasil diunduh')
          } catch (err) {
            message.error(err instanceof Error ? err.message : 'Gagal export PDF')
          }
        })()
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
        saldoPembanding: data.labaTahunBerjalanPembanding,
        kind: 'synthetic',
      })
    }
    const totalSaldo =
      sectionKey === 'modal' && data.labaTahunBerjalan != null
        ? data.totalSaldo + data.labaTahunBerjalan
        : data.totalSaldo
    const totalSaldoPembanding =
      data.totalSaldoPembanding == null
        ? null
        : sectionKey === 'modal' && data.labaTahunBerjalanPembanding != null
          ? data.totalSaldoPembanding + data.labaTahunBerjalanPembanding
          : data.totalSaldoPembanding
    rows.push({
      key: 'total-section',
      kode: '',
      uraian: meta ? `TOTAL ${meta.title}` : 'TOTAL',
      level: 0,
      depth: 0,
      saldo: totalSaldo,
      saldoPembanding: totalSaldoPembanding,
      kind: 'footer',
    })
    return rows
  }, [data, sectionKey, meta])

  const disabledDate = (current: Dayjs) => {
    if (!data?.tanggalSistem) return false
    return current.isAfter(dayjs(data.tanggalSistem), 'day')
  }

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
            <Button type="primary" disabled={!data || !display || cabangFilter.empty}>
              Export
            </Button>
          </Dropdown>
        </Space>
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
            sectionValid ? (
              <Space>
                <Button
                  size="small"
                  onClick={() =>
                    void load(
                      sectionKey,
                      display?.periode ?? parseYmd(searchParams.get('periode')),
                      display?.pembanding,
                      cabangFilter.cabang,
                    )
                  }
                >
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

      {sectionValid && !cabangFilter.empty ? (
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

      {display && data && meta && !cabangFilter.empty ? (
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
