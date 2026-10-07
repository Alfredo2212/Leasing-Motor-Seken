import { useCallback, useEffect, useMemo, useState } from 'react'
import { App, Button, Form, Input, Modal, Tabs, Typography } from 'antd'
import { useAuth } from '../../auth/AuthContext'
import { listKandidat, type OtorisasiKandidat } from '../../api/otorisasi'
import {
  getMasterPembukuanInventaris,
  type MasterPembukuanInventaris,
} from '../../api/masterPembukuan'
import {
  createInventaris,
  listInventarisLeafOptions,
  listInventarisPair1DebetOptions,
  previewInventaris,
  type AmorFlatPreviewResponse,
  type CoaNode,
  type InventarisJenis,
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

function jenisLabel(jenis: InventarisJenis) {
  return jenis === 'BERWUJUD' ? 'Berwujud' : 'Tidak Berwujud'
}

function needsOtor(limit: number | null | undefined, nominal: number): boolean {
  if (limit == null) return true
  return nominal > limit
}

/**
 * Transaksi Inventaris — tabs Berwujud / Tidak Berwujud.
 * Preview dry-run + create/otorisasi (OTOR_TRANSAKSI / LimitJenis INVENTARIS).
 */
export function TransaksiInventarisPage() {
  const { message } = App.useApp()
  const { user } = useAuth()
  const limitInventaris = user?.limits?.limitInventaris ?? null

  const [jenis, setJenis] = useState<InventarisJenis>('BERWUJUD')
  const [master, setMaster] = useState<MasterPembukuanInventaris | null>(null)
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

  const masterLengkap =
    jenis === 'BERWUJUD'
      ? Boolean(master?.berwujudLengkap)
      : Boolean(master?.tidakBerwujudLengkap)

  const masterIncomplete = !masterLengkap || coaGateError === 'COA Belum diatur'

  const masterAlertMessage = masterIncomplete
    ? `COA Belum diatur — atur induk ${jenisLabel(jenis)} di Master Pembukuan → Inventaris sebelum transaksi.`
    : `COA ${jenisLabel(jenis)} siap — Pair 1 Debet di bawah induk Master; Pair 1 Kredit / Pair 2 bebas (kecuali Master Transaksi).`

  const coaLabels = useMemo(() => {
    const map = new Map<number, string>()
    for (const n of [...pair1DebetOptions, ...leafOptions]) {
      map.set(n.id, `${n.kode} — ${n.nama}`)
    }
    return map
  }, [pair1DebetOptions, leafOptions])

  const loadForJenis = useCallback(
    async (activeJenis: InventarisJenis) => {
      setOptionsLoading(true)
      setCoaGateError(null)
      try {
        const masterData = await getMasterPembukuanInventaris()
        setMaster(masterData)
        const lengkap =
          activeJenis === 'BERWUJUD'
            ? masterData.berwujudLengkap
            : masterData.tidakBerwujudLengkap
        if (!lengkap) {
          setPair1DebetOptions([])
          setLeafOptions([])
          return
        }
        const [pair1, leaves] = await Promise.all([
          listInventarisPair1DebetOptions(activeJenis),
          listInventarisLeafOptions(),
        ])
        setPair1DebetOptions(pair1)
        setLeafOptions(leaves)
      } catch (err) {
        const msg = err instanceof Error ? err.message : 'Gagal memuat opsi COA'
        setPair1DebetOptions([])
        setLeafOptions([])
        if (msg === 'COA Belum diatur') {
          setCoaGateError(msg)
        } else {
          message.error(msg)
        }
      } finally {
        setOptionsLoading(false)
      }
    },
    [message],
  )

  useEffect(() => {
    form.resetFields()
    form.setFieldsValue({ amorMulai: 'AKHIR_BULAN_INI' })
    void loadForJenis(jenis)
  }, [jenis, form, loadForJenis])

  const buildPayload = (values: AmorFlatFormValues) => ({
    jenis,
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
      const res = await previewInventaris(buildPayload(values))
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
      const list = await listKandidat('OTOR_TRANSAKSI', values.nominal, 'INVENTARIS')
      setKandidat(list)
      setPendingValues(values)
      otorForm.resetFields()
      setOtorOpen(true)
      if (list.length === 0) {
        message.warning('Tidak ada tukang otor dengan limit Inventaris mencukupi.')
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
      if (needsOtor(limitInventaris, values.nominal)) {
        await openOtorWindow(values)
        return
      }
      setSaving(true)
      const res = await createInventaris(buildPayload(values))
      message.success(res.message)
      resetFormAfterSuccess()
    } catch (err) {
      if (err instanceof Error && 'errorFields' in err) return
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan Inventaris')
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
      const res = await createInventaris({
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
        Transaksi Inventaris
      </Title>
      <Paragraph type="secondary">
        Catat inventaris berwujud / tidak berwujud dengan amortisasi flat. Limit Inventaris Anda:{' '}
        {limitInventaris == null ? 'kosong (semua wajib otor)' : formatRp(limitInventaris)}
      </Paragraph>

      <Tabs
        activeKey={jenis}
        onChange={(key) => setJenis(key as InventarisJenis)}
        items={[
          { key: 'BERWUJUD', label: 'Berwujud' },
          { key: 'TIDAK_BERWUJUD', label: 'Tidak Berwujud' },
        ]}
        style={{ marginBottom: 8 }}
      />

      <AmorFlatTransaksiForm
        form={form}
        pair1DebetOptions={pair1DebetOptions}
        leafOptions={leafOptions}
        optionsLoading={optionsLoading}
        masterIncomplete={masterIncomplete}
        masterAlertMessage={masterAlertMessage}
        previewLoading={previewLoading}
        submitLoading={saving}
        minNominal={2}
        onPreview={() => void onPreview()}
        onSubmit={() => void onSubmit()}
      />

      <AmorFlatPreviewModal
        open={previewOpen}
        title={`Preview Jadwal Inventaris — ${jenisLabel(jenis)}`}
        loading={previewLoading}
        data={previewData}
        coaLabels={coaLabels}
        keterangan={previewKeterangan}
        onClose={() => setPreviewOpen(false)}
      />

      <Modal
        title={`Window otor — Inventaris ${jenisLabel(jenis)}`}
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
                  : 'User ber-hak otorisasi transaksi + limit Inventaris ≥ nominal'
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
