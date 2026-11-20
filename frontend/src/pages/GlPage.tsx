import { useEffect, useMemo, useState } from 'react'
import {
  Alert,
  App,
  Button,
  DatePicker,
  Dropdown,
  Select,
  Space,
  Table,
  Tag,
  Typography,
} from 'antd'
import type { ColumnsType } from 'antd/es/table'
import type { MenuProps } from 'antd'
import dayjs, { type Dayjs } from 'dayjs'
import { useSearchParams } from 'react-router-dom'
import {
  getBukuBesar,
  getTanggalSistem,
  listGl,
  type BukuBesarItem,
  type BukuBesarResponse,
  type GlRow,
} from '../api/pembukuan'
import { CabangFilterSelect } from '../components/CabangFilterSelect'
import { renderClampedText } from '../components/table/ClampedText'
import { useCabangFilter } from '../hooks/useCabangFilter'
import journalDenseStyles from '../components/table/journalDenseTable.module.css'
import { useLaporanColumnPrefs } from '../hooks/useLaporanColumnPrefs'
import type { ResolvedReportColumn } from '../reportColumns'
import {
  exportLaporanBukuBesarExcel,
  exportLaporanBukuBesarPdf,
  type BukuBesarExportMeta,
} from '../utils/laporanBukuBesarExport'
import { formatRp } from '../utils/formatMoney'

const { Title, Paragraph, Text } = Typography
const { RangePicker } = DatePicker

type TableRow = BukuBesarItem & { key: string }

const COLUMN_WIDTHS: Record<string, number> = {
  cabang: 72,
  tanggal: 96,
  waktu: 118,
  noTransaksi: 170,
  user: 110,
  otor: 110,
  keteranganSistem: 240,
  keteranganUser: 220,
  debet: 150,
  kredit: 150,
  saldo: 160,
}

const AMOUNT_KEYS = new Set(['debet', 'kredit', 'saldo'])

function formatDateId(iso: string | null | undefined) {
  if (!iso) return '—'
  const d = dayjs(iso)
  return d.isValid() ? d.format('DD/MM/YYYY') : '—'
}

/** HH:MM:SS:cs (centisecond 2 digit), Asia/Jakarta — selaras Jurnal/Mutasi. */
function formatWaktuMutasi(iso: string | null | undefined) {
  if (!iso) return '—'
  const dt = new Date(iso)
  if (Number.isNaN(dt.getTime())) return '—'
  const parts = new Intl.DateTimeFormat('en-GB', {
    timeZone: 'Asia/Jakarta',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
    hourCycle: 'h23',
  }).formatToParts(dt)
  const get = (type: Intl.DateTimeFormatPartTypes) =>
    parts.find((p) => p.type === type)?.value ?? '00'
  const cs = String(Math.floor(dt.getMilliseconds() / 10)).padStart(2, '0')
  return `${get('hour')}:${get('minute')}:${get('second')}:${cs}`
}

function natureHint(rootLabel: string | null | undefined): string {
  const root = (rootLabel ?? '').toUpperCase()
  if (root === 'ASET' || root === 'BEBAN') return 'Saldo = Debet − Kredit'
  if (root === 'KEWAJIBAN' || root === 'EKUITAS' || root === 'PENDAPATAN') {
    return 'Saldo = Kredit − Debet'
  }
  return 'Saldo mengikuti sifat akun'
}

function toTableRows(data: BukuBesarResponse | null): TableRow[] {
  if (!data?.items?.length) return []
  return data.items.map((item, index) => ({
    ...item,
    key:
      item.jenisBaris === 'SALDO_AWAL'
        ? 'saldo-awal'
        : `mutasi-${item.journalLineId ?? index}`,
  }))
}

