import { useCallback, useEffect, useMemo, useState } from 'react'
import { App, Button, Form, Input, Modal, Typography } from 'antd'
import { useAuth } from '../../auth/AuthContext'
import { listKandidat, type OtorisasiKandidat } from '../../api/otorisasi'
import { getMasterPembukuanBdd, type MasterPembukuanBdd } from '../../api/masterPembukuan'
import {
  createBdd,
  listBddLeafOptions,
  listBddPair1DebetOptions,
  previewBdd,
  type AmorFlatPreviewResponse,
  type CoaNode,
} from '../../api/pembukuanAmor'
import {
  AmorFlatTransaksiForm,
  type AmorFlatFormValues,
} from '../../components/pembukuan/AmorFlatTransaksiForm'
import { AmorFlatPreviewModal } from '../../components/pembukuan/AmorFlatPreviewModal'
import { LongLabelSelect } from '../../components/form/LongLabelSelect'

const { Title, Paragraph } = Typography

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

/**
 * Transaksi BDD — form tunggal, amortisasi flat.
 * Preview dry-run + create/otorisasi (OTOR_TRANSAKSI / LimitJenis BDD).
 */
export function TransaksiBddPage() {
  const { message } = App.useApp()
  const { user } = useAuth()
  const limitBdd = user?.limits?.limitBdd ?? null

  const [master, setMaster] = useState<MasterPembukuanBdd | null>(null)
  const [pair1DebetOptions, setPair1DebetOptions] = useState<CoaNode[]>([])
  const [leafOptions, setLeafOptions] = useState<CoaNode[]>([])
  const [optionsLoading, setOptionsLoading] = useState(false)
  const [coaGateError, setCoaGateError] = useState<string | null>(null)

  const [form] = Form.useForm<AmorFlatFormValues>()
  const [otorForm] = Form.useForm<OtorForm>()
  const [saving, setSaving] = useState(false)
  const [otorOpen, setOtorOpen] = useState(false)
  const [kandidat, setKandidat] = useState<OtorisasiKandidat[]>([])
  const [pendingValues, setPendingValues] = useState<AmorFlatFormValues | null>(null)

  const [previewOpen, setPreviewOpen] = useState(false)
  const [previewLoading, setPreviewLoading] = useState(false)
  const [previewData, setPreviewData] = useState<AmorFlatPreviewResponse | null>(null)
  const [previewKeterangan, setPreviewKeterangan] = useState<string | null>(null)

  const masterIncomplete = !master?.lengkap || coaGateError === 'COA Belum diatur'

  const masterAlertMessage = masterIncomplete
    ? 'COA Belum diatur — atur induk BDD di Master Pembukuan → BDD sebelum transaksi.'
    : 'COA BDD siap — Pair 1 Debet di bawah induk Master; Pair 1 Kredit / Pair 2 bebas (kecuali Master Transaksi).'

  const coaLabels = useMemo(() => {
    const map = new Map<number, string>()
    for (const n of [...pair1DebetOptions, ...leafOptions]) {
      map.set(n.id, `${n.kode} — ${n.nama}`)
    }
    return map
  }, [pair1DebetOptions, leafOptions])

  const loadAll = useCallback(async () => {
    setOptionsLoading(true)
    setCoaGateError(null)
    try {
      const masterData = await getMasterPembukuanBdd()
      setMaster(masterData)
      if (!masterData.lengkap) {
        setPair1DebetOptions([])
        setLeafOptions([])
        return
      }
      const [pair1, leaves] = await Promise.all([
        listBddPair1DebetOptions(),
        listBddLeafOptions(),
      ])
      setPair1DebetOptions(pair1)
      setLeafOptions(leaves)
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Gagal memuat data BDD'
      if (msg === 'COA Belum diatur') {
        setCoaGateError(msg)
        setPair1DebetOptions([])
        setLeafOptions([])
      } else {
        message.error(msg)
      }
    } finally {
      setOptionsLoading(false)
    }
  }, [message])

  useEffect(() => {
    void loadAll()
  }, [loadAll])

  const buildPayload = (values: AmorFlatFormValues) => ({
    keterangan: values.keterangan.trim(),
    nominal: values.nominal,
    jangkaWaktuBulan: values.jangkaWaktuBulan,
    amorMulai: values.amorMulai,
    coaPair1DebetId: values.coaPair1DebetId,
    coaPair1KreditId: values.coaPair1KreditId,
    coaPair2DebetId: values.coaPair2DebetId,
    coaPair2KreditId: values.coaPair2KreditId,
  })

  const resetFormAfterSuccess = () => {
    form.resetFields()
    form.setFieldsValue({ amorMulai: 'AKHIR_BULAN_INI' })
  }

  const onPreview = async () => {
    try {
      const values = await form.validateFields()
      setPreviewLoading(true)
      setPreviewOpen(true)
      setPreviewData(null)
      const res = await previewBdd(buildPayload(values))
      setPreviewData(res)
      setPreviewKeterangan(values.keterangan.trim())
    } catch (err) {
      if (err instanceof Error && 'errorFields' in err) {
        return
      }
      setPreviewOpen(false)
      message.error(err instanceof Error ? err.message : 'Gagal memuat preview')
    } finally {
      setPreviewLoading(false)
    }
  }

  const openOtorWindow = async (values: AmorFlatFormValues) => {
    try {
      const list = await listKandidat('OTOR_TRANSAKSI', values.nominal, 'BDD')
      setKandidat(list)
      setPendingValues(values)
      otorForm.resetFields()
      setOtorOpen(true)
      if (list.length === 0) {
        message.warning('Tidak ada tukang otor dengan limit BDD mencukupi.')
      } else {
        message.info('Nominal melebihi limit transaksi. Pilih tukang otor.')
      }
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat kandidat otor')
    }
  }

  const onSubmit = async () => {
    try {
      const values = await form.validateFields()
      if (needsOtor(limitBdd, values.nominal)) {
        await openOtorWindow(values)
        return
      }
      setSaving(true)
      const res = await createBdd(buildPayload(values))
      message.success(res.message)
      resetFormAfterSuccess()
    } catch (err) {
      if (err instanceof Error && 'errorFields' in err) return
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan BDD')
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
      const res = await createBdd({
        ...buildPayload(pendingValues),
        assigneeUserId: v.assigneeUserId,
        jalur,
        password: v.password,
      })
      message.success(res.message)
      setOtorOpen(false)
      setPendingValues(null)
      resetFormAfterSuccess()
    } catch (err) {
      if (err instanceof Error && !('errorFields' in err)) {
        message.error(err.message)
      }
    } finally {
      setSaving(false)
    }
  }

  return (
    <div>
      <Title level={3} style={{ marginTop: 0 }}>
        Transaksi BDD
      </Title>
      <Paragraph type="secondary">
        Catat Biaya Dibayar Dimuka dengan amortisasi flat. Limit BDD Anda:{' '}
        {limitBdd == null ? 'kosong (semua wajib otor)' : formatRp(limitBdd)}
      </Paragraph>

      <AmorFlatTransaksiForm
        form={form}
        pair1DebetOptions={pair1DebetOptions}
        leafOptions={leafOptions}
        optionsLoading={optionsLoading}
        masterIncomplete={masterIncomplete}
        masterAlertMessage={masterAlertMessage}
        previewLoading={previewLoading}
        submitLoading={saving}
        onPreview={() => void onPreview()}
        onSubmit={() => void onSubmit()}
      />

      <AmorFlatPreviewModal
        open={previewOpen}
        title="Preview Jadwal BDD"
        loading={previewLoading}
        data={previewData}
        coaLabels={coaLabels}
        keterangan={previewKeterangan}
        onClose={() => setPreviewOpen(false)}
      />

      <Modal
        title="Window otor — BDD"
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
                  : 'User ber-hak otorisasi transaksi + limit BDD ≥ nominal'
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
            Setuju langsung (MEJA)
          </Button>
        </Form>
      </Modal>
    </div>
  )
}
