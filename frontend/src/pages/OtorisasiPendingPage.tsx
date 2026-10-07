import { useCallback, useState } from 'react'
import { App, Button, Space, Table, Tag, Typography } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { useNavigate } from 'react-router-dom'
import {
  listPending,
  type OtorisasiListItem,
  type OtorisasiListQuery,
} from '../api/otorisasi'
import { OtorisasiListFilterBar } from '../components/otorisasi/OtorisasiListFilterBar'
import {
  formatOtorisasiDt,
  formatOtorisasiRp,
  jenisOtorisasiLabel,
} from '../components/otorisasi/otorisasiUi'

const { Title, Text } = Typography

export function OtorisasiPendingPage() {
  const { message } = App.useApp()
  const navigate = useNavigate()
  const [rows, setRows] = useState<OtorisasiListItem[]>([])
  const [loading, setLoading] = useState(false)
  const [query, setQuery] = useState<OtorisasiListQuery | null>(null)

  const load = useCallback(
    async (q: OtorisasiListQuery) => {
      setLoading(true)
      try {
        setRows(await listPending(q))
        setQuery(q)
      } catch (err) {
        message.error(err instanceof Error ? err.message : 'Gagal memuat pending')
      } finally {
        setLoading(false)
      }
    },
    [message],
  )

  const columns: ColumnsType<OtorisasiListItem> = [
    { title: 'ID', dataIndex: 'id', width: 70 },
    {
      title: 'Jenis',
      dataIndex: 'jenis',
      width: 160,
      render: (v: string) => jenisOtorisasiLabel(v),
    },
    {
      title: 'Status',
      dataIndex: 'status',
      width: 140,
      render: (v: string) => <Tag color="processing">{v}</Tag>,
    },
    { title: 'No. Ref', dataIndex: 'noReferensiInternal', render: (v) => v ?? '-' },
    {
      title: 'Plafon',
      dataIndex: 'plafon',
      width: 120,
      align: 'right',
      render: (v: number | null) => formatOtorisasiRp(v),
    },
    { title: 'Pengaju', dataIndex: 'pengajuNama', render: (v) => v ?? '-' },
    { title: 'Assignee', dataIndex: 'assigneeNama', render: (v) => v ?? '-' },
    {
      title: 'Diajukan',
      dataIndex: 'createdAt',
      width: 160,
      render: (v: string) => formatOtorisasiDt(v),
    },
    {
      title: 'Aksi',
      key: 'aksi',
      width: 100,
      render: (_, row) => (
        <Button type="primary" size="small" onClick={() => navigate(`/otorisasi/pending/${row.id}`)}>
          Detail
        </Button>
      ),
    },
  ]

  return (
    <div style={{ padding: 24 }}>
      <Title level={3} style={{ marginTop: 0 }}>
        Otorisasi Pending
      </Title>
      <Text type="secondary">
        Antrian menunggu otorisasi. Default filter: diajukan hari ini (jam server). Sesuaikan rentang
        tanggal bila perlu.
      </Text>

      <OtorisasiListFilterBar mode="pending" loading={loading} onApply={(q) => void load(q)} />

      <div style={{ marginTop: 12, marginBottom: 12 }}>
        <Space>
          <Button
            onClick={() => query && void load(query)}
            loading={loading}
            disabled={!query}
          >
            Muat ulang
          </Button>
        </Space>
      </div>
      <Table
        rowKey="id"
        loading={loading}
        columns={columns}
        dataSource={rows}
        pagination={{ pageSize: 20 }}
      />
    </div>
  )
}
