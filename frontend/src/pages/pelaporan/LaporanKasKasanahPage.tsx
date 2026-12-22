import { useEffect, useMemo, useRef, useState } from 'react'
import {
  Alert,
  App,
  Button,
  DatePicker,
  Dropdown,
  Form,
  Space,
  Table,
  Tag,
  Typography,
} from 'antd'
import type { ColumnsType } from 'antd/es/table'
import type { MenuProps } from 'antd'
import dayjs, { type Dayjs } from 'dayjs'
import { getTanggalSistem } from '../../api/pembukuan'
import {
  listLaporanKasKasanah,
  type LaporanKasKasanahDenominasiItem,
  type LaporanKasKasanahListItem,
  type LaporanKasKasanahPosisiHarian,
} from '../../api/laporanKasKasanah'
import { CabangFilterSelect } from '../../components/CabangFilterSelect'
import { useCabangFilter } from '../../hooks/useCabangFilter'
import { useLaporanColumnPrefs } from '../../hooks/useLaporanColumnPrefs'
import type { ResolvedReportColumn } from '../../reportColumns'
import journalDenseStyles from '../../components/table/journalDenseTable.module.css'
import { formatRp } from '../../utils/formatMoney'
import {
  exportLaporanKasKasanahExcel,
  exportLaporanKasKasanahPdf,
} from '../../utils/laporanKasKasanahExport'
import styles from './NominatifKredit.module.css'

const { Title, Text } = Typography
const { RangePicker } = DatePicker

type FilterValues = {
  tanggalRange?: [Dayjs, Dayjs]
}

function formatDateId(iso: string | null | undefined) {
  if (!iso) return '—'
  const [y, m, d] = iso.split('-')
  if (!y || !m || !d) return iso
  return `${d}/${m}/${y}`
}

function formatDateTimeId(iso: string | null | undefined) {
  if (!iso) return '—'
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
}

function userDisplay(row: LaporanKasKasanahListItem) {
  const nama = row.userNama?.trim()
  const username = row.userUsername?.trim()
  if (nama && username) return `${nama} (${username})`
  return nama || username || (row.userId != null ? `#${row.userId}` : '—')
}

function statusTag(status: string) {
  if (status === 'POSTED') return <Tag color="success">POSTED</Tag>
  if (status === 'REVERSED') return <Tag color="volcano">REVERSED</Tag>
  return <Tag>{status}</Tag>
}

function sumberTag(sumber: string) {
  if (sumber === 'LIVE') return <Tag color="processing">LIVE</Tag>
  if (sumber === 'SNAPSHOT') return <Tag color="default">SNAPSHOT</Tag>
  if (sumber === 'MISSING') return <Tag color="warning">SNAPSHOT HILANG</Tag>
  return <Tag>{sumber}</Tag>
}

const COLUMN_WIDTHS: Record<string, number> = {
  cabang: 72,
  no: 48,
  waktu: 160,
  tanggal: 110,
  noTransaksi: 170,
  jenis: 160,
  user: 180,
  otor: 110,
  keterangan: 200,
  nominal: 150,
  status: 110,
}

function pecahanColumns(): ColumnsType<LaporanKasKasanahDenominasiItem> {
  return [
    {
      title: 'Pecahan',
      dataIndex: 'pecahan',
      width: 160,
      render: (v: number) => formatRp(v),
    },
    {
      title: 'Qty',
      dataIndex: 'qty',
      width: 100,
      align: 'right',
    },
    {
      title: 'Nilai',
      key: 'nilai',
      width: 160,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (_, row) => formatRp(row.pecahan * row.qty),
    },
  ]
}

function buildKasKasanahColumnMap(): Record<
  string,
  ColumnsType<LaporanKasKasanahListItem>[number]
