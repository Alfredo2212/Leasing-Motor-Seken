import { useEffect, useState } from 'react'
import { App, Button, Modal, Space, Table, Tag, Typography } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { useNavigate } from 'react-router-dom'
import {
  getOtorisasiDetail,
  listInbox,
  listOutbox,
  type OtorisasiDetail,
  type OtorisasiListItem,
} from '../api/otorisasi'

const { Title, Text, Paragraph } = Typography

type Mode = 'inbox' | 'outbox'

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

function statusColor(status: string) {
  switch (status) {
    case 'DISETUJUI':
      return 'success'
    case 'DITOLAK':
      return 'error'
    case 'REVISI':
      return 'warning'
    case 'DIBATALKAN':
      return 'default'
    default:
      return 'processing'
  }
}

export function OtorisasiHistoryPage({ mode }: { mode: Mode }) {
  const { message } = App.useApp()
  const navigate = useNavigate()
  const [rows, setRows] = useState<OtorisasiListItem[]>([])
  const [loading, setLoading] = useState(false)
  const [detail, setDetail] = useState<OtorisasiDetail | null>(null)
  const [detailOpen, setDetailOpen] = useState(false)

  const load = async () => {
    setLoading(true)
    try {
      setRows(mode === 'inbox' ? await listInbox() : await listOutbox())
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat riwayat')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
  }, [mode])

  const openDetail = async (id: number) => {
    try {
      const d = await getOtorisasiDetail(id)
      setDetail(d)
      setDetailOpen(true)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat detail')
    }
  }

  const columns: ColumnsType<OtorisasiListItem> = [
    { title: 'ID', dataIndex: 'id', width: 70 },
    { title: 'Jenis', dataIndex: 'jenis', width: 160 },
    {
      title: 'Status',
      dataIndex: 'status',
      width: 130,
      render: (v: string) => <Tag color={statusColor(v)}>{v}</Tag>,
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
      title: 'Diputus',
      dataIndex: 'decidedAt',
      width: 160,
      render: (v: string | null) => formatDt(v),
    },
    {
      title: 'Aksi',
      key: 'aksi',
      width: 100,
      render: (_, row) => (
        <Button size="small" onClick={() => void openDetail(row.id)}>
          Detail
        </Button>
      ),
    },
  ]

  const title = mode === 'inbox' ? 'Inbox Otorisasi' : 'Outbox Otorisasi'
  const subtitle =
    mode === 'inbox'
      ? 'Riwayat otorisasi yang pernah Anda putuskan sebagai tukang otor.'
      : 'Riwayat permintaan otorisasi yang pernah Anda ajukan.'

  return (
    <div style={{ padding: 24 }}>
      <Title level={3} style={{ marginTop: 0 }}>
        {title}
      </Title>
      <Text type="secondary">{subtitle}</Text>
      <div style={{ marginTop: 16, marginBottom: 12 }}>
        <Space>
          <Button onClick={() => void load()} loading={loading}>
            Muat ulang
          </Button>
          <Button type="link" onClick={() => navigate('/otorisasi/pending')}>
            Ke Otorisasi Pending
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

      <Modal
        title={`Detail otorisasi #${detail?.id ?? ''}`}
        open={detailOpen}
        onCancel={() => setDetailOpen(false)}
        footer={null}
        width={640}
        destroyOnClose
      >
        {detail && (
          <>
            <Paragraph>
              <Text strong>Jenis:</Text> {detail.jenis} · <Text strong>Status:</Text>{' '}
              <Tag color={statusColor(detail.status)}>{detail.status}</Tag> ·{' '}
              <Text strong>Jalur:</Text> {detail.jalur}
            </Paragraph>
            <Paragraph>
              <Text strong>Referensi:</Text> {detail.noReferensiInternal ?? '-'} ·{' '}
              {detail.debtorNama ?? '-'} · plafon {formatRp(detail.plafon)}
            </Paragraph>
            <Paragraph>
              <Text strong>Pengaju:</Text> {detail.pengajuNama ?? '-'} ·{' '}
              <Text strong>Assignee:</Text> {detail.assigneeNama ?? '-'}
            </Paragraph>
            {detail.keterangan && (
              <Paragraph>
                <Text strong>Keterangan:</Text> {detail.keterangan}
              </Paragraph>
            )}
            <Paragraph type="secondary">
              Snapshot: {detail.snapshotRingkas ?? '(kosong)'}
            </Paragraph>
            {detail.timeline?.length > 0 && (
              <div style={{ marginTop: 12 }}>
                <Text strong>Timeline</Text>
                <ul style={{ marginTop: 8 }}>
                  {detail.timeline.map((s) => (
                    <li key={s.key}>
                      {s.label}
                      {s.state !== 'WAITING' && s.at ? ` — ${formatDt(s.at)}` : ''}
                      {s.actorNama ? ` (${s.actorNama})` : ''}
                    </li>
                  ))}
                </ul>
              </div>
            )}
          </>
        )}
      </Modal>
    </div>
  )
}
