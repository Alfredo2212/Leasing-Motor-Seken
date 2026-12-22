import { useEffect, useMemo, useRef, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import {
  Alert,
  App,
  Button,
  Form,
  Select,
  Space,
  Table,
  Tabs,
  Tag,
  Typography,
} from 'antd'
import type { ColumnsType } from 'antd/es/table'
import {
  listLaporanPersediaan,
  type LaporanPersediaanListItem,
} from '../../api/laporanPersediaan'
import type { PersediaanJenis } from '../../api/persediaan'
import { CabangFilterSelect } from '../../components/CabangFilterSelect'
import { useCabangFilter } from '../../hooks/useCabangFilter'
import { useLaporanColumnPrefs } from '../../hooks/useLaporanColumnPrefs'
import type { ResolvedReportColumn } from '../../reportColumns'
import { formatRp } from '../../utils/formatMoney'
import { exportLaporanPersediaanExcel } from '../../utils/laporanPersediaanExport'
import styles from './NominatifKredit.module.css'

const { Title } = Typography

const TAB_TO_URL: Record<PersediaanJenis, string> = {
  KENDARAAN: 'kendaraan',
  LAINNYA: 'lainnya',
}

function jenisFromUrl(tab: string | null): PersediaanJenis {
  if (tab === 'lainnya') return 'LAINNYA'
  return 'KENDARAAN'
}

const STATUS_DEFAULT = 'AKTIF'
const STATUS_SEMUA = 'SEMUA'

const STATUS_OPTIONS = [
  { value: 'AKTIF', label: 'Aktif' },
  { value: 'DIPINDAHKAN_AGUNAN', label: 'Dipindahkan Agunan' },
  { value: 'TERJUAL', label: 'Terjual' },
  { value: 'REVERSED', label: 'Reversal' },
  { value: STATUS_SEMUA, label: 'Semua' },
]

type FilterValues = {
  status?: string
}

function formatDateId(iso: string | null | undefined) {
  if (!iso) return '—'
  const [y, m, d] = iso.split('-')
  if (!y || !m || !d) return iso
  return `${d}/${m}/${y}`
}

function userDisplay(row: LaporanPersediaanListItem) {
  const nama = row.userNama?.trim()
  const username = row.userUsername?.trim()
  if (nama && username) return `${nama} (${username})`
  return nama || username || (row.userTransaksiId != null ? `#${row.userTransaksiId}` : '—')
}

function statusTag(status: string) {
  if (status === 'AKTIF') return <Tag color="success">AKTIF</Tag>
  if (status === 'DIPINDAHKAN_AGUNAN') return <Tag color="default">DIPINDAHKAN_AGUNAN</Tag>
  if (status === 'TERJUAL') return <Tag color="blue">TERJUAL</Tag>
  if (status === 'REVERSED') return <Tag color="warning">REVERSED</Tag>
  return <Tag>{status}</Tag>
}

function statusFilterLabel(status: string | undefined) {
  if (status === 'AKTIF') return 'Aktif'
  if (status === 'DIPINDAHKAN_AGUNAN') return 'Dipindahkan Agunan'
  if (status === 'TERJUAL') return 'Terjual'
  if (status === 'REVERSED') return 'Reversal'
  return 'Semua'
}

function statusToApiParam(status: string | undefined): string {
  const v = (status ?? STATUS_DEFAULT).trim()
  if (!v || v === STATUS_SEMUA) return STATUS_SEMUA
  return v
}

function jenisLabel(jenis: PersediaanJenis) {
  return jenis === 'KENDARAAN' ? 'Kendaraan' : 'Lainnya'
}

function buildColumnMap(
  showKolomCabang: boolean,
): ColumnsType<LaporanPersediaanListItem> {
  const cols: ColumnsType<LaporanPersediaanListItem> = []
  if (showKolomCabang) {
    cols.push({
      title: 'Cabang',
      key: 'cabang',
      dataIndex: 'kodeCabang',
      width: 72,
      fixed: 'left',
      render: (v: string | null | undefined) => v?.trim() || '—',
    })
  }
  cols.push(
    {
      title: 'No',
      width: 48,
      align: 'center',
      fixed: showKolomCabang ? undefined : 'left',
      render: (_v, _r, i) => i + 1,
    },
    { title: 'ID', dataIndex: 'id', width: 70 },
    {
      title: 'Tanggal',
      dataIndex: 'tanggalSet',
      width: 110,
      render: (v: string) => formatDateId(v),
    },
    { title: 'Ringkasan', dataIndex: 'ringkasan' },
    {
      title: 'Harga',
      dataIndex: 'harga',
      width: 140,
      align: 'right',
      render: (v: number) => formatRp(v),
    },
    {
      title: 'Status',
      dataIndex: 'status',
      width: 160,
      render: (v: string) => statusTag(v),
    },
    {
      title: 'COA Debet',
      dataIndex: 'coaDebetLabel',
      width: 180,
      ellipsis: true,
      render: (v: string | null, r) => v || (r.coaDebetId != null ? `#${r.coaDebetId}` : '—'),
    },
    {
      title: 'COA Kredit',
      dataIndex: 'coaKreditLabel',
      width: 180,
      ellipsis: true,
      render: (v: string | null, r) => v || (r.coaKreditId != null ? `#${r.coaKreditId}` : '—'),
    },
    {
      title: 'User',
      width: 160,
      ellipsis: true,
      render: (_v, r) => userDisplay(r),
    },
    { title: 'Foto', dataIndex: 'jumlahFoto', width: 60, align: 'center' },
  )
  return cols
}

function columnsFromPrefs(
  defs: ResolvedReportColumn[],
  showKolomCabang: boolean,
): ColumnsType<LaporanPersediaanListItem> {
  if (!defs.length) return buildColumnMap(showKolomCabang)
  return buildColumnMap(showKolomCabang)
}

export function LaporanPersediaanPage() {
  const { message } = App.useApp()
  const [searchParams, setSearchParams] = useSearchParams()
  const cabangFilter = useCabangFilter()
  const { tableColumns: prefCols, exportColumns } = useLaporanColumnPrefs('PERSEDIAAN')
  const [form] = Form.useForm<FilterValues>()
  const initialTab = jenisFromUrl(searchParams.get('tab'))
  const [jenis, setJenis] = useState<PersediaanJenis>(initialTab)
  const initialLoadDone = useRef(false)
  const [items, setItems] = useState<LaporanPersediaanListItem[]>([])
  const [tanggalSistem, setTanggalSistem] = useState<string>('')
  const [loading, setLoading] = useState(false)
  const [bootstrapping, setBootstrapping] = useState(true)
  const [loadError, setLoadError] = useState<string | null>(null)

  const syncTabUrl = (nextJenis: PersediaanJenis) => {
    const tab = TAB_TO_URL[nextJenis]
    setSearchParams(
      (prev) => {
        const p = new URLSearchParams(prev)
        p.set('tab', tab)
        return p
      },
      { replace: true },
    )
  }

  const load = async (
    values?: FilterValues,
    nextJenis?: PersediaanJenis,
    cabang?: string | null,
  ) => {
    if (cabangFilter.empty) {
      setItems([])
      return
    }
    const activeCabang = cabang ?? cabangFilter.cabang
    if (!activeCabang) return
    setLoading(true)
    setLoadError(null)
    const activeJenis = nextJenis ?? jenis
    try {
      const v = values ?? form.getFieldsValue()
      const res = await listLaporanPersediaan({
        jenis: activeJenis,
        status: statusToApiParam(v.status),
        cabang: activeCabang,
      })
      setItems(res.items)
      setTanggalSistem(res.tanggalSistem)
    } catch (err) {
      const msg =
        err instanceof Error ? err.message : 'Gagal memuat Laporan Persediaan'
      setLoadError(msg)
      setItems([])
      message.error(msg)
    } finally {
      setLoading(false)
    }
  }

  const resetFilters = () => {
    cabangFilter.resetCabang()
    const next: FilterValues = { status: STATUS_DEFAULT }
    form.setFieldsValue(next)
    const cab =
      cabangFilter.scope?.defaultCabang &&
      cabangFilter.options.some((o) => o.value === cabangFilter.scope?.defaultCabang)
        ? cabangFilter.scope.defaultCabang
        : cabangFilter.cabang
    void load(next, undefined, cab)
  }

  useEffect(() => {
    if (cabangFilter.loading) return
    void (async () => {
      setBootstrapping(true)
      form.setFieldsValue({ status: STATUS_DEFAULT })
      syncTabUrl(initialTab)
      if (!cabangFilter.empty && cabangFilter.cabang) {
        await load(undefined, initialTab, cabangFilter.cabang)
      }
      initialLoadDone.current = true
      setBootstrapping(false)
    })()
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [cabangFilter.loading])

  useEffect(() => {
    if (!initialLoadDone.current || cabangFilter.loading) return
    if (cabangFilter.empty) {
      setItems([])
      return
    }
    if (cabangFilter.cabang) {
      void load(undefined, undefined, cabangFilter.cabang)
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [cabangFilter.cabang, cabangFilter.empty, cabangFilter.loading])

  const statusLabel = statusFilterLabel(Form.useWatch('status', form) ?? STATUS_DEFAULT)

  const columns = useMemo(
    () => columnsFromPrefs(prefCols, cabangFilter.showKolomCabang),
    [prefCols, cabangFilter.showKolomCabang],
  )

  const busy = loading || bootstrapping || cabangFilter.loading

  return (
    <div className={styles.page}>
      <div className={styles.header}>
        <div>
          <Title level={3} className={styles.title}>
            Laporan Persediaan
          </Title>
          <p className={styles.subtitle}>
            Daftar stok Persediaan per tab jenis. Dimensi filter cabang = home user pembuat
            dokumen. Item DIPINDAHKAN_AGUNAN dapat ditampilkan lewat filter status Semua.
          </p>
        </div>
        <Button
          type="primary"
          disabled={cabangFilter.empty || items.length === 0}
          onClick={() => {
            if (!items.length) {
              message.warning('Tidak ada data untuk diekspor')
              return
            }
            exportLaporanPersediaanExcel({
              items,
              meta: {
                jenis,
                statusLabel,
                tanggalSistem,
                cabang: cabangFilter.cabang ?? '001',
              },
              columns: exportColumns,
            })
            message.success('Excel laporan persediaan berhasil diunduh')
          }}
        >
          Export Excel
        </Button>
      </div>

      {cabangFilter.empty ? (
        <Alert
          type="warning"
          showIcon
          className={styles.errorAlert}
          message={cabangFilter.emptyMessage}
        />
      ) : null}

      <Tabs
        activeKey={jenis}
        onChange={(key) => {
          const next = key as PersediaanJenis
          setJenis(next)
          syncTabUrl(next)
          void load(undefined, next, cabangFilter.cabang)
        }}
        items={[
          { key: 'KENDARAAN', label: 'Kendaraan' },
          { key: 'LAINNYA', label: 'Lainnya' },
        ]}
        style={{ marginBottom: 8 }}
      />

      <Alert
        type="info"
        showIcon
        className={styles.posisiAlert}
        message={
          tanggalSistem
            ? `Tanggal sistem: ${formatDateId(tanggalSistem)} · Tab: ${jenisLabel(jenis)}`
            : busy
              ? 'Memuat…'
              : 'Tanggal sistem belum tersedia'
        }
        description={`${items.length} baris · filter status ${statusLabel}`}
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
          <Form form={form} layout="vertical" onFinish={(v) => void load(v)}>
            <div className={styles.filterGrid}>
              <Form.Item label="Cabang" className={styles.filterItem}>
                <CabangFilterSelect
                  value={cabangFilter.cabang}
                  options={cabangFilter.options}
                  loading={cabangFilter.loading}
                  onChange={(kode) => cabangFilter.setCabang(kode)}
                />
              </Form.Item>
              <Form.Item
                name="status"
                label="Status"
                className={styles.filterItem}
                initialValue={STATUS_DEFAULT}
              >
                <Select options={STATUS_OPTIONS} />
              </Form.Item>
              <Form.Item label=" " className={styles.filterActions}>
                <Space>
                  <Button type="primary" htmlType="submit" loading={busy}>
                    Cari
                  </Button>
                  <Button onClick={resetFilters}>Reset</Button>
                </Space>
              </Form.Item>
            </div>
          </Form>
        </div>
      ) : null}

      <div className={styles.tableCard}>
        <Table
          rowKey="id"
          size="middle"
          loading={busy}
          columns={columns}
          dataSource={items}
          scroll={{ x: 1100 }}
          locale={{
            emptyText: loadError
              ? 'Data tidak dapat ditampilkan'
              : 'Tidak ada Persediaan sesuai filter',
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