> {
  return {
    cabang: {
      title: 'Cabang',
      key: 'cabang',
      dataIndex: 'kodeCabang',
      width: COLUMN_WIDTHS.cabang,
      fixed: 'left',
      render: (v: string | null | undefined) => v?.trim() || '—',
    },
    no: {
      title: 'No',
      key: 'no',
      width: COLUMN_WIDTHS.no,
      align: 'center',
      render: (_v, _r, i) => i + 1,
    },
    waktu: {
      title: 'Waktu',
      key: 'waktu',
      dataIndex: 'waktu',
      width: COLUMN_WIDTHS.waktu,
      render: (v: string) => formatDateTimeId(v),
    },
    tanggal: {
      title: 'Tanggal',
      key: 'tanggal',
      dataIndex: 'tanggalTransaksi',
      width: COLUMN_WIDTHS.tanggal,
      render: (v: string) => formatDateId(v),
    },
    noTransaksi: {
      title: 'No. Transaksi',
      key: 'noTransaksi',
      dataIndex: 'kodeTransaksi',
      width: COLUMN_WIDTHS.noTransaksi,
      render: (v: string | null) => v?.trim() || '—',
    },
    jenis: {
      title: 'Jenis',
      key: 'jenis',
      width: COLUMN_WIDTHS.jenis,
      render: (_, row) => (
        <Tag color="blue">
          {row.txnCode} — {row.jenisLabel || row.jenis}
        </Tag>
      ),
    },
    user: {
      title: 'User',
      key: 'user',
      width: COLUMN_WIDTHS.user,
      ellipsis: true,
      render: (_, row) => userDisplay(row),
    },
    otor: {
      title: 'Otor',
      key: 'otor',
      width: COLUMN_WIDTHS.otor,
      ellipsis: true,
      render: (_, row) => row.otorUsername?.trim() || '-',
    },
    keterangan: {
      title: 'Keterangan',
      key: 'keterangan',
      dataIndex: 'keterangan',
      ellipsis: true,
      render: (v: string | null) => v?.trim() || '—',
    },
    nominal: {
      title: 'Nominal',
      key: 'nominal',
      dataIndex: 'nominal',
      width: COLUMN_WIDTHS.nominal,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: number) => formatRp(v),
    },
    status: {
      title: 'Status',
      key: 'status',
      dataIndex: 'status',
      width: COLUMN_WIDTHS.status,
      align: 'center',
      render: (v: string) => statusTag(v),
    },
  }
}

function columnsFromPrefs(
  defs: ResolvedReportColumn[],
  showKolomCabang: boolean,
): ColumnsType<LaporanKasKasanahListItem> {
  const map = buildKasKasanahColumnMap()
  const fromPrefs = defs
    .map((d) => {
      const col = map[d.key]
      if (!col) return null
      return { ...col, title: d.label }
    })
    .filter(Boolean) as ColumnsType<LaporanKasKasanahListItem>
  if (showKolomCabang && map.cabang) {
    return [map.cabang, ...fromPrefs]
  }
  return fromPrefs
}

