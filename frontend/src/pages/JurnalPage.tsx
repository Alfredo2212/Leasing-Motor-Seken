import { useEffect, useMemo, useState } from 'react'
import { Alert, App, Button, DatePicker, Dropdown, Space, Table, Typography } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import type { MenuProps } from 'antd'
import dayjs, { type Dayjs } from 'dayjs'
import { useSearchParams } from 'react-router-dom'
import {
  getTanggalSistem,
  listJurnal,
  type JournalEntry,
  type JournalLineRow,
} from '../api/pembukuan'
import { CabangFilterSelect } from '../components/CabangFilterSelect'
import { renderClampedText } from '../components/table/ClampedText'
import journalDenseStyles from '../components/table/journalDenseTable.module.css'
import { useCabangFilter } from '../hooks/useCabangFilter'
import { useCoaWarna } from '../hooks/useCoaWarna'
import { useLaporanColumnPrefs } from '../hooks/useLaporanColumnPrefs'
import type { ResolvedReportColumn } from '../reportColumns'
import {
  exportLaporanJurnalExcel,
  exportLaporanJurnalPdf,
} from '../utils/laporanJurnalExport'
import { formatRp } from '../utils/formatMoney'

const { Title, Paragraph, Text } = Typography
const { RangePicker } = DatePicker

const COLUMN_WIDTHS: Record<string, number> = {
  cabang: 72,
  noTransaksi: 170,
  tanggal: 96,
  waktu: 118,
  user: 110,
  otor: 110,
  coa: 220,
  debet: 150,
  kredit: 150,
  keteranganSistem: 260,
  keteranganUser: 240,
}

function formatDateId(iso: string | null | undefined) {
  if (!iso) return '—'
  const d = dayjs(iso)
  return d.isValid() ? d.format('DD/MM/YYYY') : '—'
}

/** HH:MM:SS:cs (centisecond 2 digit), Asia/Jakarta — selaras mutasi nasabah. */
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

function flattenJurnal(entries: JournalEntry[]): JournalLineRow[] {
  const rows: JournalLineRow[] = []
  for (const e of entries) {
    const kode = (e.kodeTransaksi ?? '').trim() || '—'
    const user = (e.createdByUsername ?? '').trim() || 'SISTEM'
    const otor =
      user === 'SISTEM' ? '-' : (e.authorizedByUsername ?? '').trim() || '-'
    const lines = [...(e.lines ?? [])].sort((a, b) => a.lineNo - b.lineNo)
    for (const ln of lines) {
      const isDebet = ln.side === 'D'
      rows.push({
        key: `${e.id}-${ln.lineNo}`,
        entryId: e.id,
        kodeTransaksi: kode,
        businessDate: e.businessDate,
        createdAt: e.createdAt,
        user,
        otor,
        coaKode: ln.coaKode,
        coaNama: ln.coaNama,
        side: ln.side,
        debet: isDebet ? ln.nominal : null,
        kredit: isDebet ? null : ln.nominal,
        keteranganSistem: ln.keteranganSistem,
        keteranganUser: ln.keteranganUser,
        kodeCabang: ln.kodeCabang ?? null,
      })
    }
  }
  return rows
}

function buildJurnalColumnMap(
  colorFor: (kode: string, level: number) => string | undefined,
): Record<string, ColumnsType<JournalLineRow>[number]> {
  return {
    cabang: {
      title: 'Cabang',
      key: 'cabang',
      dataIndex: 'kodeCabang',
      width: 72,
      render: (v: string | null | undefined) => v?.trim() || '—',
    },
    noTransaksi: {
      title: 'No. Transaksi',
      key: 'noTransaksi',
      dataIndex: 'kodeTransaksi',
      width: 170,
      ellipsis: { showTitle: false },
      render: (v: string) => renderClampedText(v),
    },
    tanggal: {
      title: 'Tanggal',
      key: 'tanggal',
      dataIndex: 'businessDate',
      width: 96,
      render: (v: string) => formatDateId(v),
    },
    waktu: {
      title: 'Waktu',
      key: 'waktu',
      dataIndex: 'createdAt',
      width: 118,
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: string) => formatWaktuMutasi(v),
    },
    user: {
      title: 'User',
      key: 'user',
      dataIndex: 'user',
      width: 110,
      ellipsis: { showTitle: false },
      render: (v: string) => renderClampedText(v),
    },
    otor: {
      title: 'Otor',
      key: 'otor',
      dataIndex: 'otor',
      width: 110,
      ellipsis: { showTitle: false },
      render: (v: string) => renderClampedText(v),
    },
    coa: {
      title: 'COA',
      key: 'coa',
      width: 220,
      ellipsis: { showTitle: false },
      render: (_: unknown, r: JournalLineRow) =>
        renderClampedText(
          r.coaKode || r.coaNama ? `${r.coaKode ?? '—'} — ${r.coaNama ?? ''}` : '—',
        ),
    },
    debet: {
      title: 'Debet',
      key: 'debet',
      dataIndex: 'debet',
      width: 150,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: number | null) => (v == null ? '—' : formatRp(v)),
    },
    kredit: {
      title: 'Kredit',
      key: 'kredit',
      dataIndex: 'kredit',
      width: 150,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: number | null) => (v == null ? '—' : formatRp(v)),
    },
    keteranganSistem: {
      title: 'Keterangan Sistem',
      key: 'keteranganSistem',
      dataIndex: 'keteranganSistem',
      width: 260,
      ellipsis: { showTitle: false },
      render: (v: string | null) => renderClampedText(v),
    },
    keteranganUser: {
      title: 'Keterangan User',
      key: 'keteranganUser',
      dataIndex: 'keteranganUser',
      width: 240,
      ellipsis: { showTitle: false },
      render: (v: string | null) => renderClampedText(v),
    },
  }
}

