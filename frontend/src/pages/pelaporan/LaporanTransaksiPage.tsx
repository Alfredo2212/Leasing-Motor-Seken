import { useEffect, useMemo, useRef, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import {
  Alert,
  App,
  Button,
  DatePicker,
  Dropdown,
  Form,
  Input,
  Select,
  Space,
  Table,
  Tag,
  Typography,
} from 'antd'
import type { ColumnsType } from 'antd/es/table'
import type { MenuProps } from 'antd'
import dayjs, { type Dayjs } from 'dayjs'
import { getTanggalSistem } from '../../api/pembukuan'
import { listUsers } from '../../api/users'
import {
  TRANSAKSI_JENIS_OPTIONS,
  listLaporanTransaksi,
  type LaporanTransaksiListItem,
} from '../../api/laporanTransaksi'
import { CabangFilterSelect } from '../../components/CabangFilterSelect'
import { useCabangFilter } from '../../hooks/useCabangFilter'
import { useLaporanColumnPrefs } from '../../hooks/useLaporanColumnPrefs'
import type { ResolvedReportColumn } from '../../reportColumns'
import {
  exportLaporanTransaksiConsoleExcel,
  exportLaporanTransaksiConsolePdf,
} from '../../utils/laporanTransaksiExport'
import journalDenseStyles from '../../components/table/journalDenseTable.module.css'
import { formatRp } from '../../utils/formatMoney'
import styles from './NominatifKredit.module.css'

const COLUMN_WIDTHS: Record<string, number> = {
  cabang: 72,
  no: 52,
  waktu: 160,
  noTransaksi: 170,
  user: 180,
  otor: 110,
  menuJenis: 200,
  keterangan: 200,
  nominal: 150,
  status: 110,
  aksi: 80,
}

const { Title } = Typography
const { RangePicker } = DatePicker

type FilterValues = {
  tanggalRange?: [Dayjs, Dayjs] | null
  userId?: number | null
  txnCode?: string | null
  q?: string
}

type UserOption = { value: number; label: string }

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

function userDisplay(row: LaporanTransaksiListItem) {
  const nama = row.userNama?.trim()
  const username = row.userUsername?.trim()
  if (nama && username) return `${nama} (${username})`
  return nama || username || (row.userId != null ? `#${row.userId}` : '—')
}

function statusTag(status: string) {
  if (status === 'POSTED') {
    return <Tag color="success">POSTED</Tag>
  }
  if (status === 'REVERSED') {
    return <Tag color="volcano">REVERSED</Tag>
  }
  return <Tag>{status}</Tag>
}

function mergeUserOptions(
  prev: UserOption[],
  items: LaporanTransaksiListItem[],
): UserOption[] {
  const map = new Map(prev.map((o) => [o.value, o]))
  for (const row of items) {
    if (row.userId == null) continue
    if (map.has(row.userId)) continue
    const label = userDisplay(row)
    map.set(row.userId, { value: row.userId, label })
  }
  return [...map.values()].sort((a, b) => a.label.localeCompare(b.label, 'id'))
}

function buildTransaksiColumnMap(
  goDetail: (kodeTransaksi: string) => void,
): Record<string, ColumnsType<LaporanTransaksiListItem>[number]> {
  return {
    cabang: {
      title: 'Cabang',
      key: 'cabang',
      dataIndex: 'kodeCabang',
      width: 72,
      fixed: 'left',
      render: (v: string | null | undefined) => v?.trim() || '—',
    },
    no: {
      title: 'No',
      key: 'no',
      width: 52,
      align: 'center',
      fixed: 'left',
      render: (_v, _r, index) => index + 1,
    },
    waktu: {
      title: 'Waktu',
      key: 'waktu',
      dataIndex: 'waktu',
      width: 160,
      render: (v: string) => formatDateTimeId(v),
    },
    noTransaksi: {
      title: 'No. Transaksi',
      key: 'noTransaksi',
      dataIndex: 'kodeTransaksi',
      width: 170,
      fixed: 'left',
      render: (v: string) => (
        <Button
          type="link"
          size="small"
          className={styles.detailLink}
          onClick={(e) => {
            e.stopPropagation()
            goDetail(v)
          }}
        >
          <span className={styles.cif}>{v}</span>
        </Button>
      ),
    },
    user: {
      title: 'User',
      key: 'user',
      width: 180,
      ellipsis: true,
      render: (_, row) => userDisplay(row),
    },
    otor: {
      title: 'Otor',
      key: 'otor',
      width: 110,
      ellipsis: true,
      render: (_, row) => row.otorUsername?.trim() || '-',
    },
    menuJenis: {
      title: 'Menu/Jenis',
      key: 'menuJenis',
      width: 200,
      render: (_, row) => (
        <Tag color="blue">
          {row.txnCode} — {row.jenisLabel || row.txnCode}
        </Tag>
      ),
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
      width: 150,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: number) => formatRp(v),
    },
    status: {
      title: 'Status',
      key: 'status',
      dataIndex: 'status',
      width: 110,
      align: 'center',
      render: (v: string) => statusTag(v),
    },
    aksi: {
      title: 'Aksi',
      key: 'aksi',
      fixed: 'right',
      width: 80,
      render: (_, row) => (
        <Button
          type="link"
          size="small"
          className={styles.detailLink}
          onClick={(e) => {
            e.stopPropagation()
            goDetail(row.kodeTransaksi)
          }}
        >
          Detail
        </Button>
      ),
    },
  }
}