export function LaporanKasKasanahPage() {
  const { message } = App.useApp()
  const cabangFilter = useCabangFilter()
  const {
    tableColumns: prefCols,
    reload: reloadPrefs,
    resolveExport,
  } = useLaporanColumnPrefs('KAS_KASANAH')
  const initialLoadDone = useRef(false)
  const [form] = Form.useForm<FilterValues>()
  const [rows, setRows] = useState<LaporanKasKasanahListItem[]>([])
  const [posisiHarian, setPosisiHarian] = useState<LaporanKasKasanahPosisiHarian[]>([])
  const [tanggalSistem, setTanggalSistem] = useState<string | null>(null)
  const [loading, setLoading] = useState(false)
  const [bootstrapping, setBootstrapping] = useState(true)
  const [loadError, setLoadError] = useState<string | null>(null)

  const load = async (values?: FilterValues, cabang?: string | null) => {
    if (cabangFilter.empty) {
      setRows([])
      setPosisiHarian([])
      return
    }
    const activeCabang = cabang ?? cabangFilter.cabang
    if (!activeCabang) return
    setLoading(true)
    setLoadError(null)
    try {
      const v = values ?? form.getFieldsValue()
      let range = v.tanggalRange
      let tglSistem = tanggalSistem

      if (!range?.[0] || !range?.[1]) {
        const st = await getTanggalSistem()
        tglSistem = st.tanggalSistem
        const d = dayjs(st.tanggalSistem)
        range = [d, d]
        form.setFieldsValue({ tanggalRange: range })
        setTanggalSistem(st.tanggalSistem)
      }

      const data = await listLaporanKasKasanah({
        from: range[0].format('YYYY-MM-DD'),
        to: range[1].format('YYYY-MM-DD'),
        cabang: activeCabang,
      })
      setTanggalSistem(data.tanggalSistem || tglSistem)
      setRows(data.items)
      setPosisiHarian(data.posisiHarian ?? [])
    } catch (err) {
      const msg =
        err instanceof Error ? err.message : 'Gagal memuat Laporan Kas Kasanah'
      setLoadError(msg)
      setRows([])
      setPosisiHarian([])
      message.error(msg)
    } finally {
      setLoading(false)
    }
  }

  const resetFilters = async () => {
    cabangFilter.resetCabang()
    let tgl = tanggalSistem
    try {
      if (!tgl) {
        const st = await getTanggalSistem()
        tgl = st.tanggalSistem
        setTanggalSistem(tgl)
      }
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat tanggal sistem')
      return
    }
    const d = dayjs(tgl)
    const next: FilterValues = { tanggalRange: [d, d] }
    form.setFieldsValue(next)
    const def =
      cabangFilter.scope?.defaultCabang &&
      cabangFilter.options.some((o) => o.value === cabangFilter.scope?.defaultCabang)
        ? cabangFilter.scope.defaultCabang
        : cabangFilter.cabang
    void load(next, def)
  }

  useEffect(() => {
    void (async () => {
      setBootstrapping(true)
      try {
        const st = await getTanggalSistem()
        const d = dayjs(st.tanggalSistem)
        setTanggalSistem(st.tanggalSistem)
        form.setFieldsValue({ tanggalRange: [d, d] })
      } catch (err) {
        message.error(err instanceof Error ? err.message : 'Gagal memuat tanggal sistem')
      }
      setBootstrapping(false)
    })()
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  useEffect(() => {
    if (bootstrapping || cabangFilter.loading) return
    if (!initialLoadDone.current) {
      initialLoadDone.current = true
      if (!cabangFilter.empty && cabangFilter.cabang) {
        void load(undefined, cabangFilter.cabang)
      }
      return
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [bootstrapping, cabangFilter.loading])

  useEffect(() => {
    if (!initialLoadDone.current || bootstrapping || cabangFilter.loading) return
    if (cabangFilter.empty) {
      setRows([])
      setPosisiHarian([])
      return
    }
    if (cabangFilter.cabang) {
      void load(undefined, cabangFilter.cabang)
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [cabangFilter.cabang, cabangFilter.empty, cabangFilter.loading, bootstrapping])

  const buildExportMeta = () => {
    const v = form.getFieldsValue()
    const range = v.tanggalRange
    const from = range?.[0]?.format('YYYY-MM-DD') ?? tanggalSistem ?? ''
    const to = range?.[1]?.format('YYYY-MM-DD') ?? tanggalSistem ?? ''
    return {
      tanggalSistem: tanggalSistem ?? '',
      from,
      to,
      cabang: cabangFilter.cabang ?? '001',
    }
  }

  const exportMenu: MenuProps['items'] = [
    {
      key: 'excel',
      label: 'Export Excel',
      onClick: async () => {
        if (rows.length === 0 && posisiHarian.length === 0) {
          message.warning('Tidak ada data untuk diekspor')
          return
        }
        try {
          const latest = await reloadPrefs()
          await exportLaporanKasKasanahExcel(
            rows,
            posisiHarian,
            buildExportMeta(),
            resolveExport(latest),
          )
          message.success('Excel laporan kas kasanah berhasil diunduh')
        } catch (err) {
          message.error(err instanceof Error ? err.message : 'Gagal export Excel')
        }
      },
    },
    {
      key: 'pdf',
      label: 'Export PDF',
      onClick: async () => {
        if (rows.length === 0 && posisiHarian.length === 0) {
          message.warning('Tidak ada data untuk diekspor')
          return
        }
        try {
          const latest = await reloadPrefs()
          await exportLaporanKasKasanahPdf(
            rows,
            posisiHarian,
            buildExportMeta(),
            resolveExport(latest),
          )
          message.success('PDF laporan kas kasanah berhasil diunduh')
        } catch (err) {
          message.error(err instanceof Error ? err.message : 'Gagal export PDF')
        }
      },
    },
  ]

  const columns: ColumnsType<LaporanKasKasanahListItem> = useMemo(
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

  const expandedRowRender = (row: LaporanKasKasanahListItem) => (
    <Table
      size="small"
      pagination={false}
      rowKey={(r) => `${row.id}-${r.pecahan}`}
      columns={pecahanColumns()}
      dataSource={row.denominasi ?? []}
      locale={{ emptyText: 'Tidak ada pecahan pada transaksi ini.' }}
    />
  )

  return (
    <div>
      <div
        style={{
          display: 'flex',
          alignItems: 'flex-start',
          justifyContent: 'space-between',
          gap: 16,
          flexWrap: 'wrap',
        }}
      >
        <div>
          <Title level={3} style={{ marginTop: 0 }}>
            Laporan Kas Kasanah
          </Title>
          <Text type="secondary">
            Transaksi Kas Kasanah dan posisi denominasi vault per tanggal. Scope mengikuti Master
            Laporan (TERBATAS). Tanggal sistem memakai stok live; hari yang sudah EOD memakai
            snapshot.
          </Text>
        </div>
        <Dropdown menu={{ items: exportMenu }} placement="bottomRight">
          <Button type="primary" disabled={cabangFilter.empty}>
            Export
          </Button>
        </Dropdown>
      </div>

      {cabangFilter.empty ? (
        <Alert
          style={{ marginTop: 16 }}
          type="warning"
          showIcon
          message={cabangFilter.emptyMessage}
        />
      ) : null}

      {!cabangFilter.empty ? (
        <Form
          form={form}
          layout="inline"
          style={{ marginTop: 16, marginBottom: 12, rowGap: 8 }}
          onFinish={(values) => void load(values)}
        >
          <Form.Item label="Cabang">
            <CabangFilterSelect
              value={cabangFilter.cabang}
              options={cabangFilter.options}
              loading={cabangFilter.loading}
              onChange={(kode) => cabangFilter.setCabang(kode)}
              width={120}
            />
          </Form.Item>
          <Form.Item name="tanggalRange" label="Tanggal">
            <RangePicker format="DD/MM/YYYY" allowClear={false} />
          </Form.Item>
          <Form.Item>
            <Space>
              <Button type="primary" htmlType="submit" loading={loading}>
                Tampilkan
              </Button>
              <Button onClick={() => void resetFilters()} disabled={loading}>
                Reset
              </Button>
            </Space>
          </Form.Item>
        </Form>
      ) : null}

      {loadError ? (
        <Alert style={{ marginBottom: 12 }} type="error" showIcon message={loadError} />
      ) : null}

      {!cabangFilter.empty ? (
        <>
          <Title level={5} style={{ marginTop: 8 }}>
            Transaksi
          </Title>
          <Table
            className={`${styles.table} ${journalDenseStyles.denseTable}`}
            size="small"
            rowKey="id"
            loading={loading || bootstrapping || cabangFilter.loading}
            columns={columns}
            dataSource={rows}
            pagination={{ pageSize: 50, showSizeChanger: true }}
            scroll={{ x: scrollX }}
            expandable={{
              expandedRowRender,
              rowExpandable: () => true,
            }}
            locale={{ emptyText: 'Tidak ada transaksi pada filter ini.' }}
          />

          <Title level={5} style={{ marginTop: 24 }}>
            Posisi denominasi per tanggal
          </Title>
          {posisiHarian.length === 0 && !loading ? (
            <Text type="secondary">Tidak ada posisi untuk ditampilkan.</Text>
          ) : null}
          {posisiHarian.map((pos) => (
            <div key={pos.tanggal} style={{ marginBottom: 20 }}>
              <Space wrap style={{ marginBottom: 8 }}>
                <Text strong>{formatDateId(pos.tanggal)}</Text>
                {sumberTag(pos.sumber)}
                <Text type="secondary">Total: {formatRp(pos.totalRupiah)}</Text>
              </Space>
              {pos.warning ? (
                <Alert
                  type="warning"
                  showIcon
                  message={pos.warning}
                  style={{ marginBottom: 8, maxWidth: 480 }}
                />
              ) : null}
              {pos.sumber !== 'MISSING' ? (
                <Table
                  size="small"
                  pagination={false}
                  rowKey={(r) => `${pos.tanggal}-${r.pecahan}`}
                  columns={pecahanColumns()}
                  dataSource={pos.pecahan}
                  style={{ maxWidth: 480 }}
                  locale={{ emptyText: 'Belum ada pecahan.' }}
                />
              ) : null}
            </div>
          ))}
        </>
      ) : null}
    </div>
  )
}
