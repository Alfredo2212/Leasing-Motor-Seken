import { useCallback, useEffect, useMemo, useState } from 'react'
import {
  App,
  Button,
  Form,
  Input,
  InputNumber,
  Modal,
  Select,
  Table,
  Typography,
} from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { useAuth } from '../auth/AuthContext'
import { listKandidat, type OtorisasiKandidat } from '../api/otorisasi'
import { listCoaLeaves, type CoaNode } from '../api/coa'
import {
  createLedgerLokal,
  listLedgerLokalHistori,
  type TransaksiLedgerLokal,
} from '../api/transaksi'

const { Title, Paragraph } = Typography

type FormValues = {
  coaDebitId: number
  coaCreditId: number
  nominal: number
  keterangan: string
}

type OtorForm = {
  assigneeUserId?: number
  password?: string
}

/** Phase 2 temporary: map form 1:1 → payload multi-line. Phase 3 = UI multi-row. */
function toLinesPayload(values: FormValues) {
  const ket = values.keterangan.trim()
  return [
    { side: 'D' as const, coaId: values.coaDebitId, nominal: values.nominal, keterangan: ket },
    { side: 'C' as const, coaId: values.coaCreditId, nominal: values.nominal, keterangan: ket },
  ]
}

function firstLineCoa(row: TransaksiLedgerLokal, side: 'D' | 'C'): number | null {
  return row.lines?.find((l) => l.side === side)?.coaId ?? null
}

function linesKetSummary(row: TransaksiLedgerLokal): string {
  if (!row.lines?.length) return '-'
  if (row.lines.length === 1) return row.lines[0].keterangan
  const first = row.lines[0].keterangan
  return `${first} (+${row.lines.length - 1} baris)`
}

function formatRp(n: number | null | undefined) {
  if (n == null) return '-'
  return `Rp ${n.toLocaleString('id-ID')}`
}

function needsOtor(limit: number | null | undefined, nominal: number): boolean {
  if (limit == null) return true
  return nominal > limit
}

