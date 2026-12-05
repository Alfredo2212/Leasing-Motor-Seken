import { useCallback, useEffect, useState } from 'react'
import {
  Alert,
  App,
  Button,
  Form,
  Input,
  InputNumber,
  Modal,
  Space,
  Table,
  Typography,
} from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { useAuth } from '../auth/AuthContext'
import { listKandidat, type OtorisasiKandidat } from '../api/otorisasi'
import {
  createKasKasanah,
  fetchKasKasanahSaldo,
  fetchKasTellerSaldo,
  listKasKasanahHistori,
  type TransaksiKasKasanah,
} from '../api/transaksi'
import { LongLabelSelect } from '../components/form/LongLabelSelect'
import { TransaksiSaldoStrip } from '../components/transaksi/TransaksiSaldoStrip'
import journalDenseStyles from '../components/table/journalDenseTable.module.css'
import { formatRp } from '../utils/formatMoney'

const { Title, Paragraph } = Typography

type FormValues = {
  nominal: number
  keterangan: string
}

type OtorForm = {
  assigneeUserId?: number
  password?: string
}

function needsOtor(limit: number | null | undefined, nominal: number): boolean {
  if (limit == null) return true
  return nominal > limit
}

function jenisLabel(jenis: string) {
  if (jenis === 'PENERIMAAN') return 'Penerimaan'
  if (jenis === 'PENGEMBALIAN') return 'Pengembalian'
  return jenis
}

