import { useCallback, useEffect, useState } from 'react'
import {
  Alert,
  App,
  Button,
  Divider,
  Form,
  Input,
  InputNumber,
  Modal,
  Table,
  Typography,
} from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { useAuth } from '../auth/AuthContext'
import { listKandidat, type OtorisasiKandidat } from '../api/otorisasi'
import {
  createPendapatan,
  listPendapatanBankOptions,
  listPendapatanHistori,
  listPendapatanPenempatanOptions,
  lookupRekeningPendapatan,
  type TransaksiIncome,
  type TransaksiRekeningLookup,
} from '../api/transaksi'
import { LongLabelSelect } from '../components/form/LongLabelSelect'

const { Title, Paragraph, Text } = Typography

type FormValues = {
  nomorRekeningKredit?: string
  coaBankLeafId?: number | null
  coaPenempatanId?: number
  nominal: number
  keterangan: string
}

type OtorForm = {
  assigneeUserId?: number
  password?: string
}

function formatRp(n: number | null | undefined) {
  if (n == null) return '-'
  return `Rp ${n.toLocaleString('id-ID')}`
}

function needsOtor(limit: number | null | undefined, nominal: number): boolean {
  if (limit == null) return true
  return nominal > limit
}

function resolveChannel(
  norek: string | null | undefined,
  coaBankLeafId: number | null | undefined,
): 'TITIPAN' | 'TUNAI' | 'NON_TUNAI' {
  const hasNorek = !!(norek && norek.trim())
  const hasBank = coaBankLeafId != null
  if (hasNorek) return 'TITIPAN'
  if (hasBank) return 'NON_TUNAI'
  return 'TUNAI'
}

function channelLabel(channel: 'TITIPAN' | 'TUNAI' | 'NON_TUNAI') {
  switch (channel) {
    case 'TITIPAN':
      return 'Pendapatan via Titipan Nasabah'
    case 'NON_TUNAI':
      return 'Pendapatan Non Tunai'
    default:
      return 'Pendapatan Tunai'
  }
}

function channelHistoriLabel(channel: string) {
  if (channel === 'TITIPAN') return 'Titipan'
  if (channel === 'NON_TUNAI') return 'Non Tunai'
  return 'Tunai'
}