export function TransaksiLedgerLokalPage() {
  const { message } = App.useApp()
  const { user } = useAuth()
  const [histori, setHistori] = useState<TransaksiLedgerLokal[]>([])
  const [leaves, setLeaves] = useState<CoaNode[]>([])
  const [saving, setSaving] = useState(false)
  const [otorOpen, setOtorOpen] = useState(false)
  const [kandidat, setKandidat] = useState<OtorisasiKandidat[]>([])
  const [pendingValues, setPendingValues] = useState<FormValues | null>(null)
  const [form] = Form.useForm<FormValues>()
  const [otorForm] = Form.useForm<OtorForm>()
  const limitLedger = user?.limits?.limitLedger ?? null

  const leafOptions = useMemo(
    () =>
      leaves
        .filter((l) => !l.coaLabaRugi)
        .map((l) => ({
          value: l.id,
          label: `${l.kode} — ${l.nama}`,
        })),
    [leaves],
  )

  const coaLabel = useCallback(
    (id: number | null | undefined) => {
      if (id == null) return '-'
      const found = leaves.find((l) => l.id === id)
      return found ? `${found.kode} — ${found.nama}` : String(id)
    },
    [leaves],
  )

  const reloadHistori = useCallback(async () => {
    setHistori(await listLedgerLokalHistori())
  }, [])

  useEffect(() => {
    void (async () => {
      try {
        setLeaves(await listCoaLeaves())
      } catch (err) {
        setLeaves([])
        message.error(err instanceof Error ? err.message : 'Gagal memuat daftar COA leaf')
      }
    })()
  }, [])

  useEffect(() => {
    void reloadHistori()
  }, [reloadHistori])

  const refreshAfterPost = async () => {
    await reloadHistori()
    form.setFieldsValue({
      coaDebitId: undefined,
      coaCreditId: undefined,
      nominal: undefined,
      keterangan: undefined,
    })
  }

  const openOtorWindow = async (values: FormValues) => {
    try {
      const list = await listKandidat('OTOR_TRANSAKSI', values.nominal, 'LEDGER')
      setKandidat(list)
      setPendingValues(values)
      otorForm.resetFields()
      setOtorOpen(true)
      if (list.length === 0) {
        message.warning('Tidak ada tukang otor dengan limit mencukupi.')
      } else {
        message.info('Nominal melebihi limit transaksi. Pilih tukang otor.')
      }
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat kandidat otor')
    }
  }

  const onSubmit = async () => {
    const values = await form.validateFields()
    if (needsOtor(limitLedger, values.nominal)) {
      await openOtorWindow(values)
      return
    }
    setSaving(true)
    try {
      const res = await createLedgerLokal({
        lines: toLinesPayload(values),
      })
      message.success(res.message)
      await refreshAfterPost()
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan Ledger Lokal')
    } finally {
      setSaving(false)
    }
  }

  const submitWithOtor = async (jalur: 'REMOTE' | 'MEJA') => {
    if (!pendingValues) return
    try {
      const fields =
        jalur === 'MEJA' ? (['assigneeUserId', 'password'] as const) : (['assigneeUserId'] as const)
      const v = await otorForm.validateFields([...fields])
      setSaving(true)
      const res = await createLedgerLokal({
        lines: toLinesPayload(pendingValues),
        assigneeUserId: v.assigneeUserId,
        jalur,
        password: v.password,
      })
      message.success(res.message)
      setOtorOpen(false)
      setPendingValues(null)
      if (res.status === 'POSTED') {
        await refreshAfterPost()
      } else {
        form.setFieldsValue({
          coaDebitId: undefined,
          coaCreditId: undefined,
          nominal: undefined,
          keterangan: undefined,
        })
      }
    } catch (err) {
      if (err instanceof Error) message.error(err.message)
    } finally {
      setSaving(false)
    }
  }

  const columns: ColumnsType<TransaksiLedgerLokal> = [
    { title: 'Tanggal', dataIndex: 'tanggalTransaksi', width: 110 },
    {
      title: 'Kode',
      dataIndex: 'kodeTransaksi',
      width: 150,
      render: (v: string | null) => v ?? '-',
    },
    {
      title: 'COA Debet',
      key: 'coaDebet',
      width: 200,
      ellipsis: true,
      render: (_: unknown, row) => coaLabel(firstLineCoa(row, 'D')),
    },
    {
      title: 'COA Kredit',
      key: 'coaKredit',
      width: 200,
      ellipsis: true,
      render: (_: unknown, row) => coaLabel(firstLineCoa(row, 'C')),
    },
    {
      title: 'Nominal',
      dataIndex: 'nominal',
      width: 130,
      render: (v: number) => formatRp(v),
    },
    { title: 'Status', dataIndex: 'status', width: 100 },
    {
      title: 'Keterangan',
      key: 'keterangan',
      ellipsis: true,
      render: (_: unknown, row) => linesKetSummary(row),
    },
  ]

  return (
    <div>
      <Title level={3} style={{ marginTop: 0 }}>
        Transaksi Ledger Lokal
      </Title>
      <Paragraph type="secondary">
        Jurnal lokal Debet / Kredit pada COA leaf aktif. Hanya entry jurnal (saldo COA ikut
        bergeser). Kode transaksi 15*. Limit Ledger Anda:{' '}
        {limitLedger == null ? 'kosong (semua wajib otor)' : formatRp(limitLedger)}
      </Paragraph>

      <Form form={form} layout="vertical" style={{ maxWidth: 560 }}>
        <Form.Item
          name="coaDebitId"
          label="COA Debet"
          rules={[{ required: true, message: 'COA Debet wajib dipilih' }]}
        >
          <Select
            showSearch
            optionFilterProp="label"
            options={leafOptions}
            placeholder="Pilih COA leaf Debet"
            allowClear
          />
        </Form.Item>

        <Form.Item
          name="coaCreditId"
          label="COA Kredit"
          rules={[{ required: true, message: 'COA Kredit wajib dipilih' }]}
        >
          <Select
            showSearch
            optionFilterProp="label"
            options={leafOptions}
            placeholder="Pilih COA leaf Kredit"
            allowClear
          />
        </Form.Item>

        <Form.Item
          name="nominal"
          label="Nominal"
          rules={[{ required: true, message: 'Nominal wajib diisi' }]}
        >
          <InputNumber style={{ width: '100%' }} min={0.01} step={1000} />
        </Form.Item>

        <Form.Item
          name="keterangan"
          label="Keterangan"
          rules={[{ required: true, message: 'Keterangan wajib diisi' }]}
          extra="Keterangan transaksi (input Anda). Keterangan sistem di jurnal: Ledger Lokal."
        >
          <Input.TextArea rows={2} maxLength={1000} />
        </Form.Item>

        <Button type="primary" loading={saving} onClick={() => void onSubmit()}>
          Posting
        </Button>
      </Form>

      <Title level={5} style={{ marginTop: 32 }}>
        Histori Ledger Lokal hari ini
      </Title>
      <Table
        rowKey="id"
        size="small"
        pagination={{ pageSize: 8 }}
        columns={columns}
        dataSource={histori}
        scroll={{ x: 1000 }}
      />

      <Modal
        title="Window otor — Ledger Lokal"
        open={otorOpen}
        onCancel={() => setOtorOpen(false)}
        footer={null}
        destroyOnClose
      >
        <Paragraph type="secondary">
          Nominal: {pendingValues ? formatRp(pendingValues.nominal) : '-'}
          <br />
          Debet: {pendingValues ? coaLabel(pendingValues.coaDebitId) : '-'}
          <br />
          Kredit: {pendingValues ? coaLabel(pendingValues.coaCreditId) : '-'}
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
                  : 'User ber-hak otorisasi transaksi + limit Ledger ≥ nominal'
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