export function TransaksiKasKasanahPage() {
  const { message } = App.useApp()
  const { user } = useAuth()
  const [histori, setHistori] = useState<TransaksiKasKasanah[]>([])
  const [saving, setSaving] = useState(false)
  const [otorOpen, setOtorOpen] = useState(false)
  const [kandidat, setKandidat] = useState<OtorisasiKandidat[]>([])
  const [pendingJenis, setPendingJenis] = useState<'PENERIMAAN' | 'PENGEMBALIAN' | null>(null)
  const [pendingValues, setPendingValues] = useState<FormValues | null>(null)
  const [saldoKasTeller, setSaldoKasTeller] = useState<number | null>(null)
  const [kasTellerSaldoNol, setKasTellerSaldoNol] = useState(false)
  const [saldoKasKasanah, setSaldoKasKasanah] = useState<number | null>(null)
  const [kasKasanahSaldoNol, setKasKasanahSaldoNol] = useState(false)
  const [form] = Form.useForm<FormValues>()
  const [otorForm] = Form.useForm<OtorForm>()
  const limitKasKasanah = user?.limits?.limitKasKasanah ?? null
  const nominalWatch = Form.useWatch('nominal', form)
  const nominal = typeof nominalWatch === 'number' ? nominalWatch : 0
  const insufficientPenerimaan =
    !kasKasanahSaldoNol && nominal > 0 && saldoKasKasanah != null && nominal > saldoKasKasanah
  const insufficientPengembalian =
    !kasTellerSaldoNol && nominal > 0 && saldoKasTeller != null && nominal > saldoKasTeller

  const loadSaldoKasTeller = async () => {
    try {
      const res = await fetchKasTellerSaldo()
      setSaldoKasTeller(res.coaId == null ? null : res.saldo)
      setKasTellerSaldoNol(res.transaksiSaldoNol === true)
    } catch (err) {
      setSaldoKasTeller(null)
      setKasTellerSaldoNol(false)
      message.error(err instanceof Error ? err.message : 'Gagal memuat saldo kas teller')
    }
  }

  const loadSaldoKasKasanah = async () => {
    try {
      const res = await fetchKasKasanahSaldo()
      setSaldoKasKasanah(res.saldo)
      setKasKasanahSaldoNol(res.transaksiSaldoNol === true)
    } catch (err) {
      setSaldoKasKasanah(null)
      setKasKasanahSaldoNol(false)
      message.error(err instanceof Error ? err.message : 'Gagal memuat saldo kas kasanah')
    }
  }

  const loadBothSaldos = async () => {
    await Promise.all([loadSaldoKasTeller(), loadSaldoKasKasanah()])
  }

  const reloadHistori = useCallback(async () => {
    setHistori(await listKasKasanahHistori())
  }, [])

  useEffect(() => {
    void loadBothSaldos()
    void reloadHistori()
    // eslint-disable-next-line react-hooks/exhaustive-deps -- mount once
  }, [reloadHistori])

  const refreshAfterPost = async () => {
    await reloadHistori()
    form.setFieldsValue({ nominal: undefined, keterangan: undefined })
    await loadBothSaldos()
  }

  const assertSaldoCukup = (jenis: 'PENERIMAAN' | 'PENGEMBALIAN', values: FormValues): boolean => {
    if (jenis === 'PENERIMAAN') {
      if (
        !kasKasanahSaldoNol &&
        values.nominal > 0 &&
        saldoKasKasanah != null &&
        values.nominal > saldoKasKasanah
      ) {
        message.error('Saldo kas kasanah tidak mencukupi')
        return false
      }
      return true
    }
    if (
      !kasTellerSaldoNol &&
      values.nominal > 0 &&
      saldoKasTeller != null &&
      values.nominal > saldoKasTeller
    ) {
      message.error('Saldo kas teller anda tidak mencukupi')
      return false
    }
    return true
  }

  const openOtorWindow = async (jenis: 'PENERIMAAN' | 'PENGEMBALIAN', values: FormValues) => {
    if (!assertSaldoCukup(jenis, values)) return
    try {
      const list = await listKandidat('OTOR_TRANSAKSI', values.nominal, 'KAS_KASANAH')
      setKandidat(list)
      setPendingJenis(jenis)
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

  const submitJenis = async (jenis: 'PENERIMAAN' | 'PENGEMBALIAN') => {
    const values = await form.validateFields()
    if (!assertSaldoCukup(jenis, values)) return
    if (needsOtor(limitKasKasanah, values.nominal)) {
      await openOtorWindow(jenis, values)
      return
    }
    setSaving(true)
    try {
      const res = await createKasKasanah({
        jenis,
        nominal: values.nominal,
        keterangan: values.keterangan.trim(),
      })
      message.success(res.message)
      await refreshAfterPost()
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan Kas Kasanah')
    } finally {
      setSaving(false)
    }
  }

  const submitWithOtor = async (jalur: 'REMOTE' | 'MEJA') => {
    if (!pendingValues || !pendingJenis) return
    try {
      const fields =
        jalur === 'MEJA' ? (['assigneeUserId', 'password'] as const) : (['assigneeUserId'] as const)
      const v = await otorForm.validateFields([...fields])
      setSaving(true)
      const res = await createKasKasanah({
        jenis: pendingJenis,
        nominal: pendingValues.nominal,
        keterangan: pendingValues.keterangan.trim(),
        assigneeUserId: v.assigneeUserId,
        jalur,
        password: v.password,
      })
      message.success(res.message)
      setOtorOpen(false)
      setPendingValues(null)
      setPendingJenis(null)
      if (res.status === 'POSTED') {
        await refreshAfterPost()
      } else {
        form.setFieldsValue({ nominal: undefined, keterangan: undefined })
      }
    } catch (err) {
      if (err instanceof Error) message.error(err.message)
    } finally {
      setSaving(false)
    }
  }

  const columns: ColumnsType<TransaksiKasKasanah> = [
    { title: 'Tanggal', dataIndex: 'tanggalTransaksi', width: 120 },
    {
      title: 'Jenis',
      dataIndex: 'jenis',
      width: 130,
      render: (v: string) => jenisLabel(v),
    },
    {
      title: 'Kode XX',
      dataIndex: 'txnCode',
      width: 80,
    },
    {
      title: 'Nominal',
      dataIndex: 'nominal',
      width: 150,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: number) => formatRp(v),
    },
    { title: 'Status', dataIndex: 'status', width: 100 },
    { title: 'Keterangan', dataIndex: 'keterangan' },
  ]

  return (
    <div>
      <div
        style={{
          display: 'flex',
          justifyContent: 'space-between',
          alignItems: 'baseline',
          gap: 16,
          flexWrap: 'wrap',
          marginBottom: 8,
        }}
      >
        <Title level={3} style={{ marginTop: 0, marginBottom: 0 }}>
          Transaksi Kas Kasanah
        </Title>
        <TransaksiSaldoStrip
          items={[
            {
              key: 'kas-teller',
              label: 'Saldo Kas Teller',
              saldo: saldoKasTeller,
              tone: insufficientPengembalian ? 'danger' : 'default',
            },
            {
              key: 'kas-kasanah',
              label: 'Saldo Kas Kasanah',
              saldo: saldoKasKasanah,
              tone: insufficientPenerimaan ? 'danger' : 'default',
            },
          ]}
        />
      </div>
      <Paragraph type="secondary">
        Mutasi antara Kas Kasanah dan Kas Teller (COA dari Master Transaksi). Penerimaan: Dr Kas Teller /
        Cr Kas Kasanah. Pengembalian: sebaliknya. Limit Kas Kasanah Anda:{' '}
        {limitKasKasanah == null ? 'kosong (semua wajib otor)' : formatRp(limitKasKasanah)}
      </Paragraph>

      <Form form={form} layout="vertical" style={{ maxWidth: 560 }}>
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
          extra="Keterangan transaksi (input Anda). Keterangan sistem dibuat otomatis di jurnal."
        >
          <Input.TextArea rows={2} maxLength={1000} />
        </Form.Item>

        {insufficientPenerimaan && !insufficientPengembalian && (
          <Alert
            type="warning"
            showIcon
            style={{ marginBottom: 16 }}
            message="Hanya dapat transaksi pengembalian ke kas kasanah"
          />
        )}
        {!insufficientPenerimaan && insufficientPengembalian && (
          <Alert
            type="warning"
            showIcon
            style={{ marginBottom: 16 }}
            message="Hanya dapat transaksi penerimaan dari kas kasanah"
          />
        )}
        {insufficientPenerimaan && insufficientPengembalian && (
          <Alert
            type="error"
            showIcon
            style={{ marginBottom: 16 }}
            message="Tidak dapat transaksi pengembalian/penerimaan karena kas teller dan kas kasanah tidak cukup"
          />
        )}

        <Space wrap>
          <Button
            type="primary"
            loading={saving}
            disabled={insufficientPenerimaan}
            onClick={() => void submitJenis('PENERIMAAN')}
          >
            Penerimaan
          </Button>
          <Button
            type="primary"
            loading={saving}
            disabled={insufficientPengembalian}
            onClick={() => void submitJenis('PENGEMBALIAN')}
          >
            Pengembalian
          </Button>
        </Space>
      </Form>

      <Title level={5} style={{ marginTop: 32 }}>
        Histori Kas Kasanah hari ini
      </Title>
      <Table
        rowKey="id"
        size="small"
        pagination={{ pageSize: 8 }}
        columns={columns}
        dataSource={histori}
        scroll={{ x: 720 }}
      />

      <Modal
        title={`Window otor — Kas Kasanah ${pendingJenis ? jenisLabel(pendingJenis) : ''}`.trim()}
        open={otorOpen}
        onCancel={() => setOtorOpen(false)}
        footer={null}
        destroyOnClose
      >
        <Paragraph type="secondary">
          Nominal: {pendingValues ? formatRp(pendingValues.nominal) : '-'}
        </Paragraph>
        <Form form={otorForm} layout="vertical">
          <Form.Item
            name="assigneeUserId"
            label="Tukang otor"
            rules={[{ required: true, message: 'Pilih assignee' }]}
          >
            <LongLabelSelect
              options={kandidat.map((k) => ({
                value: k.userId,
                label: `${k.fullName} (${k.username})`,
              }))}
              placeholder={
                kandidat.length === 0
                  ? 'Tidak ada tukang otor dengan limit mencukupi'
                  : 'User ber-hak otorisasi transaksi + limit Kas Kasanah ≥ nominal'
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
