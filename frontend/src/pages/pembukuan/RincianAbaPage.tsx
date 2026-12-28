import { DownloadOutlined, EditOutlined, HistoryOutlined } from '@ant-design/icons'
import {
  Alert,
  App,
  Button,
  DatePicker,
  Dropdown,
  Empty,
  Form,
  Input,
  InputNumber,
  Modal,
  Select,
  Space,
  Table,
  Tabs,
  Tag,
  Typography,
} from 'antd'
import type { MenuProps } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import type { Dayjs } from 'dayjs'
import dayjs from 'dayjs'
import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { CabangFilterSelect } from '../../components/CabangFilterSelect'
import { CABANG_KONSOL, useCabangFilter } from '../../hooks/useCabangFilter'
import {
  fetchRincianAbaDeposito,
  fetchRincianAbaDepositoPerpanjangan,
  fetchRincianAbaGiro,
  fetchRincianAbaTabungan,
  perpanjangRincianAbaDeposito,
  updateRincianAbaBunga,
  updateRincianAbaDeposito,
  type RincianAbaDepositoLeaf,
  type RincianAbaDepositoPerpanjanganList,
  type RincianAbaDepositoTree,
  type RincianAbaDemandLeaf,
  type RincianAbaDemandTree,
  type RincianAbaRow,
} from '../../api/rincianAba'
import { renderClampedText } from '../../components/table/ClampedText'
import journalDenseStyles from '../../components/table/journalDenseTable.module.css'
import {
  buildRincianAbaDemandExportRows,
  buildRincianAbaDepositoExportRows,
  exportRincianAbaDepositoExcel,
  exportRincianAbaDepositoPdf,
  exportRincianAbaGiroExcel,
  exportRincianAbaGiroPdf,
  exportRincianAbaTabunganExcel,
  exportRincianAbaTabunganPdf,
  formatDepositoBalanceLabel,
} from '../../utils/rincianAbaExport'

const { Title, Paragraph, Text } = Typography

type StatusFilter = 'SEMUA' | 'AKTIF' | 'NONAKTIF'
type BalanceFilter = 'SEMUA' | 'BALANCE' | 'TIDAK_BALANCE'
type AbaTabKey = 'tabungan' | 'giro' | 'deposito'
type DemandJenisLabel = 'Tabungan' | 'Giro'

type DepositoEditForm = {
  nomorRekening: string
  bungaPa: number
  jangkaWaktuBulan: number
  tanggalBuka: Dayjs
}

function formatRp(n: number | null | undefined) {
  if (n == null || Number.isNaN(Number(n))) return '—'
  return `Rp ${Number(n).toLocaleString('id-ID')}`
}

function formatDate(iso: string | null | undefined) {
  if (!iso) return '—'
  const d = dayjs(iso)
  return d.isValid() ? d.format('DD/MM/YYYY') : iso
}

function computeJatuhTempoPreview(
  tanggalBuka: Dayjs | null | undefined,
  jangkaWaktuBulan: number | null | undefined,
): string {
  if (!tanggalBuka || !tanggalBuka.isValid()) return '—'
  if (
    typeof jangkaWaktuBulan !== 'number' ||
    !Number.isFinite(jangkaWaktuBulan) ||
    jangkaWaktuBulan < 1
  ) {
    return '—'
  }
  return tanggalBuka.add(Math.trunc(jangkaWaktuBulan), 'month').format('DD/MM/YYYY')
}

function balanceBadgeDeposito(leaf: RincianAbaDepositoLeaf) {
  const label = formatDepositoBalanceLabel(leaf)
  if (label === 'Balance!') {
    return <Tag color="success">Balance!</Tag>
  }
  return <Tag color="error">{label}</Tag>
}

/**
 * Filter status + search (AND). Balance opsional — hanya Deposito (Tabungan & Giro selalu balance).
 * Search norek mengacu ke baris setelah filter status.
 * Guard cabang: filter 00X hanya tampilkan row.kodeCabang === filter (defense in depth vs API).
 * Leaf tanpa baris setelah filter tidak ditampilkan.
 */
function filterLeaves<T extends { coaKode: string; coaNama: string; balance: boolean | null; rows: RincianAbaRow[] }>(
  leaves: T[],
  statusFilter: StatusFilter,
  search: string,
  balanceFilter: BalanceFilter = 'SEMUA',
  filterCabang: string | null = null,
): T[] {
  const q = search.trim().toLowerCase()
  const cabang =
    filterCabang && filterCabang !== CABANG_KONSOL ? filterCabang.trim() : null

  return leaves
    .map((leaf) => {
      let rows = leaf.rows
      if (cabang) {
        rows = rows.filter((r) => (r.kodeCabang ?? '').trim() === cabang)
      }
      if (statusFilter !== 'SEMUA') {
        rows = rows.filter((r) => r.status === statusFilter)
      }
      return { ...leaf, rows }
    })
    .filter((leaf) => {
      if (leaf.rows.length === 0) return false

      if (balanceFilter === 'BALANCE') {
        if (leaf.balance !== true) return false
      } else if (balanceFilter === 'TIDAK_BALANCE') {
        if (leaf.balance !== false) return false
      }

      if (!q) return true
      const inCoa =
        leaf.coaKode.toLowerCase().includes(q) || leaf.coaNama.toLowerCase().includes(q)
      const inNorek = leaf.rows.some((r) => r.nomorRekening.toLowerCase().includes(q))
      return inCoa || inNorek
    })
}

/** Kolom leaf demand-deposit — shared by Tabungan & Giro (tanpa Balance). */
function demandLeafColumns(): ColumnsType<RincianAbaDemandLeaf> {
  return [
    {
      title: 'COA',
      key: 'coa',
      render: (_, leaf) => (
        <span>
          <Text code>{leaf.coaKode}</Text> {leaf.coaNama}
        </span>
      ),
    },
    {
      title: 'Saldo COA',
      dataIndex: 'coaSaldo',
      width: 140,
      align: 'right',
      render: formatRp,
    },
    {
      title: 'Baris',
      key: 'count',
      width: 80,
      render: (_, leaf) => {
        const total = leaf.rows.length
        if (total === 0) return <Text type="secondary">0</Text>
        const aktif = leaf.rows.some((r) => r.status === 'AKTIF')
        return <Text>{aktif ? `${total} (ada aktif)` : String(total)}</Text>
      },
    },
  ]
}

