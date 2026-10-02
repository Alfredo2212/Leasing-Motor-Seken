import { useEffect, useState } from 'react'
import { App, Button, Space, Table, Tag, Typography } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { useNavigate } from 'react-router-dom'
import { listPending, type OtorisasiListItem } from '../api/otorisasi'

const { Title, Text } = Typography

function formatRp(n: number | null | undefined) {
  if (n == null) return '-'
  return n.toLocaleString('id-ID')
}

function formatDt(iso: string | null | undefined) {
  if (!iso) return '-'
  try {
    return new Date(iso).toLocaleString('id-ID')
  } catch {
    return iso
  }
}

export function OtorisasiPendingPage() {
  const { message } = App.useApp()
  const navigate = useNavigate()
  const [rows, setRows] = useState<OtorisasiListItem[]>([])
  const [loading, setLoading] = useState(false)

  const load = async () => {
    setLoading(true)
    try {
      setRows(await listPending())
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat pending')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
  }, [])

  const columns: ColumnsType<OtorisasiListItem> = [
    { title: 'ID', dataIndex: 'id', width: 70 },
    { title: 'Jenis', dataIndex: 'jenis', width: 160 },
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
      render: (v: number | null) => formatRp(v),
    },
    { title: 'Pengaju', dataIndex: 'pengajuNama', render: (v) => v ?? '-' },
    { title: 'Assignee', dataIndex: 'assigneeNama', render: (v) => v ?? '-' },
    {
      title: 'Diajukan',
      dataIndex: 'createdAt',
      width: 160,
      render: (v: string) => formatDt(v),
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
        Antrian menunggu otorisasi. Pengaju dan tukang otor melihat daftar yang sama — pilih baris
        untuk memeriksa detail sebelum putusan.
      </Text>
      <div style={{ marginTop: 16, marginBottom: 12 }}>
        <Space>
          <Button onClick={() => void load()} loading={loading}>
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