function columnsFromPrefs(
  defs: ResolvedReportColumn[],
  colorFor: (kode: string, level: number) => string | undefined,
  showKolomCabang: boolean,
): ColumnsType<JournalLineRow> {
  const map = buildJurnalColumnMap(colorFor)
  const fromPrefs = defs
    .map((d) => {
      const col = map[d.key]
      if (!col) return null
      return { ...col, title: d.label }
    })
    .filter(Boolean) as ColumnsType<JournalLineRow>
  if (showKolomCabang && map.cabang) {
    return [map.cabang, ...fromPrefs]
  }
  return fromPrefs
}

export function JurnalPage() {
  const { message } = App.useApp()
  const { colorFor } = useCoaWarna()
  const [searchParams, setSearchParams] = useSearchParams()
  const cabangFilter = useCabangFilter()
  const {
    tableColumns: prefCols,
    reload: reloadPrefs,
    resolveExport,
  } = useLaporanColumnPrefs('JURNAL')
  const [rows, setRows] = useState<JournalLineRow[]>([])
  const [loading, setLoading] = useState(false)
  const [range, setRange] = useState<[Dayjs, Dayjs] | null>(null)
  const [ready, setReady] = useState(false)

  const syncRangeUrl = (from: string, to: string, cabang: string | null) => {
    setSearchParams(
      (prev) => {
        const p = new URLSearchParams(prev)
        p.set('from', from)
        p.set('to', to)
        if (cabang) p.set('cabang', cabang)
        return p
      },
      { replace: true },
    )
  }

  const load = async (r: [Dayjs, Dayjs] | null, cabang: string | null) => {
    if (cabangFilter.empty) {
      setRows([])
      return
    }
    if (!cabang) return
    setLoading(true)
    try {
      let fromTo = r
      if (!fromTo) {
        const st = await getTanggalSistem()
        const today = dayjs(st.tanggalSistem)
        fromTo = [today, today]
        setRange(fromTo)
      }
      const from = fromTo[0].format('YYYY-MM-DD')
      const to = fromTo[1].format('YYYY-MM-DD')
      if (from > to) {
        message.error('Tanggal dari tidak boleh setelah tanggal sampai.')
        return
      }
      syncRangeUrl(from, to, cabang)
      const entries = await listJurnal(from, to, cabang)
      setRows(flattenJurnal(entries))
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat jurnal')
    } finally {
      setLoading(false)
    }
  }

  // Init range dari URL / tanggal sistem setelah scope cabang siap
  useEffect(() => {
    if (cabangFilter.loading) return
    let cancelled = false
    const init = async () => {
      const fromQ = searchParams.get('from')
      const toQ = searchParams.get('to')
      if (fromQ && toQ && dayjs(fromQ).isValid() && dayjs(toQ).isValid()) {
        if (!cancelled) setRange([dayjs(fromQ), dayjs(toQ)])
      } else {
        try {
          const st = await getTanggalSistem()
          const today = dayjs(st.tanggalSistem)
          if (!cancelled) setRange([today, today])
        } catch {
          const today = dayjs()
          if (!cancelled) setRange([today, today])
        }
      }
      if (!cancelled) setReady(true)
    }
    void init()
    return () => {
      cancelled = true
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [cabangFilter.loading])

  useEffect(() => {
    if (!ready || cabangFilter.loading) return
    if (cabangFilter.empty) {
      setRows([])
      return
    }
    if (cabangFilter.cabang && range) {
      void load(range, cabangFilter.cabang)
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [ready, cabangFilter.loading, cabangFilter.cabang, cabangFilter.empty])

  const columns: ColumnsType<JournalLineRow> = useMemo(
    () => columnsFromPrefs(prefCols, colorFor, cabangFilter.showKolomCabang),
    [prefCols, colorFor, cabangFilter.showKolomCabang],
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

  const exportMeta = () => {
    const from = range?.[0]?.format('YYYY-MM-DD') ?? dayjs().format('YYYY-MM-DD')
    const to = range?.[1]?.format('YYYY-MM-DD') ?? from
    return { from, to, cabang: cabangFilter.cabang ?? '001' }
  }

  const onReset = async () => {
    cabangFilter.resetCabang()
    try {
      const st = await getTanggalSistem()
      const today = dayjs(st.tanggalSistem)
      const next: [Dayjs, Dayjs] = [today, today]
      setRange(next)
      const cab =
        cabangFilter.scope?.defaultCabang &&
        cabangFilter.options.some((o) => o.value === cabangFilter.scope?.defaultCabang)
          ? cabangFilter.scope.defaultCabang
          : cabangFilter.options.find((o) => o.value !== '000')?.value ??
            cabangFilter.options[0]?.value ??
            null
      if (cab) {
        cabangFilter.setCabang(cab)
        await load(next, cab)
      }
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal reset filter')
    }
  }

  const exportMenu: MenuProps['items'] = [
    {
      key: 'excel',
      label: 'Export Excel',
      onClick: async () => {
        try {
          const latest = await reloadPrefs()
          await exportLaporanJurnalExcel(rows, exportMeta(), resolveExport(latest))
          message.success('Excel Jurnal berhasil diunduh')
        } catch (err) {
          message.error(err instanceof Error ? err.message : 'Gagal export Excel')
        }
      },
    },
    {
      key: 'pdf',
      label: 'Export PDF',
      onClick: async () => {
        try {
          const latest = await reloadPrefs()
          await exportLaporanJurnalPdf(rows, exportMeta(), resolveExport(latest))
          message.success('PDF Jurnal berhasil diunduh')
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
            Laporan Jurnal
          </Title>
          <Paragraph type="secondary" style={{ marginBottom: 0, maxWidth: 640 }}>
            Daftar jurnal <Text strong>AUTO</Text> (tidak ada input manual). Filter default = tanggal
            sistem (dari–sampai hari yang sama). Urut terbaru di atas.
          </Paragraph>
        </div>
        <Dropdown menu={{ items: exportMenu }} placement="bottomRight">
          <Button type="primary" disabled={cabangFilter.empty}>
            Export
          </Button>
        </Dropdown>
      </div>

      <Alert
        type="info"
        showIcon
        style={{ marginBottom: 16, maxWidth: 720 }}
        message="Jurnal dibuat otomatis dari mapping Master Transaksi / Master Kredit + nominal transaksi."
      />

      {cabangFilter.empty ? (
        <Alert
          type="warning"
          showIcon
          style={{ marginBottom: 16, maxWidth: 720 }}
          message={cabangFilter.emptyMessage}
        />
      ) : (
        <Space wrap style={{ marginBottom: 16 }}>
          <CabangFilterSelect
            value={cabangFilter.cabang}
            options={cabangFilter.options}
            loading={cabangFilter.loading}
            onChange={(kode) => {
              cabangFilter.setCabang(kode)
            }}
          />
          <RangePicker
            value={range}
            onChange={(v) => {
              if (v?.[0] && v?.[1]) setRange([v[0], v[1]])
            }}
            format="DD/MM/YYYY"
            allowClear={false}
          />
          <Button
            type="primary"
            loading={loading}
            onClick={() => void load(range, cabangFilter.cabang)}
          >
            Muat
          </Button>
          <Button onClick={() => void onReset()}>Reset</Button>
        </Space>
      )}

      <div className={`${journalDenseStyles.root} ${journalDenseStyles.clampCells}`}>
        <Table
          rowKey="key"
          loading={loading || cabangFilter.loading}
          dataSource={cabangFilter.empty ? [] : rows}
          size="small"
          pagination={{ pageSize: 50, showSizeChanger: true }}
          scroll={{ x: scrollX }}
          columns={columns}
          onRow={(r) => {
            const accent = r.coaKode ? colorFor(r.coaKode, 5) : undefined
            if (!accent) return {}
            return {
              className: journalDenseStyles.coaAccentRow,
              style: { ['--coa-accent' as string]: accent },
            }
          }}
        />
      </div>
    </div>
  )
}
