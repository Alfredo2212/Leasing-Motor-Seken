import { useEffect, useState } from 'react'
import {
  Button,
  Form,
  Input,
  Modal,
  Select,
  Space,
  Table,
  Tabs,
  Typography,
  message,
} from 'antd'
import type { ColumnsType } from 'antd/es/table'
import {
  getOtorisasiDetail,
  listInbox,
  listOutbox,
  putusanOtorisasi,
  type OtorisasiDetail,
  type OtorisasiListItem,
} from '../api/otorisasi'

const { Title, Text, Paragraph } = Typography

export function OtorisasiPage() {
  const [tab, setTab] = useState<'inbox' | 'outbox'>('inbox')
  const [rows, setRows] = useState<OtorisasiListItem[]>([])
  const [loading, setLoading] = useState(false)
  const [detail, setDetail] = useState<OtorisasiDetail | null>(null)
  const [detailOpen, setDetailOpen] = useState(false)
  const [acting, setActing] = useState(false)
  const [form] = Form.useForm<{ password: string; keterangan?: string }>()

  const load = async (which: 'inbox' | 'outbox' = tab) => {
    setLoading(true)
    try {
      setRows(which === 'inbox' ? await listInbox() : await listOutbox())
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load(tab)
  }, [tab])

  const openDetail = async (id: number) => {
    try {
      const d = await getOtorisasiDetail(id)
      setDetail(d)
      form.resetFields()
      setDetailOpen(true)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat detail')
    }
  }

  const doPutusan = async (aksi: 'SETUJU' | 'TOLAK' | 'REVISI') => {
    if (!detail) return
    try {
      const values = await form.validateFields(
        aksi === 'SETUJU' ? ['password'] : ['password', 'keterangan'],
      )
      setActing(true)
      const res = await putusanOtorisasi(detail.id, {
        aksi,
        password: values.password,
        keterangan: values.keterangan,
      })
      message.success(res.message)
      setDetailOpen(false)
      await load()
    } catch (err) {
      if (err instanceof Error) message.error(err.message)
    } finally {
      setActing(false)
    }
  }

  const columns: ColumnsType<OtorisasiListItem> = [
    { title: 'ID', dataIndex: 'id', width: 70 },
    { title: 'Jenis', dataIndex: 'jenis' },
    { title: 'Status', dataIndex: 'status' },
    { title: 'No. Ref', dataIndex: 'noReferensiInternal', render: (v) => v ?? '-' },
    { title: 'Pengaju', dataIndex: 'pengajuNama', render: (v) => v ?? '-' },
    { title: 'Assignee', dataIndex: 'assigneeNama', render: (v) => v ?? '-' },
    {
      title: 'Aksi',
      key: 'aksi',
      render: (_, row) => (
        <Button size="small" onClick={() => void openDetail(row.id)}>
          Detail
        </Button>
      ),
    },
  ]

  const canPutus = detail?.status === 'MENUNGGU'

  return (
    <div style={{ padding: 24 }}>
      <Title level={3} style={{ marginTop: 0 }}>
        Otorisasi
      </Title>
      <Text type="secondary">Skeleton Inbox / Outbox + putusan assignee. UI polish belakangan.</Text>

      <Tabs
        style={{ marginTop: 16 }}
        activeKey={tab}
        onChange={(k) => setTab(k as 'inbox' | 'outbox')}
        items={[
          { key: 'inbox', label: 'Inbox (MENUNGGU ke saya)' },
          { key: 'outbox', label: 'Outbox (diajukan saya)' },
        ]}
      />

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
              {detail.status} · <Text strong>Jalur:</Text> {detail.jalur}
            </Paragraph>
            <Paragraph>
              <Text strong>Kredit:</Text> {detail.noReferensiInternal ?? '-'} ·{' '}
              {detail.debtorNama ?? '-'} · plafon{' '}
              {detail.plafon == null ? '-' : detail.plafon.toLocaleString('id-ID')}
            </Paragraph>
            <Paragraph>
              <Text strong>Status kredit:</Text> {detail.loanStatus ?? '-'}
            </Paragraph>
            {detail.jenis === 'OTOR_TELLER' && (
              <Paragraph type="warning">
                Putusan Setuju akan POST setoran + naikkan saldo titipan (dari snapshot).
              </Paragraph>
            )}
            {detail.lastOtorKeterangan && (
              <Paragraph>
                <Text strong>Keterangan Otorisasi:</Text> {detail.lastOtorKeterangan}
              </Paragraph>
            )}
            <Paragraph type="secondary">
              Snapshot: {detail.snapshotRingkas ?? '(kosong)'}
            </Paragraph>

            {canPutus && (
              <Form form={form} layout="vertical" style={{ marginTop: 16 }}>
                <Form.Item
                  name="password"
                  label="Password login Anda"
                  rules={[{ required: true, message: 'Password wajib' }]}
                >
                  <Input.Password placeholder="Password login" />
                </Form.Item>
                <Form.Item
                  name="keterangan"
                  label="Keterangan (wajib Tolak/Revisi)"
                >
                  <Input.TextArea rows={2} />
                </Form.Item>
                <Space>
                  <Button type="primary" loading={acting} onClick={() => void doPutusan('SETUJU')}>
                    Setuju
                  </Button>
                  <Button danger loading={acting} onClick={() => void doPutusan('TOLAK')}>
                    Tolak
                  </Button>
                  <Button loading={acting} onClick={() => void doPutusan('REVISI')}>
                    Revisi
                  </Button>
                </Space>
              </Form>
            )}
          </>
        )}
      </Modal>
    </div>
  )
}
