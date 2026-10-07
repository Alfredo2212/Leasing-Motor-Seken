import { useMemo } from 'react'
import {
  Alert,
  Button,
  Divider,
  Form,
  Input,
  InputNumber,
  Space,
} from 'antd'
import type { FormInstance } from 'antd/es/form'
import type { AmorMulaiMode, CoaNode } from '../../api/pembukuanAmor'
import { LongLabelSelect } from '../form/LongLabelSelect'

export type AmorFlatFormValues = {
  keterangan: string
  nominal: number
  jangkaWaktuBulan: number
  amorMulai: AmorMulaiMode
  coaPair1DebetId: number
  coaPair1KreditId: number
  coaPair2DebetId: number
  coaPair2KreditId: number
}

const AMOR_MULAI_OPTIONS = [
  { value: 'AKHIR_BULAN_INI' as const, label: 'Akhir bulan ini' },
  { value: 'AKHIR_BULAN_BERIKUTNYA' as const, label: 'Akhir bulan berikutnya' },
]

function toOptions(nodes: CoaNode[]) {
  return nodes.map((n) => ({
    value: n.id,
    label: `${n.kode} — ${n.nama}`,
  }))
}

type Props = {
  form: FormInstance<AmorFlatFormValues>
  pair1DebetOptions: CoaNode[]
  leafOptions: CoaNode[]
  optionsLoading?: boolean
  masterIncomplete: boolean
  masterAlertMessage: string
  previewLoading?: boolean
  submitLoading?: boolean
  /** Inventaris: min 2 (Rp1 penyisihan). BDD: default 1. */
  minNominal?: number
  onPreview: () => void
  onSubmit: () => void
}

/**
 * Form bersama Inventaris / BDD: pairs COA + amor flat + preview/submit.
 */