export function TransaksiPendapatanPage() {
  const { message } = App.useApp()
  const { user } = useAuth()
  const [lookup, setLookup] = useState<TransaksiRekeningLookup | null>(null)
  const [histori, setHistori] = useState<TransaksiIncome[]>([])
  const [looking, setLooking] = useState(false)
  const [saving, setSaving] = useState(false)
  const [otorOpen, setOtorOpen] = useState(false)
  const [kandidat, setKandidat] = useState<OtorisasiKandidat[]>([])
  const [pendingValues, setPendingValues] = useState<FormValues | null>(null)
  const [form] = Form.useForm<FormValues>()
  const [otorForm] = Form.useForm<OtorForm>()
  const [bankOptions, setBankOptions] = useState<{ value: number; label: string }[]>([])
  const [bankLoadError, setBankLoadError] = useState<string | null>(null)
  const [penempatanOptions, setPenempatanOptions] = useState<{ value: number; label: string }[]>(
    [],
  )
  const [penempatanLoading, setPenempatanLoading] = useState(false)

  const coaBankLeafId = Form.useWatch('coaBankLeafId', form)
  const norekWatch = Form.useWatch('nomorRekeningKredit', form)
  const channel = resolveChannel(lookup?.nomorRekeningKredit ?? norekWatch, coaBankLeafId)
  const limitPendapatan = user?.limits?.limitPendapatan ?? null

  const reloadHistori = useCallback(async (loanContractId?: number | null) => {
    setHistori(await listPendapatanHistori(loanContractId ?? null))
  }, [])

  const reloadPenempatan = useCallback(async () => {
    setPenempatanLoading(true)
    try {
      const bankId = form.getFieldValue('coaBankLeafId') as number | null | undefined
      const list = await listPendapatanPenempatanOptions({
        norek: lookup ? lookup.nomorRekeningKredit : null,
        coaBankLeafId: lookup ? null : (bankId ?? null),
      })
      setPenempatanOptions(list.map((b) => ({ value: b.id, label: `${b.kode} — ${b.nama}` })))
    } catch (err) {
      setPenempatanOptions([])
      message.error(err instanceof Error ? err.message : 'Gagal memuat penempatan')
    } finally {
      setPenempatanLoading(false)
    }
  }, [form, lookup])

  useEffect(() => {
    void (async () => {
      try {
        const list = await listPendapatanBankOptions()
        setBankOptions(list.map((b) => ({ value: b.id, label: `${b.kode} — ${b.nama}` })))
        setBankLoadError(null)
      } catch (err) {
        setBankOptions([])
        setBankLoadError(
          err instanceof Error
            ? err.message
            : 'Gagal memuat pilihan bank (Pendapatan Non Tunai belum diatur)',
        )
      }
    })()
    void reloadHistori(null)
  }, [reloadHistori])

  useEffect(() => {
    void reloadPenempatan()
  }, [reloadPenempatan, coaBankLeafId, lookup])

  const doLookup = async () => {
    const norek = (form.getFieldValue('nomorRekeningKredit') as string | undefined)?.trim()
    if (!norek) {
      message.warning('Nomor rekening kredit wajib diisi untuk sumber titipan')
      return
    }
    setLooking(true)
    try {
      const res = await lookupRekeningPendapatan(norek)
      setLookup(res)
      form.setFieldsValue({
        nomorRekeningKredit: res.nomorRekeningKredit,
        coaBankLeafId: undefined,
        coaPenempatanId: undefined,
      })
      await reloadHistori(res.loanContractId)
    } catch (err) {
      setLookup(null)
      message.error(err instanceof Error ? err.message : 'Gagal lookup')
    } finally {
      setLooking(false)
    }
  }

  const clearTitipanSumber = () => {
    setLookup(null)
    form.setFieldsValue({ nomorRekeningKredit: undefined, coaPenempatanId: undefined })
    void reloadHistori(null)
  }

  const onBankChange = (v: number | null | undefined) => {
    if (v != null) {
      setLookup(null)
      form.setFieldsValue({
        nomorRekeningKredit: undefined,
        coaBankLeafId: v,
        coaPenempatanId: undefined,
      })
      void reloadHistori(null)
    } else {
      form.setFieldsValue({ coaBankLeafId: undefined, coaPenempatanId: undefined })
    }
  }

  const refreshAfterPost = async () => {
    if (lookup) {
      const refreshed = await lookupRekeningPendapatan(lookup.nomorRekeningKredit)
      setLookup(refreshed)
      await reloadHistori(refreshed.loanContractId)
    } else {
      await reloadHistori(null)
    }
    form.setFieldsValue({
      nominal: undefined,
      keterangan: undefined,
      coaPenempatanId: undefined,
    })
    void reloadPenempatan()
  }

  const openOtorWindow = async (values: FormValues) => {
    try {
      const list = await listKandidat('OTOR_TRANSAKSI', values.nominal, 'PENDAPATAN')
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

  const buildPayload = (values: FormValues) => {
    const ch = resolveChannel(
      lookup?.nomorRekeningKredit ?? values.nomorRekeningKredit,
      values.coaBankLeafId,
    )
    if (ch === 'TITIPAN' && values.coaBankLeafId != null) {
      throw new Error('Sumber dana tidak boleh mengisi norek dan bank sekaligus.')
    }
    if (!values.coaPenempatanId) {
      throw new Error('COA penempatan dana wajib dipilih')
    }
    return {
      nomorRekeningKredit: ch === 'TITIPAN' ? lookup!.nomorRekeningKredit : null,
      coaBankLeafId: ch === 'NON_TUNAI' ? values.coaBankLeafId : null,
      coaPenempatanId: values.coaPenempatanId,
      nominal: values.nominal,
      keterangan: values.keterangan.trim(),
    }
  }

  const onSubmit = async () => {
    const values = await form.validateFields()
    const ch = resolveChannel(
      lookup?.nomorRekeningKredit ?? values.nomorRekeningKredit,
      values.coaBankLeafId,
    )
    if (ch === 'TITIPAN' && !lookup) {
      message.warning('Lookup rekening dulu untuk sumber titipan')
      return
    }
    if (ch === 'TITIPAN' && lookup && values.nominal > lookup.saldoTitipan) {
      message.error(
        `Saldo titipan tidak mencukupi. Saldo: ${formatRp(lookup.saldoTitipan)}, nominal: ${formatRp(values.nominal)}.`,
      )
      return
    }
    if (needsOtor(limitPendapatan, values.nominal)) {
      await openOtorWindow(values)
      return
    }
    setSaving(true)
    try {
      const res = await createPendapatan(buildPayload(values))
      message.success(res.message)
      await refreshAfterPost()
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal pendapatan')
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
      const res = await createPendapatan({
        ...buildPayload(pendingValues),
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
          nominal: undefined,
          keterangan: undefined,
          coaPenempatanId: undefined,
        })
      }
    } catch (err) {
      if (err instanceof Error) message.error(err.message)
    } finally {
      setSaving(false)
    }
  }

  const columns: ColumnsType<TransaksiIncome> = [
    { title: 'Tanggal', dataIndex: 'tanggalTransaksi', width: 120 },
    {
      title: 'Sumber',
      dataIndex: 'channel',
      width: 110,
      render: (v: string) => channelHistoriLabel(v),
    },
    {
      title: 'Norek',
      dataIndex: 'nomorRekeningKredit',
      width: 120,
      render: (v: string | null) => v ?? '-',
    },
    {
      title: 'Nominal',
      dataIndex: 'nominal',
      width: 140,
      render: (v: number) => formatRp(v),
    },
    { title: 'Status', dataIndex: 'status', width: 100 },
    { title: 'Keterangan', dataIndex: 'keterangan' },
  ]

  const bankDisabled = !!lookup || bankOptions.length === 0
  const norekDisabled = coaBankLeafId != null

  return (
    <div>
      <Title level={3} style={{ marginTop: 0 }}>
        Transaksi Pendapatan
      </Title>
      <Paragraph type="secondary">
        Sumber dana (norek / bank / kosong=tunai) + penempatan dana (COA leaf). Limit Pendapatan
        Anda:{' '}
        {limitPendapatan == null ? 'kosong (semua wajib otor)' : formatRp(limitPendapatan)}
      </Paragraph>

      <Form form={form} layout="vertical" style={{ maxWidth: 560 }}>
        <Divider orientation="left">Sumber dana</Divider>

        <Form.Item
          name="nomorRekeningKredit"
          label="Nomor rekening (opsional — debet titipan)"
          extra="Terisi = via Titipan. Kosongkan jika Tunai atau Non Tunai."
        >
          <Input
            placeholder="Contoh: 0100001"
            disabled={norekDisabled}
            onPressEnter={() => void doLookup()}
            addonAfter={
              lookup ? (
                <Button type="link" onClick={clearTitipanSumber} style={{ padding: 0 }}>
                  Hapus
                </Button>
              ) : (
                <Button
                  type="link"
                  loading={looking}
                  disabled={norekDisabled}
                  onClick={() => void doLookup()}
                  style={{ padding: 0 }}
                >
                  Cari
                </Button>
              )
            }
          />
        </Form.Item>

        {lookup && (
          <Alert
            type="info"
            showIcon
            style={{ marginBottom: 16 }}
            message={
              <div>
                <div>
                  Nasabah: {lookup.debtorCif ?? '-'} — {lookup.debtorNama ?? '-'}
                </div>
                <div>
                  Kontrak: {lookup.nomorKontrak ?? '-'} / {lookup.noReferensiInternal} [
                  {lookup.status}]
                </div>
                <div>
                  <Text strong>Saldo titipan: {formatRp(lookup.saldoTitipan)}</Text>
                </div>
              </div>
            }
          />
        )}

        <Form.Item
          name="coaBankLeafId"
          label="COA bank (opsional — Non Tunai)"
          extra={
            bankLoadError
              ? bankLoadError
              : 'Terisi = Non Tunai. Tidak bisa digabung dengan norek. Kosong + tanpa norek = Tunai.'
          }
          validateStatus={bankLoadError ? 'warning' : undefined}
        >
          <LongLabelSelect
            allowClear
            showSearch
            optionFilterProp="label"
            options={bankOptions}
            placeholder="Kosongkan kecuali Non Tunai"
            disabled={bankDisabled}
            onChange={(v) => onBankChange(v ?? null)}
          />
        </Form.Item>

        <Alert
          type={channel === 'TUNAI' ? 'success' : 'info'}
          showIcon
          style={{ marginBottom: 16 }}
          message={channelLabel(channel)}
        />

        <Divider orientation="left">Penempatan dana</Divider>

        <Form.Item
          name="coaPenempatanId"
          label="COA penempatan (kredit)"
          rules={[{ required: true, message: 'COA penempatan dana wajib dipilih' }]}
          extra="Leaf bebas kecuali Titipan, COA sumber, Kas Kasanah, dan pohon Penarikan Non Tunai."
        >
          <LongLabelSelect
            showSearch
            optionFilterProp="label"
            options={penempatanOptions}
            placeholder={penempatanLoading ? 'Memuat…' : 'Pilih COA leaf'}
            loading={penempatanLoading}
            disabled={penempatanOptions.length === 0}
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
        >
          <Input.TextArea rows={2} maxLength={1000} />
        </Form.Item>

        <Button type="primary" loading={saving} onClick={() => void onSubmit()}>
          Catat pendapatan
        </Button>
      </Form>

      <Title level={5} style={{ marginTop: 32 }}>
        {lookup ? 'Histori pendapatan (rekening ini)' : 'Histori pendapatan hari ini'}
      </Title>
      <Table
        rowKey="id"
        size="small"
        pagination={{ pageSize: 8 }}
        columns={columns}
        dataSource={histori}
      />

      <Modal
        title="Window otor — Pendapatan overlimit"
        open={otorOpen}
        onCancel={() => setOtorOpen(false)}
        footer={null}
        destroyOnClose
      >
        <Paragraph type="secondary">
          Nominal: {pendingValues ? formatRp(pendingValues.nominal) : '-'} ·{' '}
          {pendingValues
            ? channelLabel(
                resolveChannel(
                  lookup?.nomorRekeningKredit ?? pendingValues.nomorRekeningKredit,
                  pendingValues.coaBankLeafId,
                ),
              )
            : ''}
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
                  : 'User ber-hak otorisasi transaksi + limit pendapatan ≥ nominal'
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