function buildBukuBesarColumnMap(): Record<string, ColumnsType<TableRow>[number]> {
  return {
    cabang: {
      title: 'Cabang',
      key: 'cabang',
      dataIndex: 'kodeCabang',
      width: COLUMN_WIDTHS.cabang,
      render: (v: string | null | undefined, r) =>
        r.jenisBaris === 'SALDO_AWAL' ? '—' : v?.trim() || '—',
    },
    tanggal: {
      title: 'Tanggal',
      key: 'tanggal',
      dataIndex: 'tanggal',
      width: COLUMN_WIDTHS.tanggal,
      render: (v: string | null, r) =>
        r.jenisBaris === 'SALDO_AWAL' ? '—' : formatDateId(v),
    },
    waktu: {
      title: 'Waktu',
      key: 'waktu',
      dataIndex: 'createdAt',
      width: COLUMN_WIDTHS.waktu,
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: string | null, r) =>
        r.jenisBaris === 'SALDO_AWAL' ? '—' : formatWaktuMutasi(v),
    },
    noTransaksi: {
      title: 'No. Transaksi',
      key: 'noTransaksi',
      dataIndex: 'noBukti',
      width: COLUMN_WIDTHS.noTransaksi,
      ellipsis: { showTitle: false },
      render: (v: string | null, r) =>
        r.jenisBaris === 'SALDO_AWAL' ? '—' : renderClampedText(v?.trim() || '—'),
    },
    user: {
      title: 'User',
      key: 'user',
      dataIndex: 'createdByUsername',
      width: COLUMN_WIDTHS.user,
      ellipsis: { showTitle: false },
      render: (v: string | null, r) =>
        r.jenisBaris === 'SALDO_AWAL' ? '—' : renderClampedText(v?.trim() || 'SISTEM'),
    },
    otor: {
      title: 'Otor',
      key: 'otor',
      dataIndex: 'authorizedByUsername',
      width: COLUMN_WIDTHS.otor,
      ellipsis: { showTitle: false },
      render: (v: string | null, r) =>
        r.jenisBaris === 'SALDO_AWAL' ? '—' : renderClampedText(v?.trim() || '-'),
    },
    keteranganSistem: {
      title: 'Keterangan Sistem',
      key: 'keteranganSistem',
      dataIndex: 'keteranganSistem',
      width: COLUMN_WIDTHS.keteranganSistem,
      ellipsis: { showTitle: false },
      render: (v: string | null, r) =>
        renderClampedText(
          r.jenisBaris === 'SALDO_AWAL' ? 'Saldo Awal' : v?.trim() || '—',
        ),
    },
    keteranganUser: {
      title: 'Keterangan User',
      key: 'keteranganUser',
      dataIndex: 'keteranganUser',
      width: COLUMN_WIDTHS.keteranganUser,
      ellipsis: { showTitle: false },
      render: (v: string | null, r) =>
        r.jenisBaris === 'SALDO_AWAL' ? '—' : renderClampedText(v),
    },
    debet: {
      title: 'Debet',
      key: 'debet',
      dataIndex: 'debet',
      width: COLUMN_WIDTHS.debet,
      align: 'right',
      className: journalDenseStyles.headerDebet,
      onHeaderCell: () => ({ className: journalDenseStyles.headerDebet }),
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: number | null, r) => {
        if (r.jenisBaris === 'SALDO_AWAL' || v == null) return '—'
        return (
          <span className={`${journalDenseStyles.amountCell} ${journalDenseStyles.debetAmount}`}>
            {formatRp(v)}
          </span>
        )
      },
    },
    kredit: {
      title: 'Kredit',
      key: 'kredit',
      dataIndex: 'kredit',
      width: COLUMN_WIDTHS.kredit,
      align: 'right',
      className: journalDenseStyles.headerKredit,
      onHeaderCell: () => ({ className: journalDenseStyles.headerKredit }),
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: number | null, r) => {
        if (r.jenisBaris === 'SALDO_AWAL' || v == null) return '—'
        return (
          <span
            className={`${journalDenseStyles.amountCell} ${journalDenseStyles.kreditAmount}`}
          >
            {formatRp(v)}
          </span>
        )
      },
    },
    saldo: {
      title: 'Saldo',
      key: 'saldo',
      dataIndex: 'saldoRunning',
      width: COLUMN_WIDTHS.saldo,
      align: 'right',
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: number) => (
        <span className={journalDenseStyles.amountCell}>{formatRp(v)}</span>
      ),
    },
  }
}