export function AmorFlatTransaksiForm({
  form,
  pair1DebetOptions,
  leafOptions,
  optionsLoading = false,
  masterIncomplete,
  masterAlertMessage,
  previewLoading = false,
  submitLoading = false,
  minNominal = 1,
  onPreview,
  onSubmit,
}: Props) {
  const pair1DebetSelect = useMemo(() => toOptions(pair1DebetOptions), [pair1DebetOptions])
  const leafSelect = useMemo(() => toOptions(leafOptions), [leafOptions])

  const formDisabled = masterIncomplete
  const nominalMinMessage =
    minNominal > 1
      ? `Nominal harus bilangan bulat rupiah ≥ ${minNominal.toLocaleString('id-ID')} (Rp1 disisihkan sebagai penyisihan aset aktif)`
      : 'Nominal harus bilangan bulat rupiah > 0'

  return (
    <>
      <Alert
        type={masterIncomplete ? 'warning' : 'success'}
        showIcon
        style={{ marginBottom: 16 }}
        message={masterAlertMessage}
      />

      <Form
        form={form}
        layout="vertical"
        style={{ maxWidth: 560 }}
        disabled={formDisabled}
        initialValues={{ amorMulai: 'AKHIR_BULAN_INI' }}
      >
        <Form.Item
          name="keterangan"
          label="Keterangan"
          rules={[
            { required: true, message: 'Keterangan wajib diisi' },
            { max: 1000, message: 'Keterangan maksimal 1000 karakter' },
          ]}
        >
          <Input.TextArea rows={2} maxLength={1000} showCount placeholder="Uraian transaksi" />
        </Form.Item>

        <Form.Item
          name="nominal"
          label="Nominal"
          rules={[
            { required: true, message: 'Nominal wajib diisi' },
            {
              validator: async (_, value) => {
                if (value == null) return
                if (!Number.isInteger(value) || value < minNominal) {
                  throw new Error(nominalMinMessage)
                }
              },
            },
          ]}
          extra={
            minNominal > 1
              ? 'Jadwal amortisasi = nominal − Rp1. Rp1 residual = penyisihan aset aktif.'
              : undefined
          }
        >
          <InputNumber
            style={{ width: '100%' }}
            min={minNominal}
            step={1000}
            precision={0}
            placeholder="Nominal (Rp)"
          />
        </Form.Item>

        <Form.Item
          name="jangkaWaktuBulan"
          label="Jangka waktu (bulan)"
          rules={[
            { required: true, message: 'Jangka waktu wajib diisi' },
            {
              type: 'number',
              min: 1,
              max: 600,
              message: 'Jangka waktu 1–600 bulan',
            },
          ]}
        >
          <InputNumber style={{ width: '100%' }} min={1} max={600} step={1} precision={0} />
        </Form.Item>

        <Form.Item
          name="amorMulai"
          label="Amor mulai"
          rules={[{ required: true, message: 'Amor mulai wajib dipilih' }]}
          extra="Setiap jatuh tempo = akhir bulan. Basis bulan mengikuti pilihan di atas."
        >
          <LongLabelSelect options={AMOR_MULAI_OPTIONS} placeholder="Pilih basis bulan" />
        </Form.Item>

        <Form.Item label="Mode amortisasi">
          <Input value="Amor flat" disabled />
        </Form.Item>

        <Divider orientation="left">Pair 1 (saat otorisasi)</Divider>

        <Form.Item
          name="coaPair1DebetId"
          label="Pair 1 Debet"
          rules={[{ required: true, message: 'Pair 1 Debet wajib dipilih' }]}
          extra="Hanya leaf di bawah induk Master untuk jenis ini."
        >
          <LongLabelSelect
            showSearch
            optionFilterProp="label"
            options={pair1DebetSelect}
            placeholder={
              optionsLoading
                ? 'Memuat…'
                : pair1DebetSelect.length === 0
                  ? 'Tidak ada leaf — periksa Master'
                  : 'Pilih COA leaf'
            }
            loading={optionsLoading}
            disabled={formDisabled || pair1DebetSelect.length === 0}
          />
        </Form.Item>

        <Form.Item
          name="coaPair1KreditId"
          label="Pair 1 Kredit"
          rules={[{ required: true, message: 'Pair 1 Kredit wajib dipilih' }]}
          extra="Leaf bebas — tanpa COA Master Transaksi (Titipan Nasabah, Kas, Non Tunai)."
        >
          <LongLabelSelect
            showSearch
            optionFilterProp="label"
            options={leafSelect}
            placeholder={optionsLoading ? 'Memuat…' : 'Pilih COA leaf'}
            loading={optionsLoading}
            disabled={formDisabled || leafSelect.length === 0}
          />
        </Form.Item>

        <Divider orientation="left">Pair 2 — amor (EOD per JT)</Divider>

        <Form.Item
          name="coaPair2DebetId"
          label="Pair 2 Debet"
          rules={[{ required: true, message: 'Pair 2 Debet wajib dipilih' }]}
          extra="Leaf bebas — tanpa COA Master Transaksi (Titipan Nasabah, Kas, Non Tunai)."
        >
          <LongLabelSelect
            showSearch
            optionFilterProp="label"
            options={leafSelect}
            placeholder={optionsLoading ? 'Memuat…' : 'Pilih COA leaf'}
            loading={optionsLoading}
            disabled={formDisabled || leafSelect.length === 0}
          />
        </Form.Item>

        <Form.Item
          name="coaPair2KreditId"
          label="Pair 2 Kredit"
          rules={[{ required: true, message: 'Pair 2 Kredit wajib dipilih' }]}
          extra="Leaf bebas (boleh berbeda dari Pair 1 Debet) — tanpa COA Master Transaksi."
        >
          <LongLabelSelect
            showSearch
            optionFilterProp="label"
            options={leafSelect}
            placeholder={optionsLoading ? 'Memuat…' : 'Pilih COA leaf'}
            loading={optionsLoading}
            disabled={formDisabled || leafSelect.length === 0}
          />
        </Form.Item>

        <Space wrap>
          <Button
            onClick={() => void onPreview()}
            loading={previewLoading}
            disabled={formDisabled}
          >
            Preview Jadwal
          </Button>
          <Button
            type="primary"
            onClick={() => void onSubmit()}
            loading={submitLoading}
            disabled={formDisabled}
          >
            Simpan
          </Button>
        </Space>
      </Form>
    </>
  )
}
