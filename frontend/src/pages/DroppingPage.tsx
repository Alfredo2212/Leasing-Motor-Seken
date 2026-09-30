import { useEffect, useState } from 'react'
import { Button, Drawer, Form, Input, Select, Space, Table, Typography, message } from 'antd'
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
import { JadwalNotebookPreview } from '../components/JadwalNotebookPreview'

const { Title, Text } = Typography

type OtorForm = {
  assigneeUserId?: number
  password?: string
}

/** Dropping — list draft + panel otor kompak (non-blocking) + preview jadwal. */
export function DroppingPage() {
  const [rows, setRows] = useState<KreditListItem[]>([])
  const [loading, setLoading] = useState(false)
  const [otorOpen, setOtorOpen] = useState(false)
  const [loanId, setLoanId] = useState<number | null>(null)
  const [loanRef, setLoanRef] = useState<string>('')
  const [kandidat, setKandidat] = useState<OtorisasiKandidat[]>([])
  const [busy, setBusy] = useState(false)
  const [form] = Form.useForm<OtorForm>()
  const [previewLoanId, setPreviewLoanId] = useState<number | null>(null)
  const [previewOpen, setPreviewOpen] = useState(false)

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

  const openPreview = (row: KreditListItem) => {
    setPreviewLoanId(row.id)
    setPreviewOpen(true)
  }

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
      message.error(err instanceof Error ? err.message : 'Tidak bisa buka panel otor')
    }
  }

  const onMinta = async () => {
    if (loanId == null) return
    try {
      const v = await form.validateFields(['assigneeUserId'])
      setBusy(true)
      const res = await mintaOtorisasi(loanId, v.assigneeUserId!)
      message.success(
        `${res.message} Buka menu Otorisasi → Otorisasi Pending untuk memeriksa atau memutus.`,
      )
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
        <Space wrap>
          <Button size="small" onClick={() => openPreview(row)}>
            Detail / Preview
          </Button>
          {row.status === 'DRAFT_INPUT' && (
            <Button size="small" type="primary" onClick={() => void openOtor(row)}>
              Ajukan Dropping
            </Button>
          )}
          {row.status === 'MENUNGGU_OTORISASI_DROPPING' && (
            <>
              <Button size="small" onClick={() => void openOtor(row)}>
                Panel Otor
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
        Draft / menunggu otor. Detail/Preview menampilkan estimasi jadwal. Panel otor tidak
        mengunci halaman — bisa disampingkan sambil cek list atau preview. Setelah Setuju → ACTIVE
        (hilang dari list ini).
      </Text>
      <Table
        style={{ marginTop: 16 }}
        rowKey="id"
        loading={loading}
        columns={columns}
        dataSource={rows}
        pagination={{ pageSize: 20 }}
      />

      <Drawer
        title={`Panel otor — ${loanRef}`}
        open={otorOpen}
        onClose={() => setOtorOpen(false)}
        width={360}
        mask={false}
        destroyOnClose
        styles={{
          body: { paddingTop: 12 },
        }}
        extra={
          loanId != null ? (
            <Button
              type="link"
              size="small"
              onClick={() => {
                setPreviewLoanId(loanId)
                setPreviewOpen(true)
              }}
            >
              Preview
            </Button>
          ) : null
        }
      >
        <Text type="secondary" style={{ display: 'block', marginBottom: 12, fontSize: 12 }}>
          Tutup panel tanpa otor langsung: permintaan masuk Otorisasi Pending (pengaju & tukang
          otor melihat layar yang sama).
        </Text>
        <Form form={form} layout="vertical" size="small">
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
          <Title level={5} style={{ marginTop: 16, marginBottom: 8 }}>
            Otorisasi langsung
          </Title>
          <Form.Item name="password" label="Password login assignee">
            <Input.Password />
          </Form.Item>
          <Button type="primary" loading={busy} onClick={() => void onSetujuLangsung()} block>
            Setuju
          </Button>
        </Form>
      </Drawer>

      <JadwalNotebookPreview
        open={previewOpen}
        loanId={previewLoanId}
        onClose={() => setPreviewOpen(false)}
      />
    </div>
  )
}
