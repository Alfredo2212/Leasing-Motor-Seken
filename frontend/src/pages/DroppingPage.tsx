import { useEffect, useState } from 'react'
import { Button, Form, Input, Modal, Select, Space, Table, Typography, message } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { listKredit, type KreditListItem } from '../api/kredit'
import {
  cabutDropping,
  droppingPreflight,
  listKandidatDropping,
  mintaOtorisasi,
  setujuLangsung,
  type OtorisasiKandidat,
} from '../api/otorisasi'

const { Title, Text } = Typography

type OtorForm = {
  assigneeUserId?: number
  password?: string
}

/** Skeleton Dropping — list draft + window otor kompak. */
export function DroppingPage() {
  const [rows, setRows] = useState<KreditListItem[]>([])
  const [loading, setLoading] = useState(false)
  const [otorOpen, setOtorOpen] = useState(false)
  const [loanId, setLoanId] = useState<number | null>(null)
  const [loanRef, setLoanRef] = useState<string>('')
  const [kandidat, setKandidat] = useState<OtorisasiKandidat[]>([])
  const [busy, setBusy] = useState(false)
  const [form] = Form.useForm<OtorForm>()

  const load = async () => {
    setLoading(true)
    try {
      const all = await listKredit()
      setRows(all.filter((r) => r.status === 'DRAFT_INPUT' || r.status === 'MENUNGGU_OTORISASI_DROPPING'))
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat kredit')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
  }, [])

  const openOtor = async (row: KreditListItem) => {
    try {
      if (row.status === 'DRAFT_INPUT') {
        const pre = await droppingPreflight(row.id)
        setKandidat(pre.kandidat)
      } else {
        setKandidat(await listKandidatDropping())
      }
      setLoanId(row.id)
      setLoanRef(row.noReferensiInternal)
      form.resetFields()
      setOtorOpen(true)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Tidak bisa buka window otor')
    }
  }

  const onMinta = async () => {
    if (loanId == null) return
    try {
      const v = await form.validateFields(['assigneeUserId'])
      setBusy(true)
      const res = await mintaOtorisasi(loanId, v.assigneeUserId!)
      message.success(res.message)
      setOtorOpen(false)
      await load()
    } catch (err) {
      if (err instanceof Error) message.error(err.message)
    } finally {
      setBusy(false)
    }
  }

  const onSetujuLangsung = async () => {
    if (loanId == null) return
    try {
      const v = await form.validateFields(['assigneeUserId', 'password'])
      setBusy(true)
      const res = await setujuLangsung(loanId, v.assigneeUserId!, v.password!)
      message.success(res.message)
      setOtorOpen(false)
      await load()
    } catch (err) {
      if (err instanceof Error) message.error(err.message)
    } finally {
      setBusy(false)
    }
  }

  const onCabut = async (row: KreditListItem) => {
    try {
      const res = await cabutDropping(row.id)
      message.success(res.message)
      await load()
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal cabut')
    }
  }

  const columns: ColumnsType<KreditListItem> = [
    { title: 'No. Ref', dataIndex: 'noReferensiInternal' },
    {
      title: 'Nasabah',
      render: (_, r) => `${r.debtorCif ?? '-'} — ${r.debtorNama ?? '-'}`,
    },
    { title: 'Status', dataIndex: 'status' },
    {
      title: 'Plafon',
      dataIndex: 'plafon',
      render: (v: number | null) => (v == null ? '-' : v.toLocaleString('id-ID')),
    },
    {
      title: 'Aksi',
      render: (_, row) => (
        <Space>
          {row.status === 'DRAFT_INPUT' && (
            <Button size="small" type="primary" onClick={() => void openOtor(row)}>
              Ajukan Dropping
            </Button>
          )}
          {row.status === 'MENUNGGU_OTORISASI_DROPPING' && (
            <>
              <Button size="small" onClick={() => void openOtor(row)}>
                Window Otor
              </Button>
              <Button size="small" danger onClick={() => void onCabut(row)}>
                Cabut
              </Button>
            </>
          )}
        </Space>
      ),
    },
  ]

  return (
    <div style={{ padding: 24 }}>
      <Title level={3} style={{ marginTop: 0 }}>
        Dropping
      </Title>
      <Text type="secondary">
        Draft / menunggu otor. Setelah Setuju → ACTIVE (hilang dari list ini); nomor kontrak &
        rekening muncul di pesan sukses.
      </Text>
      <Table
        style={{ marginTop: 16 }}
        rowKey="id"
        loading={loading}
        columns={columns}
        dataSource={rows}
        pagination={{ pageSize: 20 }}
      />

      <Modal
        title={`Window otor — ${loanRef}`}
        open={otorOpen}
        onCancel={() => setOtorOpen(false)}
        footer={null}
        destroyOnClose
      >
        <Form form={form} layout="vertical">
          <Form.Item
            name="assigneeUserId"
            label="Tukang otor"
            rules={[{ required: true, message: 'Pilih assignee' }]}
          >
            <Select
              options={kandidat.map((k) => ({
                value: k.userId,
                label: `${k.fullName} (${k.username})`,
              }))}
              placeholder="User ber-HAK DROPPING_KREDIT"
            />
          </Form.Item>
          <Button type="default" loading={busy} onClick={() => void onMinta()} block>
            Minta Otorisasi
          </Button>
          <Title level={5} style={{ marginTop: 16 }}>
            Otorisasi langsung
          </Title>
          <Form.Item name="password" label="Password login assignee">
            <Input.Password />
          </Form.Item>
          <Button type="primary" loading={busy} onClick={() => void onSetujuLangsung()} block>
            Setuju
          </Button>
        </Form>
      </Modal>
    </div>
  )
}