function columnsFromPrefs(
  defs: ResolvedReportColumn[],
  showKolomCabang: boolean,
): ColumnsType<TableRow> {
  const map = buildBukuBesarColumnMap()
  const fromPrefs = defs
    .map((d) => {
      const col = map[d.key]
      if (!col) return null
      return { ...col, title: d.label }
    })
    .filter(Boolean) as ColumnsType<TableRow>
  if (showKolomCabang && map.cabang) {
    return [map.cabang, ...fromPrefs]
  }
  return fromPrefs
}

export function GlPage() {
  const { message } = App.useApp()
  const [searchParams, setSearchParams] = useSearchParams()
  const cabangFilter = useCabangFilter()
  const {
    tableColumns: prefCols,
    reload: reloadPrefs,
    resolveExport,
  } = useLaporanColumnPrefs('BUKU_BESAR')
  const [leafOptions, setLeafOptions] = useState<GlRow[]>([])
  const [coaId, setCoaId] = useState<number | null>(null)
  const [range, setRange] = useState<[Dayjs, Dayjs] | null>(null)
  const [tanggalSistem, setTanggalSistem] = useState<string | null>(null)
  const [data, setData] = useState<BukuBesarResponse | null>(null)
  const [loadingLeaves, setLoadingLeaves] = useState(false)
  const [loading, setLoading] = useState(false)
  const [ready, setReady] = useState(false)

  const syncFilterUrl = (
    from: string,
    to: string,
    coa: number | null,
    cabang: string | null,
  ) => {
    setSearchParams(
      (prev) => {
        const p = new URLSearchParams(prev)
        p.set('from', from)
        p.set('to', to)
        if (cabang) p.set('cabang', cabang)
        if (coa != null) p.set('coa', String(coa))
        else p.delete('coa')
        return p
      },
      { replace: true },
    )
  }

  useEffect(() => {
    if (cabangFilter.loading) return
    let cancelled = false
    const init = async () => {
      setLoadingLeaves(true)
      try {
        const [leaves, st] = await Promise.all([listGl(), getTanggalSistem()])
        if (cancelled) return
        setLeafOptions(leaves)
        setTanggalSistem(st.tanggalSistem)

        const coaQ = searchParams.get('coa')
        if (coaQ && /^\d+$/.test(coaQ)) {
          const id = Number(coaQ)
          if (leaves.some((l) => l.coaId === id)) {
            setCoaId(id)
          }
        }

        const fromQ = searchParams.get('from')
        const toQ = searchParams.get('to')
        if (fromQ && toQ && dayjs(fromQ).isValid() && dayjs(toQ).isValid()) {
          setRange([dayjs(fromQ), dayjs(toQ)])
        } else {
          const d = dayjs(st.tanggalSistem)
          setRange([d, d])
        }
      } catch (err) {
        if (!cancelled) {
          message.error(
            err instanceof Error ? err.message : 'Gagal memuat data awal Buku Besar',
          )
        }
      } finally {
        if (!cancelled) {
          setLoadingLeaves(false)
          setReady(true)
        }
      }
    }
    void init()
    return () => {
      cancelled = true
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [cabangFilter.loading])

  const load = async () => {
    if (cabangFilter.empty) {
      setData(null)
      return
    }
    if (!cabangFilter.cabang) return
    if (coaId == null) {
      message.warning('Pilih akun COA leaf terlebih dahulu.')
      return
    }
    let fromTo = range
    if (!fromTo?.[0] || !fromTo?.[1]) {
      try {
        const st = await getTanggalSistem()
        const d = dayjs(st.tanggalSistem)
        fromTo = [d, d]
        setRange(fromTo)
        setTanggalSistem(st.tanggalSistem)
      } catch (err) {
        message.error(
          err instanceof Error ? err.message : 'Gagal memuat tanggal sistem',
        )
        return
      }
    }
    const from = fromTo[0].format('YYYY-MM-DD')
    const to = fromTo[1].format('YYYY-MM-DD')
    if (from > to) {
      message.error('Tanggal dari tidak boleh setelah tanggal sampai.')
      return
    }

    syncFilterUrl(from, to, coaId, cabangFilter.cabang)

    setLoading(true)
    try {
      const res = await getBukuBesar(coaId, from, to, cabangFilter.cabang)
      setData(res)
      setTanggalSistem(res.tanggalSistem)
    } catch (err) {
      setData(null)
      message.error(err instanceof Error ? err.message : 'Gagal memuat Buku Besar')
    } finally {
      setLoading(false)
    }
  }

  const rows = useMemo(() => toTableRows(data), [data])

  const selectOptions = useMemo(
    () =>
      leafOptions.map((r) => ({
        value: r.coaId,
        label: `${r.kode} — ${r.nama}`,
        kode: r.kode,
        nama: r.nama,
        rootLabel: r.rootLabel,
      })),
    [leafOptions],
  )

  const columns: ColumnsType<TableRow> = useMemo(
    () => columnsFromPrefs(prefCols, cabangFilter.showKolomCabang),
    [prefCols, cabangFilter.showKolomCabang],
  )

  const scrollX = useMemo(
    () =>
      Math.max(
        800,
        prefCols.reduce((sum, c) => sum + (COLUMN_WIDTHS[c.key] ?? 140), 0) +
          (cabangFilter.showKolomCabang ? COLUMN_WIDTHS.cabang : 0),
      ),
    [prefCols, cabangFilter.showKolomCabang],
  )

  const exportMeta = (): BukuBesarExportMeta => ({
    cabang: cabangFilter.cabang ?? '001',
  })

  const onReset = async () => {
    cabangFilter.resetCabang()
    setCoaId(null)
    setData(null)
    try {
      const st = await getTanggalSistem()
      const today = dayjs(st.tanggalSistem)
      const next: [Dayjs, Dayjs] = [today, today]
      setRange(next)
      setTanggalSistem(st.tanggalSistem)
      const cab =
        cabangFilter.scope?.defaultCabang &&
        cabangFilter.options.some((o) => o.value === cabangFilter.scope?.defaultCabang)
          ? cabangFilter.scope.defaultCabang
          : cabangFilter.options.find((o) => o.value !== '000')?.value ??
            cabangFilter.options[0]?.value ??
            null
      if (cab) {
        cabangFilter.setCabang(cab)
        const from = today.format('YYYY-MM-DD')
        syncFilterUrl(from, from, null, cab)
      }
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal reset filter')
    }
  }

  const exportMenu: MenuProps['items'] = [
    {
      key: 'excel',
      label: 'Export Excel',
      disabled: !data,
      onClick: async () => {
        if (!data) {
          message.warning('Muat Buku Besar terlebih dahulu sebelum mengekspor.')
          return
        }
        try {
          const latest = await reloadPrefs()
          await exportLaporanBukuBesarExcel(data, exportMeta(), resolveExport(latest))
          message.success('Excel Buku Besar berhasil diunduh')
        } catch (err) {
          message.error(err instanceof Error ? err.message : 'Gagal export Excel')
        }
      },
    },
    {
      key: 'pdf',
      label: 'Export PDF',
      disabled: !data,
      onClick: async () => {
        if (!data) {
          message.warning('Muat Buku Besar terlebih dahulu sebelum mengekspor.')
          return
        }
        try {
          const latest = await reloadPrefs()
          await exportLaporanBukuBesarPdf(data, exportMeta(), resolveExport(latest))
          message.success('PDF Buku Besar berhasil diunduh')
        } catch (err) {
          message.error(err instanceof Error ? err.message : 'Gagal export PDF')
        }
      },
    },
  ]

  return (
    <div>
      <div
        style={{
          display: 'flex',
          justifyContent: 'space-between',
          alignItems: 'flex-start',
          gap: 16,
          flexWrap: 'wrap',
          marginBottom: 8,
        }}
      >
        <div>
          <Title level={3} style={{ marginTop: 0, marginBottom: 8 }}>
            Laporan Buku Besar
          </Title>
          <Paragraph type="secondary" style={{ marginBottom: 0, maxWidth: 640 }}>
            Pilih akun leaf dan periode untuk melihat mutasi + saldo awal/akhir.
          </Paragraph>
        </div>
        <Dropdown
          menu={{ items: exportMenu }}
          placement="bottomRight"
          disabled={!data || cabangFilter.empty}
        >
          <Button type="primary" disabled={!data || cabangFilter.empty}>
            Export
          </Button>
        </Dropdown>
      </div>

      {cabangFilter.empty ? (
        <Alert
          type="warning"
          showIcon
          style={{ marginBottom: 16, maxWidth: 720 }}
          message={cabangFilter.emptyMessage}
        />
      ) : (
        <Space wrap style={{ marginBottom: 16 }} size="middle">
          <CabangFilterSelect
            value={cabangFilter.cabang}
            options={cabangFilter.options}
            loading={cabangFilter.loading}
            onChange={(kode) => {
              cabangFilter.setCabang(kode)
              setData(null)
            }}
          />
          <Select
            style={{ minWidth: 320, maxWidth: 480, width: '100%' }}
            placeholder="Pilih COA leaf"
            showSearch
            optionFilterProp="label"
            loading={loadingLeaves || !ready}
            value={coaId}
            onChange={(v) => {
              setCoaId(v ?? null)
              setData(null)
            }}
            options={selectOptions}
            allowClear
          />
          <RangePicker
            value={range}
            onChange={(v) => {
              if (v?.[0] && v?.[1]) setRange([v[0], v[1]])
            }}
            format="DD/MM/YYYY"
            allowClear={false}
          />
          <Button type="primary" loading={loading} onClick={() => void load()}>
            Muat
          </Button>
          <Button onClick={() => void onReset()}>Reset</Button>
        </Space>
      )}

      {data ? (
        <Paragraph style={{ marginBottom: 12 }}>
          <Text strong>
            {data.kode} — {data.nama}
          </Text>
          {' · '}
          <Tag>{data.rootLabel}</Tag>
          <Text type="secondary">{natureHint(data.rootLabel)}</Text>
          <br />
          <Text type="secondary">
            Periode {formatDateId(data.from)} – {formatDateId(data.to)}
            {tanggalSistem
              ? ` · Tanggal sistem ${formatDateId(tanggalSistem)}`
              : null}
          </Text>
        </Paragraph>
      ) : null}

      <div className={`${journalDenseStyles.root} ${journalDenseStyles.clampCells}`}>
        <Table
          rowKey="key"
          loading={loading || cabangFilter.loading || !ready}
          dataSource={cabangFilter.empty ? [] : rows}
          size="small"
          pagination={false}
          scroll={{ x: scrollX }}
          columns={columns}
          locale={{
            emptyText: data
              ? 'Tidak ada baris'
              : 'Pilih COA leaf dan periode, lalu klik Muat.',
          }}
          summary={() => {
            if (!data || prefCols.length === 0) return null
            let labelPlaced = false
            return (
              <Table.Summary fixed>
                <Table.Summary.Row>
                  {prefCols.map((col, index) => {
                    if (col.key === 'debet') {
                      return (
                        <Table.Summary.Cell key={col.key} index={index} align="right">
                          <span
                            className={`${journalDenseStyles.amountCell} ${journalDenseStyles.debetAmount}`}
                          >
                            <Text strong>{formatRp(data.totalDebet)}</Text>
                          </span>
                        </Table.Summary.Cell>
                      )
                    }
                    if (col.key === 'kredit') {
                      return (
                        <Table.Summary.Cell key={col.key} index={index} align="right">
                          <span
                            className={`${journalDenseStyles.amountCell} ${journalDenseStyles.kreditAmount}`}
                          >
                            <Text strong>{formatRp(data.totalKredit)}</Text>
                          </span>
                        </Table.Summary.Cell>
                      )
                    }
                    if (col.key === 'saldo') {
                      return (
                        <Table.Summary.Cell key={col.key} index={index} align="right">
                          <span className={journalDenseStyles.amountCell}>
                            <Text strong>{formatRp(data.saldoAkhir)}</Text>
                          </span>
                        </Table.Summary.Cell>
                      )
                    }
                    if (!labelPlaced && !AMOUNT_KEYS.has(col.key)) {
                      labelPlaced = true
                      return (
                        <Table.Summary.Cell key={col.key} index={index}>
                          <Text strong>Saldo Akhir</Text>
                        </Table.Summary.Cell>
                      )
                    }
                    return <Table.Summary.Cell key={col.key} index={index} />
                  })}
                </Table.Summary.Row>
              </Table.Summary>
            )
          }}
        />
      </div>
    </div>
  )
}
