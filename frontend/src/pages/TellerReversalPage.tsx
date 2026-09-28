import { useEffect, useState } from 'react'
import {
  Alert,
  Button,
  Form,
  Input,
  Modal,
  Select,
  Table,
  Typography,
  message,
} from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { useAuth } from '../auth/AuthContext'
import { listKandidat, type OtorisasiKandidat } from '../api/otorisasi'
import {
  createReversal,
  listReversalEligible,
  type TellerReversalEligible,
} from '../api/teller'

const { Title, Paragraph, Text } = Typography

type OtorForm = {
  assigneeUserId?: number
  password?: string
}

function formatRp(n: number | null | undefined) {
  if (n == null) return '-'
  return `Rp ${n.toLocaleString('id-ID')}`
}

function needsOtor(limitReversal: number | null | undefined, nominal: number): boolean {
  if (limitReversal == null) return true
  return nominal > limitReversal
}

export function TellerReversalPage() {
  const { user } = useAuth()
  const [rows, setRows] = useState<TellerReversalEligible[]>([])
  const [loading, setLoading] = useState(false)
  const [saving, setSaving] = useState(false)
  const [selected, setSelected] = useState<TellerReversalEligible | null>(null)
  const [alasan, setAlasan] = useState('')
  const [otorOpen, setOtorOpen] = useState(false)
  const [kandidat, setKandidat] = useState<OtorisasiKandidat[]>([])
  const [otorForm] = Form.useForm<OtorForm>()

  const limitReversal = user?.limits?.limitReversal ?? null

  const load = async () => {
    setLoading(true)
    try {
      setRows(await listReversalEligible())
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat daftar')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
  }, [])

  const openOtorWindow = async (row: TellerReversalEligible, alasanText: string) => {
    try {
      const list = await listKandidat('OTOR_REVERSAL', row.nominal)
      setKandidat(list)
      setSelected(row)
      setAlasan(alasanText)
      otorForm.resetFields()
      setOtorOpen(true)
      if (list.length === 0) {
        message.warning('Tidak ada tukang otor dengan limit mencukupi.')
      } else {
        message.info('Nominal melebihi limit reversal. Pilih tukang otor.')
      }
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat kandidat otor')
    }
  }

  const onReverse = async (row: TellerReversalEligible) => {
    const alasanText = alasan.trim()
    if (!alasanText) {
      message.warning('Alasan reversal wajib diisi.')
      return
    }
    if (needsOtor(limitReversal, row.nominal)) {
      await openOtorWindow(row, alasanText)
      return
    }
    setSaving(true)
    try {
      const res = await createReversal({ depositId: row.depositId, alasan: alasanText })
      message.success(res.message)
      setSelected(null)
      setAlasan('')
      await load()
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal reversal')
    } finally {
      setSaving(false)
    }
  }

  const submitWithOtor = async (jalur: 'REMOTE' | 'MEJA') => {
    if (!selected) return
    try {
      const fields =
        jalur === 'MEJA' ? (['assigneeUserId', 'password'] as const) : (['assigneeUserId'] as const)
      const v = await otorForm.validateFields([...fields])
      setSaving(true)
      const res = await createReversal({
        depositId: selected.depositId,
        alasan: alasan.trim(),
        assigneeUserId: v.assigneeUserId,
        jalur,
        password: v.password,
      })
      message.success(res.message)
      setOtorOpen(false)
      setSelected(null)
      setAlasan('')
      await load()
    } catch (err) {
      if (err instanceof Error) message.error(err.message)
    } finally {
      setSaving(false)
    }
  }

  const columns: ColumnsType<TellerReversalEligible> = [
    { title: 'Tanggal', dataIndex: 'tanggalSetor', width: 110 },
    {
      title: 'No. rekening',
      dataIndex: 'nomorRekeningKredit',
      width: 130,
    },
    {
      title: 'Nasabah / kontrak',
      render: (_, r) => (
        <div>
          <div>
            {r.debtorCif ?? '-'} — {r.debtorNama ?? '-'}
          </div>
          <Text type="secondary" style={{ fontSize: 12 }}>
            {r.nomorKontrak ?? '-'} / {r.noReferensiInternal ?? '-'}
          </Text>
        </div>
      ),
    },
    { title: 'Metode', dataIndex: 'metode', width: 100 },
    {
      title: 'Nominal',
      dataIndex: 'nominal',
      width: 130,
      render: (v: number) => formatRp(v),
    },
    { title: 'Keterangan', dataIndex: 'keterangan', ellipsis: true },
    {
      title: 'Saldo titipan',
      dataIndex: 'saldoTitipan',
      width: 130,
      render: (v: number | null) => formatRp(v),
    },
  ]

  return (
    <div>
      <Title level={3} style={{ marginTop: 0 }}>
        Teller — Reversal
      </Title>
      <Paragraph type="secondary">
        Section 4A.3: list setoran POSTED tanggal sistem hari ini milik Anda. Reverse penuh + alasan
        wajib. Overlimit → window otor OTOR_REVERSAL. Limit reversal Anda:{' '}
        {limitReversal == null ? 'kosong (semua wajib otor)' : formatRp(limitReversal)}
      </Paragraph>

      {rows.length === 0 && !loading ? (
        <Alert
          type="info"
          showIcon
          style={{ marginBottom: 16 }}
          message="Tidak ada setoran tanggal sistem hari ini yang dapat di-reversal."
        />
      ) : null}

      <Table
        rowKey="depositId"
        size="small"
        loading={loading}
        pagination={{ pageSize: 10 }}
        columns={columns}
        dataSource={rows}
        rowSelection={{
          type: 'radio',
          selectedRowKeys: selected ? [selected.depositId] : [],
          onChange: (_keys, selectedRows) => {
            const row = selectedRows[0] ?? null
            setSelected(row)
            if (!row) setAlasan('')
          },
        }}
        onRow={(record) => ({
          onClick: () => setSelected(record),
        })}
      />

      <Form layout="vertical" style={{ maxWidth: 520, marginTop: 24 }}>
        <Form.Item
          label="Alasan reversal"
          required
          extra={
            selected
              ? `Setoran terpilih: ${selected.nomorRekeningKredit} — ${formatRp(selected.nominal)}`
              : 'Pilih satu baris setoran di atas.'
          }
        >
          <Input.TextArea
            rows={3}
            maxLength={1000}
            value={alasan}
            onChange={(e) => setAlasan(e.target.value)}
            placeholder="Alasan wajib diisi"
            disabled={!selected}
          />
        </Form.Item>
        <Button
          type="primary"
          disabled={!selected}
          loading={saving}
          onClick={() => selected && void onReverse(selected)}
        >
          Reverse penuh
        </Button>
        <Button style={{ marginLeft: 8 }} onClick={() => void load()} disabled={loading}>
          Muat ulang
        </Button>
      </Form>

      <Modal
        title="Window otor — Reversal overlimit"
        open={otorOpen}
        onCancel={() => setOtorOpen(false)}
        footer={null}
        destroyOnClose
      >
        <Paragraph type="secondary">
          Nominal: {selected ? formatRp(selected.nominal) : '-'} · Norek:{' '}
          {selected?.nomorRekeningKredit ?? '-'}
        </Paragraph>
        <Form form={otorForm} layout="vertical">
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
              placeholder={
                kandidat.length === 0
                  ? 'Tidak ada tukang otor dengan limit mencukupi'
                  : 'User ber-HAK OTOR_REVERSAL + limit ≥ nominal'
              }
              disabled={kandidat.length === 0}
            />
          </Form.Item>
          <Button
            type="default"
            loading={saving}
            disabled={kandidat.length === 0}
            onClick={() => void submitWithOtor('REMOTE')}
            block
          >
            Minta Otorisasi
          </Button>
          <Title level={5} style={{ marginTop: 16 }}>
            Otorisasi langsung
          </Title>
          <Form.Item name="password" label="Password login assignee">
            <Input.Password />
          </Form.Item>
          <Button
            type="primary"
            loading={saving}
            disabled={kandidat.length === 0}
            onClick={() => void submitWithOtor('MEJA')}
            block
          >
            Setuju
          </Button>
        </Form>
      </Modal>
    </div>
  )
}