function columnsFromPrefs(
  defs: ResolvedReportColumn[],
  goDetail: (kodeTransaksi: string) => void,
  showKolomCabang: boolean,
): ColumnsType<LaporanTransaksiListItem> {
  const map = buildTransaksiColumnMap(goDetail)
  const fromPrefs = defs
    .map((d) => {
      const col = map[d.key]
      if (!col) return null
      return { ...col, title: d.label }
    })
    .filter(Boolean) as ColumnsType<LaporanTransaksiListItem>
  if (showKolomCabang && map.cabang) {
    return [map.cabang, ...fromPrefs]
  }
  return fromPrefs
}

/**
 * Filter User: prioritas GET /api/users (butuh hak admin pengguna).
 * Jika tidak tersedia, opsi diisi dari distinct user pada hasil list laporan.
 */
export function LaporanTransaksiPage() {
  const { message } = App.useApp()
  const navigate = useNavigate()
  const cabangFilter = useCabangFilter()
  const initialLoadDone = useRef(false)
  const {
    tableColumns: prefCols,
    reload: reloadPrefs,
    resolveExport,
  } = useLaporanColumnPrefs('TRANSAKSI')
  const [form] = Form.useForm<FilterValues>()
  const [rows, setRows] = useState<LaporanTransaksiListItem[]>([])
  const [tanggalSistem, setTanggalSistem] = useState<string | null>(null)
  const [userOptions, setUserOptions] = useState<UserOption[]>([])
  const [loading, setLoading] = useState(false)
  const [bootstrapping, setBootstrapping] = useState(true)
  const [loadError, setLoadError] = useState<string | null>(null)

  const goDetail = (kodeTransaksi: string) => {
    const qs = cabangFilter.cabang ? `?cabang=${cabangFilter.cabang}` : ''
    navigate(`/pelaporan/transaksi/${encodeURIComponent(kodeTransaksi)}${qs}`)
  }

  const load = async (values?: FilterValues, cabang?: string | null) => {
    if (cabangFilter.empty) {
      setRows([])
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

      const data = await listLaporanTransaksi({
        from: range[0].format('YYYY-MM-DD'),
        to: range[1].format('YYYY-MM-DD'),
        userId: v.userId ?? undefined,
        txnCode: v.txnCode ?? undefined,
        q: v.q,
        cabang: activeCabang,
      })
      setTanggalSistem(data.tanggalSistem || tglSistem)
      setRows(data.items)
      setUserOptions((prev) => mergeUserOptions(prev, data.items))
    } catch (err) {
      const msg =
        err instanceof Error ? err.message : 'Gagal memuat laporan transaksi'
      setLoadError(msg)
      setRows([])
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
    const next: FilterValues = {
      tanggalRange: [d, d],
      userId: null,
      txnCode: null,
      q: undefined,
    }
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

      try {
        const users = await listUsers({ status: 'ALL' })
        setUserOptions(
          users
            .map((u) => ({
              value: u.id,
              label: u.fullName?.trim()
                ? `${u.fullName} (${u.username})`
                : u.username,
            }))
            .sort((a, b) => a.label.localeCompare(b.label, 'id')),
        )
      } catch {
        /* fallback: distinct user dari hasil list (lihat mergeUserOptions) */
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
    const userOpt = userOptions.find((o) => o.value === v.userId)
    const jenisOpt = TRANSAKSI_JENIS_OPTIONS.find((o) => o.value === v.txnCode)
    return {
      tanggalSistem: tanggalSistem ?? '',
      from,
      to,
      userLabel: userOpt?.label ?? null,
      jenisLabel: jenisOpt?.label ?? null,
      q: v.q ?? null,
      cabang: cabangFilter.cabang ?? '001',
    }
  }

  const exportMenu: MenuProps['items'] = [
    {
      key: 'excel',
      label: 'Export Excel',
      onClick: async () => {
        if (!rows.length) {
          message.warning('Tidak ada data untuk diekspor')
          return
        }
        try {
          const latest = await reloadPrefs()
          await exportLaporanTransaksiConsoleExcel(
            rows,
            buildExportMeta(),
            resolveExport(latest),
          )
          message.success('Excel laporan transaksi berhasil diunduh')
        } catch (err) {
          message.error(err instanceof Error ? err.message : 'Gagal export Excel')
        }
      },
    },
    {
      key: 'pdf',
      label: 'Export PDF',
      onClick: async () => {
        if (!rows.length) {
          message.warning('Tidak ada data untuk diekspor')
          return
        }
        try {
          const latest = await reloadPrefs()
          await exportLaporanTransaksiConsolePdf(
            rows,
            buildExportMeta(),
            resolveExport(latest),
          )
          message.success('PDF laporan transaksi berhasil diunduh')
        } catch (err) {
          message.error(err instanceof Error ? err.message : 'Gagal export PDF')
        }
      },
    },
  ]

  const columns: ColumnsType<LaporanTransaksiListItem> = useMemo(
    () => columnsFromPrefs(prefCols, goDetail, cabangFilter.showKolomCabang),
    [prefCols, goDetail, cabangFilter.showKolomCabang],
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

  const busy = loading || bootstrapping || cabangFilter.loading

  return (
    <div className={styles.page}>
      <div className={styles.header}>
        <div>
          <Title level={3} className={styles.title}>
            Laporan Transaksi
          </Title>
          <p className={styles.subtitle}>
            Console No. Transaksi (XX 01–15) per periode. Satu baris = satu nomor
            transaksi. Klik No. Transaksi atau Detail untuk melihat rincian.
          </p>
        </div>
        <Dropdown menu={{ items: exportMenu }} placement="bottomRight">
          <Button type="primary" disabled={cabangFilter.empty}>
            Export
          </Button>
        </Dropdown>
      </div>

      {cabangFilter.empty ? (
        <Alert
          type="warning"
          showIcon
          className={styles.errorAlert}
          message={cabangFilter.emptyMessage}
        />
      ) : null}

      <Alert
        type="info"
        showIcon
        className={styles.posisiAlert}
        message={
          tanggalSistem
            ? `Tanggal sistem: ${formatDateId(tanggalSistem)}`
            : busy
              ? 'Memuat tanggal sistem…'
              : 'Tanggal sistem belum tersedia'
        }
        description={`${rows.length} transaksi sesuai filter. Hanya status POSTED dan REVERSED (tanpa MENUNGGU_OTOR).`}
      />

      {loadError ? (
        <Alert
          type="error"
          showIcon
          className={styles.errorAlert}
          message="Gagal memuat data"
          description={loadError}
          action={
            <Button size="small" onClick={() => void load()}>
              Coba lagi
            </Button>
          }
        />
      ) : null}

      {!cabangFilter.empty ? (
      <div className={styles.filterCard}>
        <Form
          form={form}
          layout="vertical"
          onFinish={(v) => void load(v, cabangFilter.cabang)}
        >
          <div className={styles.filterGrid}>
            <Form.Item label="Cabang" className={styles.filterItemNarrow}>
              <CabangFilterSelect
                value={cabangFilter.cabang}
                options={cabangFilter.options}
                loading={cabangFilter.loading}
                onChange={(kode) => cabangFilter.setCabang(kode)}
              />
            </Form.Item>
            <Form.Item
              name="tanggalRange"
              label="Tanggal"
              className={styles.filterItemWide}
              rules={[{ required: true, message: 'Rentang tanggal wajib diisi' }]}
            >
              <RangePicker format="DD/MM/YYYY" style={{ width: '100%' }} allowClear={false} />
            </Form.Item>
            <Form.Item name="userId" label="User" className={styles.filterItem}>
              <Select
                allowClear
                showSearch
                optionFilterProp="label"
                placeholder="Semua user"
                options={userOptions}
              />
            </Form.Item>
            <Form.Item name="txnCode" label="Jenis (XX)" className={styles.filterItem}>
              <Select
                allowClear
                showSearch
                optionFilterProp="label"
                placeholder="Semua jenis"
                options={TRANSAKSI_JENIS_OPTIONS}
              />
            </Form.Item>
            <Form.Item name="q" label="Cari" className={styles.filterItemWide}>
              <Input
                allowClear
                placeholder="No. transaksi / keterangan / CIF / nama / norek"
                onPressEnter={() => form.submit()}
              />
            </Form.Item>
            <Form.Item label=" " className={styles.filterActions}>
              <Space>
                <Button type="primary" htmlType="submit" loading={busy}>
                  Cari
                </Button>
                <Button onClick={() => void resetFilters()}>Reset</Button>
              </Space>
            </Form.Item>
          </div>
        </Form>
      </div>
      ) : null}

      <div className={styles.tableCard}>
        <Table
          rowKey="kodeTransaksi"
          loading={busy}
          columns={columns}
          dataSource={rows}
          scroll={{ x: scrollX }}
          size="middle"
          onRow={(row) => ({
            onClick: () => goDetail(row.kodeTransaksi),
            style: { cursor: 'pointer' },
          })}
          locale={{
            emptyText: loadError
              ? 'Data tidak dapat ditampilkan'
              : cabangFilter.empty
                ? cabangFilter.emptyMessage
                : 'Tidak ada transaksi sesuai filter',
          }}
          pagination={{
            showSizeChanger: true,
            showTotal: (total, range) => `${range[0]}–${range[1]} dari ${total} data`,
            defaultPageSize: 20,
            pageSizeOptions: ['10', '20', '50', '100'],
          }}
        />
      </div>
    </div>
  )
}