/** Kolom baris rekening demand-deposit — shared by Tabungan & Giro. Edit bunga AKTIF only. */
function demandRowColumns(
  onEditBunga: (row: RincianAbaRow) => void,
  canMutateRow: (row: RincianAbaRow) => boolean,
  showKolomCabang: boolean,
): ColumnsType<RincianAbaRow> {
  const cols: ColumnsType<RincianAbaRow> = [
    {
      title: 'Nomor Rekening',
      dataIndex: 'nomorRekening',
      width: 160,
    },
    {
      title: 'Nominal',
      dataIndex: 'nominal',
      width: 130,
      align: 'right',
      render: formatRp,
    },
    {
      title: 'Bunga (% p.a.)',
      dataIndex: 'bungaPa',
      width: 120,
      align: 'right',
      render: (v: number) => Number(v).toLocaleString('id-ID', { maximumFractionDigits: 4 }),
    },
    {
      title: 'Tanggal Buka',
      dataIndex: 'tanggalBuka',
      width: 120,
      render: formatDate,
    },
    {
      title: 'Keterangan Sistem',
      dataIndex: 'keteranganSistem',
      ellipsis: { showTitle: false },
      render: (v: string | null) => renderClampedText(v),
    },
    {
      title: 'Keterangan User',
      dataIndex: 'keteranganUser',
      ellipsis: { showTitle: false },
      render: (v: string | null) => renderClampedText(v),
    },
    {
      title: 'Status',
      dataIndex: 'status',
      width: 110,
      render: (s: string) =>
        s === 'AKTIF' ? <Tag color="processing">AKTIF</Tag> : <Tag>NONAKTIF</Tag>,
    },
  ]
  if (showKolomCabang) {
    cols.splice(1, 0, {
      title: 'Cabang',
      dataIndex: 'kodeCabang',
      width: 72,
    })
  }
  cols.push({
    title: '',
    key: 'aksi',
    width: 88,
    render: (_, row) =>
      row.status === 'AKTIF' && canMutateRow(row) ? (
        <Button
          type="link"
          size="small"
          icon={<EditOutlined />}
          onClick={() => onEditBunga(row)}
        >
          Bunga
        </Button>
      ) : null,
  })
  return cols
}

type DemandTabContentProps = {
  jenisLabel: DemandJenisLabel
  tree: RincianAbaDemandTree | null
  loading: boolean
  onReload: () => void
  statusFilter: StatusFilter
  onStatusFilterChange: (v: StatusFilter) => void
  search: string
  onSearchChange: (v: string) => void
  filteredLeaves: RincianAbaDemandLeaf[]
  filteredRowCount: number
  exportMenu: MenuProps['items']
  onEditBunga: (row: RincianAbaRow) => void
  cabangFilter: ReturnType<typeof useCabangFilter>
  onReset: () => void
  canMutateRow: (row: RincianAbaRow) => boolean
  showKolomCabang: boolean
}

/** Panel tree demand-deposit — shared by Tabungan & Giro (tanpa filter Balance). */
function DemandTabContent({
  jenisLabel,
  tree,
  loading,
  onReload,
  statusFilter,
  onStatusFilterChange,
  search,
  onSearchChange,
  filteredLeaves,
  filteredRowCount,
  exportMenu,
  onEditBunga,
  cabangFilter,
  onReset,
  canMutateRow,
  showKolomCabang,
}: DemandTabContentProps) {
  const leafColumns = useMemo(() => demandLeafColumns(), [])
  const rowColumns = useMemo(
    () => demandRowColumns(onEditBunga, canMutateRow, showKolomCabang),
    [onEditBunga, canMutateRow, showKolomCabang],
  )

  return (
    <div>
      {cabangFilter.empty ? (
        <Alert
          type="warning"
          showIcon
          style={{ marginBottom: 16, maxWidth: 720 }}
          message={cabangFilter.emptyMessage}
        />
      ) : null}
      {!tree?.parentConfigured ? (
        <Alert
          type="warning"
          showIcon
          style={{ marginBottom: 16 }}
          message={`Induk ${jenisLabel} belum diatur`}
          description={`Atur COA induk ${jenisLabel} di Master Transaksi → Non Tunai sebelum Rincian ABA ${jenisLabel} dapat ditampilkan.`}
        />
      ) : (
        <Paragraph type="secondary" style={{ marginBottom: 12 }}>
          Induk: <Text strong>{tree.parentCoaLabel ?? '—'}</Text>
          {' · '}
          Rekening dibuka/ditutup lewat Transaksi Ledger Lokal (tidak ada tombol tambah di sini).
        </Paragraph>
      )}

      <Space wrap style={{ marginBottom: 12 }}>
        {!cabangFilter.empty ? (
          <CabangFilterSelect
            value={cabangFilter.cabang}
            options={cabangFilter.options}
            loading={cabangFilter.loading}
            onChange={cabangFilter.setCabang}
          />
        ) : null}
        <Select
          value={statusFilter}
          onChange={onStatusFilterChange}
          style={{ width: 160 }}
          options={[
            { value: 'SEMUA', label: 'Status: Semua' },
            { value: 'AKTIF', label: 'Status: Aktif' },
            { value: 'NONAKTIF', label: 'Status: Nonaktif' },
          ]}
        />
        <Input.Search
          allowClear
          placeholder="Cari norek / COA"
          value={search}
          onChange={(e) => onSearchChange(e.target.value)}
          style={{ width: 260 }}
        />
        <Button onClick={onReload} loading={loading} disabled={cabangFilter.empty}>
          Muat ulang
        </Button>
        <Button onClick={onReset} disabled={cabangFilter.empty}>
          Reset
        </Button>
        <Dropdown menu={{ items: exportMenu }} placement="bottomRight">
          <Button
            icon={<DownloadOutlined />}
            disabled={!tree?.parentConfigured || cabangFilter.empty}
          >
            Export
          </Button>
        </Dropdown>
      </Space>

      {tree?.parentConfigured ? (
        <Paragraph type="secondary" style={{ marginBottom: 12 }}>
          {filteredLeaves.length} COA · {filteredRowCount} baris sesuai filter
          {statusFilter !== 'SEMUA' || search.trim() ? ' (export mengikuti filter aktif)' : ''}.
        </Paragraph>
      ) : null}

      <div className={journalDenseStyles.clampCells}>
        <Table
          rowKey="coaId"
          loading={loading}
          dataSource={filteredLeaves}
          columns={leafColumns}
          size="small"
          pagination={{ pageSize: 20, showSizeChanger: true }}
          locale={{
            emptyText: tree?.parentConfigured ? (
              <Empty
                image={Empty.PRESENTED_IMAGE_SIMPLE}
                description={
                  <span>
                    Tidak ada leaf/rekening yang cocok filter.
                    <br />
                    Pembukaan rekening dilakukan lewat Transaksi Ledger Lokal.
                  </span>
                }
              />
            ) : (
              <Empty
                image={Empty.PRESENTED_IMAGE_SIMPLE}
                description={`Induk ${jenisLabel} belum dikonfigurasi.`}
              />
            ),
          }}
          expandable={{
            rowExpandable: (leaf) => leaf.rows.length > 0,
            expandedRowRender: (leaf) => (
              <div className={journalDenseStyles.root}>
                <Table
                  rowKey="id"
                  size="small"
                  pagination={false}
                  dataSource={leaf.rows}
                  columns={rowColumns}
                />
              </div>
            ),
          }}
        />
      </div>
    </div>
  )
}

