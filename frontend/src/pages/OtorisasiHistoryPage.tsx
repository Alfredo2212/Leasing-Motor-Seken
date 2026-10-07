import { useCallback, useState } from 'react'
import { App, Button, Modal, Space, Table, Tag, Typography } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { useNavigate } from 'react-router-dom'
import {
  getOtorisasiDetail,
  listInbox,
  listOutbox,
  type OtorisasiDetail,
  type OtorisasiListItem,
  type OtorisasiListQuery,
} from '../api/otorisasi'
import { OtorisasiDetailSections } from '../components/otorisasi/OtorisasiDetailSections'
import { OtorisasiListFilterBar } from '../components/otorisasi/OtorisasiListFilterBar'
import {
  formatOtorisasiDt,
  formatOtorisasiRp,
  jenisOtorisasiLabel,
} from '../components/otorisasi/otorisasiUi'
import styles from './OtorisasiHistoryPage.module.css'

const { Title, Text } = Typography

type Mode = 'inbox' | 'outbox'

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
  const [query, setQuery] = useState<OtorisasiListQuery | null>(null)
  const [detail, setDetail] = useState<OtorisasiDetail | null>(null)
  const [detailOpen, setDetailOpen] = useState(false)

  const load = useCallback(
    async (q: OtorisasiListQuery) => {
      setLoading(true)
      try {
        setRows(mode === 'inbox' ? await listInbox(q) : await listOutbox(q))
        setQuery(q)
      } catch (err) {
        message.error(err instanceof Error ? err.message : 'Gagal memuat riwayat')
      } finally {
        setLoading(false)
      }
    },
    [message, mode],
  )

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
    {
      title: 'Jenis',
      dataIndex: 'jenis',
      width: 160,
      render: (v: string) => jenisOtorisasiLabel(v),
    },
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
      render: (v: number | null) => formatOtorisasiRp(v),
    },
    { title: 'Pengaju', dataIndex: 'pengajuNama', render: (v) => v ?? '-' },
    { title: 'Assignee', dataIndex: 'assigneeNama', render: (v) => v ?? '-' },
    {
      title: 'Diputus',
      dataIndex: 'decidedAt',
      width: 160,
      render: (v: string | null) => formatOtorisasiDt(v),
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
      ? 'Riwayat otorisasi yang pernah Anda putuskan. Default: diputus hari ini (jam server).'
      : 'Riwayat permintaan otorisasi yang pernah Anda ajukan. Default: diputus hari ini (jam server).'

  return (
    <div className={styles.page}>
      <Title level={3} style={{ marginTop: 0 }}>
        {title}
      </Title>
      <Text type="secondary">{subtitle}</Text>

      <OtorisasiListFilterBar
        key={mode}
        mode={mode}
        loading={loading}
        onApply={(q) => void load(q)}
      />

      <div style={{ marginTop: 12, marginBottom: 12 }}>
        <Space>
          <Button
            onClick={() => query && void load(query)}
            loading={loading}
            disabled={!query}
          >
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
        title={
          detail
            ? `Detail: ${jenisOtorisasiLabel(detail.jenis)}`
            : 'Detail otorisasi'
        }
        open={detailOpen}
        onCancel={() => {
          setDetailOpen(false)
          setDetail(null)
        }}
        footer={null}
        width={760}
        destroyOnClose
        styles={{ body: { maxHeight: 'min(70vh, 640px)', overflowY: 'auto' } }}
      >
        {detail ? (
          <div className={styles.detailBody}>
            <div className={styles.detailHead}>
              <Text type="secondary" style={{ fontSize: 12 }}>
                No. Request <Text code>#{detail.id}</Text>
              </Text>
              <Tag color={statusColor(detail.status)}>{detail.status}</Tag>
            </div>

            <OtorisasiDetailSections detail={detail} />

            {detail.timeline?.length > 0 ? (
              <div className={styles.timelineBlock}>
                <Text strong className={styles.timelineTitle}>
                  Timeline
                </Text>
                <ul className={styles.timelineList}>
                  {detail.timeline.map((s) => (
                    <li key={s.key}>
                      <span className={styles.timelineLabel}>{s.label}</span>
                      {s.state !== 'WAITING' && s.at ? (
                        <span className={styles.timelineMeta}>
                          {' '}
                          — {formatOtorisasiDt(s.at)}
                        </span>
                      ) : null}
                      {s.actorNama ? (
                        <span className={styles.timelineMeta}> ({s.actorNama})</span>
                      ) : null}
                      {s.catatan ? (
                        <span className={styles.timelineMeta}> — {s.catatan}</span>
                      ) : null}
                    </li>
                  ))}
                </ul>
              </div>
            ) : null}
          </div>
        ) : null}
      </Modal>
    </div>
  )
}
