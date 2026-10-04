import { DownloadOutlined, EditOutlined } from '@ant-design/icons'
import {
  Alert,
  App,
  Button,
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
import dayjs from 'dayjs'
import { useEffect, useMemo, useState } from 'react'
import {
  fetchRincianAbaTabungan,
  updateRincianAbaBunga,
  type RincianAbaRow,
  type RincianAbaTabunganLeaf,
  type RincianAbaTabunganTree,
} from '../../api/rincianAba'
import { renderClampedText } from '../../components/table/ClampedText'
import journalDenseStyles from '../../components/table/journalDenseTable.module.css'
import {
  buildRincianAbaTabunganExportRows,
  exportRincianAbaTabunganExcel,
  exportRincianAbaTabunganPdf,
  formatBalanceLabel,
} from '../../utils/rincianAbaExport'

const { Title, Paragraph, Text } = Typography

type StatusFilter = 'SEMUA' | 'AKTIF' | 'NONAKTIF'
type BalanceFilter = 'SEMUA' | 'BALANCE' | 'TIDAK_BALANCE'

function formatRp(n: number | null | undefined) {
  if (n == null || Number.isNaN(Number(n))) return '—'
  return `Rp ${Number(n).toLocaleString('id-ID')}`
}

function formatDate(iso: string | null | undefined) {
  if (!iso) return '—'
  const d = dayjs(iso)
  return d.isValid() ? d.format('DD/MM/YYYY') : iso
}

function balanceBadge(leaf: RincianAbaTabunganLeaf) {
  const label = formatBalanceLabel(leaf)
  if (label === '—') {
    return <Text type="secondary">—</Text>
  }
  if (label === 'Balance!') {
    return <Tag color="success">Balance!</Tag>
  }
  return <Tag color="error">{label}</Tag>
}

/** Filter status + balance + search (AND). Search norek mengacu ke baris setelah filter status. */
function filterTabunganLeaves(
  leaves: RincianAbaTabunganLeaf[],
  statusFilter: StatusFilter,
  balanceFilter: BalanceFilter,
  search: string,
): RincianAbaTabunganLeaf[] {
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

function PlaceholderTab({ name }: { name: string }) {
  return (
    <Empty
      image={Empty.PRESENTED_IMAGE_SIMPLE}
      description={<Text type="secondary">{name} — Segera hadir</Text>}
    />
  )
}

export function RincianAbaPage() {
  const { message } = App.useApp()
  const [loading, setLoading] = useState(false)
  const [saving, setSaving] = useState(false)
  const [tree, setTree] = useState<RincianAbaTabunganTree | null>(null)
  const [statusFilter, setStatusFilter] = useState<StatusFilter>('SEMUA')
  const [balanceFilter, setBalanceFilter] = useState<BalanceFilter>('SEMUA')
  const [search, setSearch] = useState('')
  const [editRow, setEditRow] = useState<RincianAbaRow | null>(null)
  const [form] = Form.useForm<{ bungaPa: number }>()

  const load = async () => {
    setLoading(true)
    try {
      setTree(await fetchRincianAbaTabungan())
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat Rincian ABA')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
  }, [])

  const filteredLeaves = useMemo(
    () => filterTabunganLeaves(tree?.leaves ?? [], statusFilter, balanceFilter, search),
    [tree, statusFilter, balanceFilter, search],
  )

  const filteredRowCount = useMemo(
    () => buildRincianAbaTabunganExportRows(filteredLeaves).length,
    [filteredLeaves],
  )

  const exportMenu: MenuProps['items'] = [
    {
      key: 'excel',
      label: 'Export Excel',
      onClick: () => {
        if (!tree?.parentConfigured) {
          message.warning('Induk Tabungan belum diatur')
          return
        }
        try {
          exportRincianAbaTabunganExcel(
            filteredLeaves,
            { status: statusFilter, balance: balanceFilter, search },
            { parentLabel: tree.parentCoaLabel },
          )
          message.success(
            filteredRowCount === 0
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
        if (!tree?.parentConfigured) {
          message.warning('Induk Tabungan belum diatur')
          return
        }
        try {
          exportRincianAbaTabunganPdf(
            filteredLeaves,
            { status: statusFilter, balance: balanceFilter, search },
            { parentLabel: tree.parentCoaLabel },
          )
          message.success(
            filteredRowCount === 0
              ? 'PDF diunduh (tidak ada baris sesuai filter)'
              : 'PDF Rincian ABA Tabungan berhasil diunduh',
          )
        } catch (err) {
          message.error(err instanceof Error ? err.message : 'Gagal export PDF')
        }
      },
    },
  ]

  const openEdit = (row: RincianAbaRow) => {
    setEditRow(row)
    form.setFieldsValue({ bungaPa: Number(row.bungaPa) })
  }

  const submitBunga = async () => {
    if (!editRow) return
    try {
      const values = await form.validateFields()
      setSaving(true)
      const res = await updateRincianAbaBunga(editRow.id, values.bungaPa)
      message.success(res.message)
      setEditRow(null)
      form.resetFields()
      await load()
    } catch (err) {
      if (err instanceof Error) {
        message.error(err.message)
      }
    } finally {
      setSaving(false)
    }
  }

  const leafColumns: ColumnsType<RincianAbaTabunganLeaf> = [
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
      render: (_, leaf) => balanceBadge(leaf),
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

  const rowColumns: ColumnsType<RincianAbaRow> = [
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
      render: (_, row) => (
        <Button type="link" size="small" icon={<EditOutlined />} onClick={() => openEdit(row)}>
          Bunga
        </Button>
      ),
    },
  ]

  const tabunganContent = (
    <div>
      {!tree?.parentConfigured ? (
        <Alert
          type="warning"
          showIcon
          style={{ marginBottom: 16 }}
          message="Induk Tabungan belum diatur"
          description="Atur COA induk Tabungan di Master Transaksi → Non Tunai sebelum Rincian ABA Tabungan dapat ditampilkan."
        />
      ) : (
        <Paragraph type="secondary" style={{ marginBottom: 12 }}>
          Induk:{' '}
          <Text strong>{tree.parentCoaLabel ?? '—'}</Text>
          {' · '}
          Rekening dibuka/ditutup lewat Transaksi Ledger Lokal (tidak ada tombol tambah di sini).
        </Paragraph>
      )}

      <Space wrap style={{ marginBottom: 12 }}>
        <Select
          value={statusFilter}
          onChange={setStatusFilter}
          style={{ width: 160 }}
          options={[
            { value: 'SEMUA', label: 'Status: Semua' },
            { value: 'AKTIF', label: 'Status: Aktif' },
            { value: 'NONAKTIF', label: 'Status: Nonaktif' },
          ]}
        />
        <Select
          value={balanceFilter}
          onChange={setBalanceFilter}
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
          onChange={(e) => setSearch(e.target.value)}
          style={{ width: 260 }}
        />
        <Button onClick={() => void load()} loading={loading}>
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
                description="Induk Tabungan belum dikonfigurasi."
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

  return (
    <div>
      <Title level={3} style={{ marginTop: 0 }}>
        Rincian ABA
      </Title>
      <Paragraph type="secondary">
        Rincian rekening ABA per jenis. Tabungan aktif di v1; Giro & Deposito menyusul.
      </Paragraph>

      <Tabs
        items={[
          { key: 'tabungan', label: 'Tabungan', children: tabunganContent },
          { key: 'giro', label: 'Giro', children: <PlaceholderTab name="Giro" /> },
          { key: 'deposito', label: 'Deposito', children: <PlaceholderTab name="Deposito" /> },
        ]}
      />

      <Modal
        title="Ubah Bunga"
        open={editRow != null}
        onCancel={() => {
          setEditRow(null)
          form.resetFields()
        }}
        onOk={() => void submitBunga()}
        okText="Simpan"
        cancelText="Batal"
        confirmLoading={saving}
        destroyOnClose
      >
        {editRow ? (
          <Paragraph type="secondary" style={{ marginBottom: 12 }}>
            Rekening <Text strong>{editRow.nomorRekening}</Text> · hanya bunga (% p.a.) yang dapat
            diubah.
          </Paragraph>
        ) : null}
        <Form form={form} layout="vertical">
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
    </div>
  )
}