function parseAbaTab(raw: string | null): AbaTabKey | null {
  if (raw === 'tabungan' || raw === 'giro' || raw === 'deposito') {
    return raw
  }
  return null
}

export function RincianAbaPage() {
  const { message } = App.useApp()
  const [searchParams, setSearchParams] = useSearchParams()
  const cabangFilter = useCabangFilter()
  const tabFromUrl = parseAbaTab(searchParams.get('tab'))
  const [activeTab, setActiveTab] = useState<AbaTabKey>(tabFromUrl ?? 'tabungan')

  const userHome = cabangFilter.scope?.homeBranch ?? null
  const filterCabang = cabangFilter.cabang
  /** Kolom Cabang selalu tampil agar cap 00X terlihat di setiap filter. */
  const showKolomCabang = true
  const loadGenRef = useRef(0)

  const canMutateRow = useCallback(
    (row: RincianAbaRow) => {
      if (!userHome || !filterCabang || cabangFilter.empty) return false
      const cap = (row.kodeCabang ?? '').trim()
      if (cap !== userHome) return false
      return filterCabang === CABANG_KONSOL || filterCabang === userHome
    },
    [userHome, filterCabang, cabangFilter.empty],
  )

  useEffect(() => {
    if (tabFromUrl) {
      setActiveTab(tabFromUrl)
    }
  }, [tabFromUrl])

  const [loadingTabungan, setLoadingTabungan] = useState(false)
  const [treeTabungan, setTreeTabungan] = useState<RincianAbaDemandTree | null>(null)
  const [statusFilterTabungan, setStatusFilterTabungan] = useState<StatusFilter>('SEMUA')
  const [searchTabungan, setSearchTabungan] = useState('')

  const [loadingGiro, setLoadingGiro] = useState(false)
  const [treeGiro, setTreeGiro] = useState<RincianAbaDemandTree | null>(null)
  const [statusFilterGiro, setStatusFilterGiro] = useState<StatusFilter>('SEMUA')
  const [searchGiro, setSearchGiro] = useState('')

  const [savingBunga, setSavingBunga] = useState(false)
  const [editBungaRow, setEditBungaRow] = useState<RincianAbaRow | null>(null)
  const [bungaForm] = Form.useForm<{ bungaPa: number }>()

  const [loadingDeposito, setLoadingDeposito] = useState(false)
  const [savingDeposito, setSavingDeposito] = useState(false)
  const [treeDeposito, setTreeDeposito] = useState<RincianAbaDepositoTree | null>(null)
  const [statusFilterDeposito, setStatusFilterDeposito] = useState<StatusFilter>('SEMUA')
  const [balanceFilterDeposito, setBalanceFilterDeposito] = useState<BalanceFilter>('SEMUA')
  const [searchDeposito, setSearchDeposito] = useState('')
  const [editDepositoRow, setEditDepositoRow] = useState<RincianAbaRow | null>(null)
  const [depositoForm] = Form.useForm<DepositoEditForm>()
  const watchedTanggalBuka = Form.useWatch('tanggalBuka', depositoForm)
  const watchedJangka = Form.useWatch('jangkaWaktuBulan', depositoForm)
  const [perpanjanganState, setPerpanjanganState] =
    useState<RincianAbaDepositoPerpanjanganList | null>(null)
  const [loadingPerpanjangan, setLoadingPerpanjangan] = useState(false)
  const [savingPerpanjangan, setSavingPerpanjangan] = useState(false)
  const [bungaPerpanjang, setBungaPerpanjang] = useState<number | null>(null)

  const loadTabungan = async (cabang: string | null = cabangFilter.cabang, gen?: number) => {
    if (cabangFilter.empty || !cabang) {
      setTreeTabungan(null)
      return
    }
    setLoadingTabungan(true)
    try {
      const tree = await fetchRincianAbaTabungan(cabang)
      if (gen != null && gen !== loadGenRef.current) return
      setTreeTabungan(tree)
    } catch (err) {
      if (gen != null && gen !== loadGenRef.current) return
      message.error(err instanceof Error ? err.message : 'Gagal memuat Rincian ABA Tabungan')
    } finally {
      if (gen == null || gen === loadGenRef.current) setLoadingTabungan(false)
    }
  }

  const loadGiro = async (cabang: string | null = cabangFilter.cabang, gen?: number) => {
    if (cabangFilter.empty || !cabang) {
      setTreeGiro(null)
      return
    }
    setLoadingGiro(true)
    try {
      const tree = await fetchRincianAbaGiro(cabang)
      if (gen != null && gen !== loadGenRef.current) return
      setTreeGiro(tree)
    } catch (err) {
      if (gen != null && gen !== loadGenRef.current) return
      message.error(err instanceof Error ? err.message : 'Gagal memuat Rincian ABA Giro')
    } finally {
      if (gen == null || gen === loadGenRef.current) setLoadingGiro(false)
    }
  }

  const loadDeposito = async (cabang: string | null = cabangFilter.cabang, gen?: number) => {
    if (cabangFilter.empty || !cabang) {
      setTreeDeposito(null)
      return
    }
    setLoadingDeposito(true)
    try {
      const tree = await fetchRincianAbaDeposito(cabang)
      if (gen != null && gen !== loadGenRef.current) return
      setTreeDeposito(tree)
    } catch (err) {
      if (gen != null && gen !== loadGenRef.current) return
      message.error(err instanceof Error ? err.message : 'Gagal memuat Rincian ABA Deposito')
    } finally {
      if (gen == null || gen === loadGenRef.current) setLoadingDeposito(false)
    }
  }

  const reloadAll = useCallback(() => {
    const gen = ++loadGenRef.current
    void loadTabungan(cabangFilter.cabang, gen)
    void loadGiro(cabangFilter.cabang, gen)
    void loadDeposito(cabangFilter.cabang, gen)
  }, [cabangFilter.cabang, cabangFilter.empty])

  useEffect(() => {
    if (cabangFilter.loading) return
    reloadAll()
  }, [cabangFilter.loading, cabangFilter.cabang, cabangFilter.empty, reloadAll])

  const onResetFilters = () => {
    cabangFilter.resetCabang()
    setStatusFilterTabungan('SEMUA')
    setSearchTabungan('')
    setStatusFilterGiro('SEMUA')
    setSearchGiro('')
    setStatusFilterDeposito('SEMUA')
    setBalanceFilterDeposito('SEMUA')
    setSearchDeposito('')
    window.setTimeout(() => void reloadAll(), 0)
  }

  const filteredTabunganLeaves = useMemo(
    () =>
      filterLeaves(
        treeTabungan?.leaves ?? [],
        statusFilterTabungan,
        searchTabungan,
        'SEMUA',
        filterCabang,
      ),
    [treeTabungan, statusFilterTabungan, searchTabungan, filterCabang],
  )

  const filteredTabunganRowCount = useMemo(
    () => buildRincianAbaDemandExportRows(filteredTabunganLeaves).length,
    [filteredTabunganLeaves],
  )

  const filteredGiroLeaves = useMemo(
    () =>
      filterLeaves(
        treeGiro?.leaves ?? [],
        statusFilterGiro,
        searchGiro,
        'SEMUA',
        filterCabang,
      ),
    [treeGiro, statusFilterGiro, searchGiro, filterCabang],
  )

  const filteredGiroRowCount = useMemo(
    () => buildRincianAbaDemandExportRows(filteredGiroLeaves).length,
    [filteredGiroLeaves],
  )

  const filteredDepositoLeaves = useMemo(
    () =>
      filterLeaves(
        treeDeposito?.leaves ?? [],
        statusFilterDeposito,
        searchDeposito,
        balanceFilterDeposito,
        filterCabang,
      ),
    [treeDeposito, statusFilterDeposito, balanceFilterDeposito, searchDeposito, filterCabang],
  )

  const filteredDepositoRowCount = useMemo(
    () => buildRincianAbaDepositoExportRows(filteredDepositoLeaves).length,
    [filteredDepositoLeaves],
  )

  const exportMenuTabungan: MenuProps['items'] = [
    {
      key: 'excel',
      label: 'Export Excel',
      onClick: async () => {
        if (!treeTabungan?.parentConfigured) {
          message.warning('Induk Tabungan belum diatur')
          return
        }
        try {
          await exportRincianAbaTabunganExcel(
            filteredTabunganLeaves,
            {
              status: statusFilterTabungan,
              search: searchTabungan,
              cabang: filterCabang ?? '001',
            },
            { parentLabel: treeTabungan.parentCoaLabel },
          )
          message.success(
            filteredTabunganRowCount === 0
              ? 'Excel diunduh (tidak ada baris sesuai filter)'
              : 'Excel Rincian ABA Tabungan berhasil diunduh',
          )
        } catch (err) {
          message.error(err instanceof Error ? err.message : 'Gagal export Excel')
        }
      },
    },
    {
      key: 'pdf',
      label: 'Export PDF',
      onClick: async () => {
        if (!treeTabungan?.parentConfigured) {
          message.warning('Induk Tabungan belum diatur')
          return
        }
        try {
          await exportRincianAbaTabunganPdf(
            filteredTabunganLeaves,
            {
              status: statusFilterTabungan,
              search: searchTabungan,
              cabang: filterCabang ?? '001',
            },
            { parentLabel: treeTabungan.parentCoaLabel },
          )
          message.success(
            filteredTabunganRowCount === 0
              ? 'PDF diunduh (tidak ada baris sesuai filter)'
              : 'PDF Rincian ABA Tabungan berhasil diunduh',
          )
        } catch (err) {
          message.error(err instanceof Error ? err.message : 'Gagal export PDF')
        }
      },
    },
  ]

  const exportMenuGiro: MenuProps['items'] = [
    {
      key: 'excel',
      label: 'Export Excel',
      onClick: async () => {
        if (!treeGiro?.parentConfigured) {
          message.warning('Induk Giro belum diatur')
          return
        }
        try {
          await exportRincianAbaGiroExcel(
            filteredGiroLeaves,
            {
              status: statusFilterGiro,
              search: searchGiro,
              cabang: filterCabang ?? '001',
            },
            { parentLabel: treeGiro.parentCoaLabel },
          )
          message.success(
            filteredGiroRowCount === 0
              ? 'Excel diunduh (tidak ada baris sesuai filter)'
              : 'Excel Rincian ABA Giro berhasil diunduh',
          )
        } catch (err) {
          message.error(err instanceof Error ? err.message : 'Gagal export Excel')
        }
      },
    },
    {
      key: 'pdf',
      label: 'Export PDF',
      onClick: async () => {
        if (!treeGiro?.parentConfigured) {
          message.warning('Induk Giro belum diatur')
          return
        }
        try {
          await exportRincianAbaGiroPdf(
            filteredGiroLeaves,
            {
              status: statusFilterGiro,
              search: searchGiro,
              cabang: filterCabang ?? '001',
            },
            { parentLabel: treeGiro.parentCoaLabel },
          )
          message.success(
            filteredGiroRowCount === 0
              ? 'PDF diunduh (tidak ada baris sesuai filter)'
              : 'PDF Rincian ABA Giro berhasil diunduh',
          )
        } catch (err) {
          message.error(err instanceof Error ? err.message : 'Gagal export PDF')
        }
      },
    },
  ]

  const exportMenuDeposito: MenuProps['items'] = [
    {
      key: 'excel',
      label: 'Export Excel',
      onClick: async () => {
        if (!treeDeposito?.parentConfigured) {
          message.warning('Induk Deposito belum diatur')
          return
        }
        try {
          await exportRincianAbaDepositoExcel(
            filteredDepositoLeaves,
            {
              status: statusFilterDeposito,
              balance: balanceFilterDeposito,
              search: searchDeposito,
              cabang: filterCabang ?? '001',
            },
            { parentLabel: treeDeposito.parentCoaLabel },
          )
          message.success(
            filteredDepositoRowCount === 0
              ? 'Excel diunduh (tidak ada baris sesuai filter)'
              : 'Excel Rincian ABA Deposito berhasil diunduh',
          )
        } catch (err) {
          message.error(err instanceof Error ? err.message : 'Gagal export Excel')
        }
      },
    },
    {
      key: 'pdf',
      label: 'Export PDF',
      onClick: async () => {
        if (!treeDeposito?.parentConfigured) {
          message.warning('Induk Deposito belum diatur')
          return
        }
        try {
          await exportRincianAbaDepositoPdf(
            filteredDepositoLeaves,
            {
              status: statusFilterDeposito,
              balance: balanceFilterDeposito,
              search: searchDeposito,
              cabang: filterCabang ?? '001',
            },
            { parentLabel: treeDeposito.parentCoaLabel },
          )
          message.success(
            filteredDepositoRowCount === 0
              ? 'PDF diunduh (tidak ada baris sesuai filter)'
              : 'PDF Rincian ABA Deposito berhasil diunduh',
          )
        } catch (err) {
          message.error(err instanceof Error ? err.message : 'Gagal export PDF')
        }
      },
    },
  ]

  const openEditBunga = (row: RincianAbaRow) => {
    if (row.status !== 'AKTIF') {
      message.warning('Hanya rekening AKTIF yang bunganya dapat diubah')
      return
    }
    setEditBungaRow(row)
    bungaForm.setFieldsValue({ bungaPa: Number(row.bungaPa) })
  }

  const submitBunga = async () => {
    if (!editBungaRow) return
    try {
      const values = await bungaForm.validateFields()
      setSavingBunga(true)
      const res = await updateRincianAbaBunga(editBungaRow.id, values.bungaPa)
      message.success(res.message)
      const jenis = (editBungaRow.jenis ?? '').toUpperCase()
      setEditBungaRow(null)
      bungaForm.resetFields()
      // Reload tree sesuai jenis — shared by Tabungan & Giro.
      if (jenis === 'GIRO') {
        await loadGiro()
      } else {
        await loadTabungan()
      }
    } catch (err) {
      if (err instanceof Error) {
        message.error(err.message)
      }
    } finally {
      setSavingBunga(false)
    }
  }

  const loadPerpanjangan = async (id: number) => {
    setLoadingPerpanjangan(true)
    try {
      const data = await fetchRincianAbaDepositoPerpanjangan(id)
      setPerpanjanganState(data)
    } catch (err) {
      setPerpanjanganState(null)
      message.error(err instanceof Error ? err.message : 'Gagal memuat riwayat perpanjangan')
    } finally {
      setLoadingPerpanjangan(false)
    }
  }

  /** Buka modal edit (AKTIF) atau riwayat view-only (NONAKTIF). */
  const openDepositoModal = (row: RincianAbaRow) => {
    setEditDepositoRow(row)
    setPerpanjanganState(null)
    setBungaPerpanjang(null)
    depositoForm.setFieldsValue({
      nomorRekening: row.nomorRekening,
      bungaPa: Number(row.bungaPa),
      jangkaWaktuBulan: Number(row.jangkaWaktuBulan ?? 1),
      tanggalBuka: dayjs(row.tanggalBuka),
    })
    void loadPerpanjangan(row.id)
  }

  const depositoViewOnly =
    editDepositoRow?.status === 'NONAKTIF' ||
    (editDepositoRow != null && !canMutateRow(editDepositoRow))

  const submitPerpanjangan = async () => {
    if (!editDepositoRow || editDepositoRow.status !== 'AKTIF') return
    if (bungaPerpanjang == null || Number.isNaN(Number(bungaPerpanjang))) {
      message.warning('Bunga perpanjangan wajib diisi')
      return
    }
    if (Number(bungaPerpanjang) < 0) {
      message.warning('Bunga tidak boleh negatif')
      return
    }
    if (!perpanjanganState?.canPerpanjang) {
      message.warning(
        'Perpanjangan hanya dapat dilakukan jika tanggal sistem sudah mencapai atau melewati jatuh tempo',
      )
      return
    }
    try {
      setSavingPerpanjangan(true)
      const res = await perpanjangRincianAbaDeposito(editDepositoRow.id, Number(bungaPerpanjang))
      message.success(res.message)
      setEditDepositoRow(res.data)
      setPerpanjanganState(res.perpanjangan)
      setBungaPerpanjang(null)
      await loadDeposito()
    } catch (err) {
      if (err instanceof Error) {
        message.error(err.message)
      }
    } finally {
      setSavingPerpanjangan(false)
    }
  }

  const submitDeposito = async () => {
    if (!editDepositoRow || editDepositoRow.status !== 'AKTIF') return
    try {
      const values = await depositoForm.validateFields()
      setSavingDeposito(true)
      const res = await updateRincianAbaDeposito(editDepositoRow.id, {
        nomorRekening: values.nomorRekening.trim(),
        bungaPa: values.bungaPa,
        jangkaWaktuBulan: Math.trunc(values.jangkaWaktuBulan),
        tanggalBuka: values.tanggalBuka.format('YYYY-MM-DD'),
      })
      message.success(res.message)
      setEditDepositoRow(null)
      depositoForm.resetFields()
      await loadDeposito()
    } catch (err) {
      if (err instanceof Error) {
        message.error(err.message)
      }
    } finally {
      setSavingDeposito(false)
    }
  }

  const leafColumnsDeposito: ColumnsType<RincianAbaDepositoLeaf> = [
    {
      title: 'COA',
      key: 'coa',
      render: (_, leaf) => (
        <span>
          <Text code>{leaf.coaKode}</Text> {leaf.coaNama}
        </span>
      ),
    },
    {
      title: 'Saldo COA',
      dataIndex: 'coaSaldo',
      width: 140,
      align: 'right',
      render: formatRp,
    },
    {
      title: 'Balance',
      key: 'balance',
      width: 140,
      render: (_, leaf) => balanceBadgeDeposito(leaf),
    },
    {
      title: 'Baris',
      key: 'count',
      width: 100,
      render: (_, leaf) => {
        const total = leaf.rows.length
        if (total === 0) return <Text type="secondary">0</Text>
        const aktifCount = leaf.rows.filter((r) => r.status === 'AKTIF').length
        return (
          <Text>
            {total}
            {aktifCount > 0 ? ` (${aktifCount} aktif)` : ''}
          </Text>
        )
      },
    },
  ]

  const rowColumnsDeposito: ColumnsType<RincianAbaRow> = useMemo(() => {
    const cols: ColumnsType<RincianAbaRow> = [
    {
      title: 'No Rek',
      dataIndex: 'nomorRekening',
      width: 140,
    },
    {
      title: 'Nominal',
      dataIndex: 'nominal',
      width: 120,
      align: 'right',
      render: formatRp,
    },
    {
      title: 'Bunga (% p.a.)',
      dataIndex: 'bungaPa',
      width: 110,
      align: 'right',
      render: (v: number) => Number(v).toLocaleString('id-ID', { maximumFractionDigits: 4 }),
    },
    {
      title: 'Jangka Waktu (bln)',
      dataIndex: 'jangkaWaktuBulan',
      width: 120,
      align: 'right',
      render: (v: number | null | undefined) =>
        v == null || Number.isNaN(Number(v)) ? '—' : String(v),
    },
    {
      title: 'Tgl Buka',
      dataIndex: 'tanggalBuka',
      width: 110,
      render: formatDate,
    },
    {
      title: 'Jatuh Tempo',
      dataIndex: 'tanggalJatuhTempo',
      width: 110,
      render: formatDate,
    },
    {
      title: 'Ket Sistem',
      dataIndex: 'keteranganSistem',
      ellipsis: { showTitle: false },
      render: (v: string | null) => renderClampedText(v),
    },
    {
      title: 'Ket User',
      dataIndex: 'keteranganUser',
      ellipsis: { showTitle: false },
      render: (v: string | null) => renderClampedText(v),
    },
    {
      title: 'Status',
      dataIndex: 'status',
      width: 100,
      render: (s: string) =>
        s === 'AKTIF' ? <Tag color="processing">AKTIF</Tag> : <Tag>NONAKTIF</Tag>,
    },
  ]
    if (showKolomCabang) {
      cols.splice(1, 0, {
        title: 'Cabang',
        dataIndex: 'kodeCabang',
        width: 72,
      })
    }
    cols.push({
      title: '',
      key: 'aksi',
      width: 96,
      render: (_, row) => {
        if (row.status === 'AKTIF' && canMutateRow(row)) {
          return (
            <Button
              type="link"
              size="small"
              icon={<EditOutlined />}
              onClick={() => openDepositoModal(row)}
            >
              Edit
            </Button>
          )
        }
        if (row.status === 'NONAKTIF') {
          return (
            <Button
              type="link"
              size="small"
              icon={<HistoryOutlined />}
              onClick={() => openDepositoModal(row)}
            >
              Riwayat
            </Button>
          )
        }
        return null
      },
    })
    return cols
  }, [showKolomCabang, canMutateRow])

  const tabunganContent = (
    <DemandTabContent
      jenisLabel="Tabungan"
      tree={treeTabungan}
      loading={loadingTabungan}
      onReload={() => void loadTabungan()}
      statusFilter={statusFilterTabungan}
      onStatusFilterChange={setStatusFilterTabungan}
      search={searchTabungan}
      onSearchChange={setSearchTabungan}
      filteredLeaves={filteredTabunganLeaves}
      filteredRowCount={filteredTabunganRowCount}
      exportMenu={exportMenuTabungan}
      onEditBunga={openEditBunga}
      cabangFilter={cabangFilter}
      onReset={onResetFilters}
      canMutateRow={canMutateRow}
      showKolomCabang={showKolomCabang}
    />
  )

  const giroContent = (
    <DemandTabContent
      jenisLabel="Giro"
      tree={treeGiro}
      loading={loadingGiro}
      onReload={() => void loadGiro()}
      statusFilter={statusFilterGiro}
      onStatusFilterChange={setStatusFilterGiro}
      search={searchGiro}
      onSearchChange={setSearchGiro}
      filteredLeaves={filteredGiroLeaves}
      filteredRowCount={filteredGiroRowCount}
      exportMenu={exportMenuGiro}
      onEditBunga={openEditBunga}
      cabangFilter={cabangFilter}
      onReset={onResetFilters}
      canMutateRow={canMutateRow}
      showKolomCabang={showKolomCabang}
    />
  )

  const depositoContent = (
    <div>
      {cabangFilter.empty ? (
        <Alert
          type="warning"
          showIcon
          style={{ marginBottom: 16, maxWidth: 720 }}
          message={cabangFilter.emptyMessage}
        />
      ) : null}
      {!treeDeposito?.parentConfigured ? (
        <Alert
          type="warning"
          showIcon
          style={{ marginBottom: 16 }}
          message="Induk Deposito belum diatur"
          description="Atur COA induk Deposito di Master Transaksi → Non Tunai sebelum Rincian ABA Deposito dapat ditampilkan."
        />
      ) : (
        <Paragraph type="secondary" style={{ marginBottom: 12 }}>
          Induk: <Text strong>{treeDeposito.parentCoaLabel ?? '—'}</Text>
          {' · '}
          Penempatan Deposito dibuat lewat Transaksi Ledger Lokal — Debet pada leaf Deposito
          (tidak ada tombol tambah di sini). Pencairan lewat Kredit pada leaf yang sama.
        </Paragraph>
      )}

      <Space wrap style={{ marginBottom: 12 }}>
        {!cabangFilter.empty ? (
          <CabangFilterSelect
            value={cabangFilter.cabang}
            options={cabangFilter.options}
            loading={cabangFilter.loading}
            onChange={cabangFilter.setCabang}
          />
        ) : null}
        <Select
          value={statusFilterDeposito}
          onChange={setStatusFilterDeposito}
          style={{ width: 160 }}
          options={[
            { value: 'SEMUA', label: 'Status: Semua' },
            { value: 'AKTIF', label: 'Status: Aktif' },
            { value: 'NONAKTIF', label: 'Status: Nonaktif' },
          ]}
        />
        <Select
          value={balanceFilterDeposito}
          onChange={setBalanceFilterDeposito}
          style={{ width: 200 }}
          options={[
            { value: 'SEMUA', label: 'Balance: Semua' },
            { value: 'BALANCE', label: 'Balance' },
            { value: 'TIDAK_BALANCE', label: 'Tidak Balance' },
          ]}
        />
        <Input.Search
          allowClear
          placeholder="Cari norek / COA"
          value={searchDeposito}
          onChange={(e) => setSearchDeposito(e.target.value)}
          style={{ width: 260 }}
        />
        <Button
          onClick={() => void loadDeposito()}
          loading={loadingDeposito}
          disabled={cabangFilter.empty}
        >
          Muat ulang
        </Button>
        <Button onClick={onResetFilters} disabled={cabangFilter.empty}>
          Reset
        </Button>
        <Dropdown menu={{ items: exportMenuDeposito }} placement="bottomRight">
          <Button
            icon={<DownloadOutlined />}
            disabled={!treeDeposito?.parentConfigured || cabangFilter.empty}
          >
            Export
          </Button>
        </Dropdown>
      </Space>

      {treeDeposito?.parentConfigured ? (
        <Paragraph type="secondary" style={{ marginBottom: 12 }}>
          {filteredDepositoLeaves.length} COA · {filteredDepositoRowCount} baris sesuai filter
          {statusFilterDeposito !== 'SEMUA' ||
          balanceFilterDeposito !== 'SEMUA' ||
          searchDeposito.trim()
            ? ' (export mengikuti filter aktif)'
            : ''}
          . Balance = jumlah nominal AKTIF slice cabang vs saldo COA slice yang sama.
        </Paragraph>
      ) : null}

      <div className={journalDenseStyles.clampCells}>
        <Table
          rowKey="coaId"
          loading={loadingDeposito}
          dataSource={filteredDepositoLeaves}
          columns={leafColumnsDeposito}
          size="small"
          pagination={{ pageSize: 20, showSizeChanger: true }}
          scroll={{ x: 1100 }}
          locale={{
            emptyText: treeDeposito?.parentConfigured ? (
              <Empty
                image={Empty.PRESENTED_IMAGE_SIMPLE}
                description={
                  <span>
                    Tidak ada leaf/penempatan yang cocok filter.
                    <br />
                    Penempatan Deposito dilakukan lewat Transaksi Ledger Lokal.
                  </span>
                }
              />
            ) : (
              <Empty
                image={Empty.PRESENTED_IMAGE_SIMPLE}
                description="Induk Deposito belum dikonfigurasi."
              />
            ),
          }}
          expandable={{
            rowExpandable: (leaf) => leaf.rows.length > 0,
            expandedRowRender: (leaf) => (
              <div className={journalDenseStyles.root}>
                <Table
                  rowKey="id"
                  size="small"
                  pagination={false}
                  dataSource={leaf.rows}
                  columns={rowColumnsDeposito}
                  scroll={{ x: 1200 }}
                />
              </div>
            ),
          }}
        />
      </div>
    </div>
  )

  return (
    <div>
      <Title level={3} style={{ marginTop: 0 }}>
        Rincian ABA
      </Title>
      <Paragraph type="secondary">
        Rincian rekening ABA per jenis: Tabungan, Giro, dan Deposito.
      </Paragraph>

      <Tabs
        activeKey={activeTab}
        onChange={(key) => {
          const next = key as AbaTabKey
          setActiveTab(next)
          setSearchParams(
            (prev) => {
              const nextParams = new URLSearchParams(prev)
              nextParams.set('tab', next)
              return nextParams
            },
            { replace: true },
          )
        }}
        items={[
          { key: 'tabungan', label: 'Tabungan', children: tabunganContent },
          { key: 'giro', label: 'Giro', children: giroContent },
          { key: 'deposito', label: 'Deposito', children: depositoContent },
        ]}
      />

      <Modal
        title="Ubah Bunga"
        open={editBungaRow != null}
        onCancel={() => {
          setEditBungaRow(null)
          bungaForm.resetFields()
        }}
        onOk={() => void submitBunga()}
        okText="Simpan"
        cancelText="Batal"
        confirmLoading={savingBunga}
        destroyOnClose
      >
        {editBungaRow ? (
          <Paragraph type="secondary" style={{ marginBottom: 12 }}>
            Rekening <Text strong>{editBungaRow.nomorRekening}</Text> · hanya bunga (% p.a.) yang
            dapat diubah.
          </Paragraph>
        ) : null}
        <Form form={bungaForm} layout="vertical">
          <Form.Item
            name="bungaPa"
            label="Bunga (% p.a.)"
            rules={[
              { required: true, message: 'Bunga wajib diisi' },
              {
                type: 'number',
                min: 0,
                message: 'Bunga tidak boleh negatif',
              },
            ]}
          >
            <InputNumber min={0} step={0.01} style={{ width: '100%' }} addonAfter="% p.a." />
          </Form.Item>
        </Form>
      </Modal>

      <Modal
        title={depositoViewOnly ? 'Riwayat Deposito (Nonaktif)' : 'Ubah Deposito'}
        open={editDepositoRow != null}
        onCancel={() => {
          setEditDepositoRow(null)
          setPerpanjanganState(null)
          setBungaPerpanjang(null)
          depositoForm.resetFields()
        }}
        onOk={depositoViewOnly ? undefined : () => void submitDeposito()}
        okText="Simpan"
        cancelText="Batal"
        confirmLoading={savingDeposito}
        destroyOnClose
        width={520}
        footer={
          depositoViewOnly
            ? [
                <Button
                  key="tutup"
                  onClick={() => {
                    setEditDepositoRow(null)
                    setPerpanjanganState(null)
                    setBungaPerpanjang(null)
                    depositoForm.resetFields()
                  }}
                >
                  Tutup
                </Button>,
              ]
            : undefined
        }
      >
        {editDepositoRow ? (
          <Paragraph type="secondary" style={{ marginBottom: 12 }}>
            {depositoViewOnly ? (
              <>
                Penempatan nonaktif — hanya lihat. Nominal{' '}
                <Text strong>{formatRp(editDepositoRow.nominal)}</Text>.
              </>
            ) : (
              <>
                Nominal penempatan tetap{' '}
                <Text strong>{formatRp(editDepositoRow.nominal)}</Text> (tidak diubah di sini).
                Jatuh tempo dihitung ulang dari tanggal buka + jangka waktu (kecuali sudah ada
                perpanjangan).
              </>
            )}
          </Paragraph>
        ) : null}
        <Form form={depositoForm} layout="vertical">
          <Form.Item
            name="nomorRekening"
            label="Nomor Rekening"
            rules={
              depositoViewOnly
                ? undefined
                : [
                    { required: true, message: 'Nomor rekening wajib diisi' },
                    { max: 64, message: 'Nomor rekening maksimal 64 karakter' },
                  ]
            }
          >
            <Input
              maxLength={64}
              placeholder="Nomor rekening deposito"
              disabled={depositoViewOnly}
              readOnly={depositoViewOnly}
            />
          </Form.Item>
          <Form.Item
            name="bungaPa"
            label="Bunga (% p.a.)"
            rules={
              depositoViewOnly
                ? undefined
                : [
                    { required: true, message: 'Bunga wajib diisi' },
                    {
                      type: 'number',
                      min: 0,
                      message: 'Bunga tidak boleh negatif',
                    },
                  ]
            }
          >
            <InputNumber
              min={0}
              step={0.01}
              style={{ width: '100%' }}
              addonAfter="% p.a."
              disabled={depositoViewOnly}
              readOnly={depositoViewOnly}
            />
          </Form.Item>
          <Form.Item
            name="jangkaWaktuBulan"
            label="Jangka Waktu (bulan)"
            rules={
              depositoViewOnly
                ? undefined
                : [
                    { required: true, message: 'Jangka waktu wajib diisi' },
                    {
                      type: 'number',
                      min: 1,
                      message: 'Jangka waktu minimal 1 bulan',
                    },
                  ]
            }
          >
            <InputNumber
              min={1}
              step={1}
              precision={0}
              style={{ width: '100%' }}
              addonAfter="bln"
              disabled={depositoViewOnly}
              readOnly={depositoViewOnly}
            />
          </Form.Item>
          <Form.Item
            name="tanggalBuka"
            label="Tanggal Buka"
            rules={
              depositoViewOnly
                ? undefined
                : [{ required: true, message: 'Tanggal buka wajib diisi' }]
            }
          >
            <DatePicker
              format="DD/MM/YYYY"
              style={{ width: '100%' }}
              allowClear={false}
              disabled={depositoViewOnly}
              open={depositoViewOnly ? false : undefined}
            />
          </Form.Item>
          <Form.Item label="Jatuh Tempo">
            <Input
              readOnly
              value={
                (perpanjanganState?.items.length ?? 0) > 0 && editDepositoRow?.tanggalJatuhTempo
                  ? formatDate(editDepositoRow.tanggalJatuhTempo)
                  : computeJatuhTempoPreview(watchedTanggalBuka, watchedJangka)
              }
            />
          </Form.Item>
        </Form>

        {!depositoViewOnly ? (
          <div
            style={{
              marginTop: 8,
              padding: '10px 12px',
              border: '1px solid #d9d9d9',
              borderRadius: 6,
              background: '#fafafa',
            }}
          >
            <Text strong style={{ fontSize: 13 }}>
              Perpanjang ke {perpanjanganState?.nextUrutan ?? 1}x
              {bungaPerpanjang != null && !Number.isNaN(Number(bungaPerpanjang))
                ? ` · ${Number(bungaPerpanjang).toLocaleString('id-ID', {
                    maximumFractionDigits: 4,
                  })}%`
                : ''}
            </Text>
            <Paragraph type="secondary" style={{ margin: '4px 0 8px', fontSize: 12 }}>
              JKW mengikuti tenor awal
              {perpanjanganState?.jangkaWaktuBulan != null
                ? ` (${perpanjanganState.jangkaWaktuBulan} bln)`
                : ''}
              . Tombol aktif jika tanggal sistem ≥ JTO
              {perpanjanganState?.tanggalJatuhTempo
                ? ` (${formatDate(perpanjanganState.tanggalJatuhTempo)})`
                : ''}
              .
            </Paragraph>
            <Space wrap size={8} style={{ width: '100%' }}>
              <InputNumber
                min={0}
                step={0.01}
                value={bungaPerpanjang}
                onChange={(v) => setBungaPerpanjang(typeof v === 'number' ? v : null)}
                placeholder="Bunga perpanjangan"
                addonAfter="% p.a."
                style={{ width: 200 }}
                size="small"
              />
              <Button
                type="primary"
                size="small"
                loading={savingPerpanjangan}
                disabled={
                  loadingPerpanjangan ||
                  savingPerpanjangan ||
                  !perpanjanganState?.canPerpanjang ||
                  bungaPerpanjang == null
                }
                onClick={() => void submitPerpanjangan()}
              >
                Perpanjang
              </Button>
            </Space>
          </div>
        ) : null}

        <div
          style={{
            marginTop: 10,
            maxHeight: 140,
            overflowY: 'auto',
            border: '1px solid #f0f0f0',
            borderRadius: 6,
            padding: '6px 8px',
            fontSize: 12,
            lineHeight: 1.35,
          }}
        >
          {loadingPerpanjangan ? (
            <Text type="secondary" style={{ fontSize: 12 }}>
              Memuat riwayat perpanjangan…
            </Text>
          ) : !perpanjanganState?.items.length ? (
            <Text type="secondary" style={{ fontSize: 12 }}>
              Belum ada riwayat perpanjangan.
            </Text>
          ) : (
            perpanjanganState.items.map((item) => (
              <div
                key={item.id}
                style={{
                  display: 'grid',
                  gridTemplateColumns: '96px 1fr 1fr 48px',
                  gap: 6,
                  padding: '3px 0',
                  borderBottom: '1px solid #f5f5f5',
                }}
              >
                <Text style={{ fontSize: 12 }}>Perpanjangan {item.urutan}</Text>
                <Text style={{ fontSize: 12 }}>{formatDate(item.tanggalJtoAwal)}</Text>
                <Text style={{ fontSize: 12 }}>{formatDate(item.tanggalJtoBaru)}</Text>
                <Text style={{ fontSize: 12, textAlign: 'right' }}>
                  {Number(item.bungaPa).toLocaleString('id-ID', { maximumFractionDigits: 4 })}%
                </Text>
              </div>
            ))
          )}
        </div>
      </Modal>
    </div>
  )
}
