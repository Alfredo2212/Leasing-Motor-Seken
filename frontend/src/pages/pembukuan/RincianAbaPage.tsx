import { DownloadOutlined, EditOutlined } from '@ant-design/icons'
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
import { useEffect, useMemo, useState } from 'react'
import {
  fetchRincianAbaDeposito,
  fetchRincianAbaGiro,
  fetchRincianAbaTabungan,
  updateRincianAbaBunga,
  updateRincianAbaDeposito,
  type RincianAbaDepositoLeaf,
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
  formatBalanceLabel,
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

/** Badge Balance demand-deposit — shared by Tabungan & Giro. */
function balanceBadgeDemand(leaf: RincianAbaDemandLeaf) {
  const label = formatBalanceLabel(leaf)
  if (label === '—') {
    return <Text type="secondary">—</Text>
  }
  if (label === 'Balance!') {
    return <Tag color="success">Balance!</Tag>
  }
  return <Tag color="error">{label}</Tag>
}

function balanceBadgeDeposito(leaf: RincianAbaDepositoLeaf) {
  const label = formatDepositoBalanceLabel(leaf)
  if (label === 'Balance!') {
    return <Tag color="success">Balance!</Tag>
  }
  return <Tag color="error">{label}</Tag>
}

/** Filter status + balance + search (AND). Search norek mengacu ke baris setelah filter status. */
function filterLeaves<T extends { coaKode: string; coaNama: string; balance: boolean | null; rows: RincianAbaRow[] }>(
  leaves: T[],
  statusFilter: StatusFilter,
  balanceFilter: BalanceFilter,
  search: string,
): T[] {
  const q = search.trim().toLowerCase()

  return leaves
    .map((leaf) => {
      const rows =
        statusFilter === 'SEMUA'
          ? leaf.rows
          : leaf.rows.filter((r) => r.status === statusFilter)
      return { ...leaf, rows }
    })
    .filter((leaf) => {
      if (statusFilter === 'AKTIF' || statusFilter === 'NONAKTIF') {
        if (leaf.rows.length === 0) return false
      }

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

/** Kolom leaf demand-deposit — shared by Tabungan & Giro. */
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
      title: 'Balance',
      key: 'balance',
      width: 140,
      render: (_, leaf) => balanceBadgeDemand(leaf),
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
function demandRowColumns(onEditBunga: (row: RincianAbaRow) => void): ColumnsType<RincianAbaRow> {
  return [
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
    {
      title: '',
      key: 'aksi',
      width: 88,
      render: (_, row) =>
        row.status === 'AKTIF' ? (
          <Button
            type="link"
            size="small"
            icon={<EditOutlined />}
            onClick={() => onEditBunga(row)}
          >
            Bunga
          </Button>
        ) : null,
    },
  ]
}

type DemandTabContentProps = {
  jenisLabel: DemandJenisLabel
  tree: RincianAbaDemandTree | null
  loading: boolean
  onReload: () => void
  statusFilter: StatusFilter
  onStatusFilterChange: (v: StatusFilter) => void
  balanceFilter: BalanceFilter
  onBalanceFilterChange: (v: BalanceFilter) => void
  search: string
  onSearchChange: (v: string) => void
  filteredLeaves: RincianAbaDemandLeaf[]
  filteredRowCount: number
  exportMenu: MenuProps['items']
  onEditBunga: (row: RincianAbaRow) => void
}

/** Panel tree demand-deposit — shared by Tabungan & Giro. */
function DemandTabContent({
  jenisLabel,
  tree,
  loading,
  onReload,
  statusFilter,
  onStatusFilterChange,
  balanceFilter,
  onBalanceFilterChange,
  search,
  onSearchChange,
  filteredLeaves,
  filteredRowCount,
  exportMenu,
  onEditBunga,
}: DemandTabContentProps) {
  const leafColumns = useMemo(() => demandLeafColumns(), [])
  const rowColumns = useMemo(() => demandRowColumns(onEditBunga), [onEditBunga])

  return (
    <div>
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
        <Select
          value={balanceFilter}
          onChange={onBalanceFilterChange}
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
          value={search}
          onChange={(e) => onSearchChange(e.target.value)}
          style={{ width: 260 }}
        />
        <Button onClick={onReload} loading={loading}>
          Muat ulang
        </Button>
        <Dropdown menu={{ items: exportMenu }} placement="bottomRight">
          <Button icon={<DownloadOutlined />} disabled={!tree?.parentConfigured}>
            Export
          </Button>
        </Dropdown>
      </Space>

      {tree?.parentConfigured ? (
        <Paragraph type="secondary" style={{ marginBottom: 12 }}>
          {filteredLeaves.length} COA · {filteredRowCount} baris sesuai filter
          {statusFilter !== 'SEMUA' || balanceFilter !== 'SEMUA' || search.trim()
            ? ' (export mengikuti filter aktif)'
            : ''}
          .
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

export function RincianAbaPage() {
  const { message } = App.useApp()
  const [activeTab, setActiveTab] = useState<AbaTabKey>('tabungan')

  const [loadingTabungan, setLoadingTabungan] = useState(false)
  const [treeTabungan, setTreeTabungan] = useState<RincianAbaDemandTree | null>(null)
  const [statusFilterTabungan, setStatusFilterTabungan] = useState<StatusFilter>('SEMUA')
  const [balanceFilterTabungan, setBalanceFilterTabungan] = useState<BalanceFilter>('SEMUA')
  const [searchTabungan, setSearchTabungan] = useState('')

  const [loadingGiro, setLoadingGiro] = useState(false)
  const [treeGiro, setTreeGiro] = useState<RincianAbaDemandTree | null>(null)
  const [statusFilterGiro, setStatusFilterGiro] = useState<StatusFilter>('SEMUA')
  const [balanceFilterGiro, setBalanceFilterGiro] = useState<BalanceFilter>('SEMUA')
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

  const loadTabungan = async () => {
    setLoadingTabungan(true)
    try {
      setTreeTabungan(await fetchRincianAbaTabungan())
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat Rincian ABA Tabungan')
    } finally {
      setLoadingTabungan(false)
    }
  }

  const loadGiro = async () => {
    setLoadingGiro(true)
    try {
      setTreeGiro(await fetchRincianAbaGiro())
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat Rincian ABA Giro')
    } finally {
      setLoadingGiro(false)
    }
  }

  const loadDeposito = async () => {
    setLoadingDeposito(true)
    try {
      setTreeDeposito(await fetchRincianAbaDeposito())
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat Rincian ABA Deposito')
    } finally {
      setLoadingDeposito(false)
    }
  }

  useEffect(() => {
    void loadTabungan()
    void loadGiro()
    void loadDeposito()
    // eslint-disable-next-line react-hooks/exhaustive-deps -- muat awal sekali
  }, [])

  const filteredTabunganLeaves = useMemo(
    () =>
      filterLeaves(
        treeTabungan?.leaves ?? [],
        statusFilterTabungan,
        balanceFilterTabungan,
        searchTabungan,
      ),
    [treeTabungan, statusFilterTabungan, balanceFilterTabungan, searchTabungan],
  )

  const filteredTabunganRowCount = useMemo(
    () => buildRincianAbaDemandExportRows(filteredTabunganLeaves).length,
    [filteredTabunganLeaves],
  )

  const filteredGiroLeaves = useMemo(
    () =>
      filterLeaves(treeGiro?.leaves ?? [], statusFilterGiro, balanceFilterGiro, searchGiro),
    [treeGiro, statusFilterGiro, balanceFilterGiro, searchGiro],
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
        balanceFilterDeposito,
        searchDeposito,
      ),
    [treeDeposito, statusFilterDeposito, balanceFilterDeposito, searchDeposito],
  )

  const filteredDepositoRowCount = useMemo(
    () => buildRincianAbaDepositoExportRows(filteredDepositoLeaves).length,
    [filteredDepositoLeaves],
  )

  const exportMenuTabungan: MenuProps['items'] = [
    {
      key: 'excel',
      label: 'Export Excel',
      onClick: () => {
        if (!treeTabungan?.parentConfigured) {
          message.warning('Induk Tabungan belum diatur')
          return
        }
        try {
          exportRincianAbaTabunganExcel(
            filteredTabunganLeaves,
            {
              status: statusFilterTabungan,
              balance: balanceFilterTabungan,
              search: searchTabungan,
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
      onClick: () => {
        if (!treeTabungan?.parentConfigured) {
          message.warning('Induk Tabungan belum diatur')
          return
        }
        try {
          exportRincianAbaTabunganPdf(
            filteredTabunganLeaves,
            {
              status: statusFilterTabungan,
              balance: balanceFilterTabungan,
              search: searchTabungan,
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
      onClick: () => {
        if (!treeGiro?.parentConfigured) {
          message.warning('Induk Giro belum diatur')
          return
        }
        try {
          exportRincianAbaGiroExcel(
            filteredGiroLeaves,
            {
              status: statusFilterGiro,
              balance: balanceFilterGiro,
              search: searchGiro,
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
      onClick: () => {
        if (!treeGiro?.parentConfigured) {
          message.warning('Induk Giro belum diatur')
          return
        }
        try {
          exportRincianAbaGiroPdf(
            filteredGiroLeaves,
            {
              status: statusFilterGiro,
              balance: balanceFilterGiro,
              search: searchGiro,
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
      onClick: () => {
        if (!treeDeposito?.parentConfigured) {
          message.warning('Induk Deposito belum diatur')
          return
        }
        try {
          exportRincianAbaDepositoExcel(
            filteredDepositoLeaves,
            {
              status: statusFilterDeposito,
              balance: balanceFilterDeposito,
              search: searchDeposito,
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
      onClick: () => {
        if (!treeDeposito?.parentConfigured) {
          message.warning('Induk Deposito belum diatur')
          return
        }
        try {
          exportRincianAbaDepositoPdf(
            filteredDepositoLeaves,
            {
              status: statusFilterDeposito,
              balance: balanceFilterDeposito,
              search: searchDeposito,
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

  const openEditDeposito = (row: RincianAbaRow) => {
    if (row.status !== 'AKTIF') {
      message.warning('Hanya Deposito AKTIF yang dapat diubah')
      return
    }
    setEditDepositoRow(row)
    depositoForm.setFieldsValue({
      nomorRekening: row.nomorRekening,
      bungaPa: Number(row.bungaPa),
      jangkaWaktuBulan: Number(row.jangkaWaktuBulan ?? 1),
      tanggalBuka: dayjs(row.tanggalBuka),
    })
  }

  const submitDeposito = async () => {
    if (!editDepositoRow) return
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

  const rowColumnsDeposito: ColumnsType<RincianAbaRow> = [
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
    {
      title: '',
      key: 'aksi',
      width: 80,
      render: (_, row) =>
        row.status === 'AKTIF' ? (
          <Button
            type="link"
            size="small"
            icon={<EditOutlined />}
            onClick={() => openEditDeposito(row)}
          >
            Edit
          </Button>
        ) : null,
    },
  ]

  const tabunganContent = (
    <DemandTabContent
      jenisLabel="Tabungan"
      tree={treeTabungan}
      loading={loadingTabungan}
      onReload={() => void loadTabungan()}
      statusFilter={statusFilterTabungan}
      onStatusFilterChange={setStatusFilterTabungan}
      balanceFilter={balanceFilterTabungan}
      onBalanceFilterChange={setBalanceFilterTabungan}
      search={searchTabungan}
      onSearchChange={setSearchTabungan}
      filteredLeaves={filteredTabunganLeaves}
      filteredRowCount={filteredTabunganRowCount}
      exportMenu={exportMenuTabungan}
      onEditBunga={openEditBunga}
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
      balanceFilter={balanceFilterGiro}
      onBalanceFilterChange={setBalanceFilterGiro}
      search={searchGiro}
      onSearchChange={setSearchGiro}
      filteredLeaves={filteredGiroLeaves}
      filteredRowCount={filteredGiroRowCount}
      exportMenu={exportMenuGiro}
      onEditBunga={openEditBunga}
    />
  )

  const depositoContent = (
    <div>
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
        <Button onClick={() => void loadDeposito()} loading={loadingDeposito}>
          Muat ulang
        </Button>
        <Dropdown menu={{ items: exportMenuDeposito }} placement="bottomRight">
          <Button icon={<DownloadOutlined />} disabled={!treeDeposito?.parentConfigured}>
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
          . Balance = jumlah nominal AKTIF vs saldo COA.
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
        onChange={(key) => setActiveTab(key as AbaTabKey)}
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
        title="Ubah Deposito"
        open={editDepositoRow != null}
        onCancel={() => {
          setEditDepositoRow(null)
          depositoForm.resetFields()
        }}
        onOk={() => void submitDeposito()}
        okText="Simpan"
        cancelText="Batal"
        confirmLoading={savingDeposito}
        destroyOnClose
        width={520}
      >
        {editDepositoRow ? (
          <Paragraph type="secondary" style={{ marginBottom: 12 }}>
            Nominal penempatan tetap{' '}
            <Text strong>{formatRp(editDepositoRow.nominal)}</Text> (tidak diubah di sini). Jatuh
            tempo dihitung ulang dari tanggal buka + jangka waktu.
          </Paragraph>
        ) : null}
        <Form form={depositoForm} layout="vertical">
          <Form.Item
            name="nomorRekening"
            label="Nomor Rekening"
            rules={[
              { required: true, message: 'Nomor rekening wajib diisi' },
              { max: 64, message: 'Nomor rekening maksimal 64 karakter' },
            ]}
          >
            <Input maxLength={64} placeholder="Nomor rekening deposito" />
          </Form.Item>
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
          <Form.Item
            name="jangkaWaktuBulan"
            label="Jangka Waktu (bulan)"
            rules={[
              { required: true, message: 'Jangka waktu wajib diisi' },
              {
                type: 'number',
                min: 1,
                message: 'Jangka waktu minimal 1 bulan',
              },
            ]}
          >
            <InputNumber min={1} step={1} precision={0} style={{ width: '100%' }} addonAfter="bln" />
          </Form.Item>
          <Form.Item
            name="tanggalBuka"
            label="Tanggal Buka"
            rules={[{ required: true, message: 'Tanggal buka wajib diisi' }]}
          >
            <DatePicker format="DD/MM/YYYY" style={{ width: '100%' }} allowClear={false} />
          </Form.Item>
          <Form.Item label="Jatuh Tempo">
            <Input
              readOnly
              value={computeJatuhTempoPreview(watchedTanggalBuka, watchedJangka)}
            />
          </Form.Item>
        </Form>
      </Modal>
    </div>
  )
}
