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
  /** Hanya mode pengaturan Inventaris. */
  keteranganPenyelesaian?: string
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
  /**
   * `create` (default): alur buat baru.
   * `pengaturan`: autofill terkunci; Simpan/otor mati; Penyelesaian + keterangan penyelesaian aktif.
   */
  mode?: 'create' | 'pengaturan'
  penyelesaianLoading?: boolean
  onPreview: () => void
  onSubmit: () => void
  /** Mode pengaturan — tombol Penyelesaian (POST di Phase 4). */
  onPenyelesaian?: () => void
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
  mode = 'create',
  penyelesaianLoading = false,
  onPreview,
  onSubmit,
  onPenyelesaian,
}: Props) {
  const pair1DebetSelect = useMemo(() => toOptions(pair1DebetOptions), [pair1DebetOptions])
  const leafSelect = useMemo(() => toOptions(leafOptions), [leafOptions])

  const isPengaturan = mode === 'pengaturan'
  const formDisabled = masterIncomplete && !isPengaturan
  const fieldsLocked = isPengaturan || formDisabled
  const nominalMinMessage =
    minNominal > 1
      ? `Nominal harus bilangan bulat rupiah ≥ ${minNominal.toLocaleString('id-ID')} (Rp1 disisihkan sebagai penyisihan aset aktif)`
      : 'Nominal harus bilangan bulat rupiah > 0'

  return (
    <>
      <Alert
        type={isPengaturan ? 'info' : masterIncomplete ? 'warning' : 'success'}
        showIcon
        style={{ marginBottom: 16 }}
        message={
          isPengaturan
            ? 'Mode pengaturan — data terkunci. Isi keterangan penyelesaian lalu klik Penyelesaian (eksekusi backend di Phase 4).'
            : masterAlertMessage
        }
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
            { required: !isPengaturan, message: 'Keterangan wajib diisi' },
            { max: 1000, message: 'Keterangan maksimal 1000 karakter' },
          ]}
        >
          <Input.TextArea
            rows={2}
            maxLength={1000}
            showCount
            placeholder="Uraian transaksi"
            disabled={fieldsLocked}
          />
        </Form.Item>

        <Form.Item
          name="nominal"
          label="Nominal"
          rules={[
            { required: !isPengaturan, message: 'Nominal wajib diisi' },
            {
              validator: async (_, value) => {
                if (isPengaturan || value == null) return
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
            disabled={fieldsLocked}
          />
        </Form.Item>

        <Form.Item
          name="jangkaWaktuBulan"
          label="Jangka waktu (bulan)"
          rules={[
            { required: !isPengaturan, message: 'Jangka waktu wajib diisi' },
            {
              type: 'number',
              min: 1,
              max: 600,
              message: 'Jangka waktu 1–600 bulan',
            },
          ]}
        >
          <InputNumber
            style={{ width: '100%' }}
            min={1}
            max={600}
            step={1}
            precision={0}
            disabled={fieldsLocked}
          />
        </Form.Item>

        <Form.Item
          name="amorMulai"
          label="Amor mulai"
          rules={[{ required: !isPengaturan, message: 'Amor mulai wajib dipilih' }]}
          extra="Setiap jatuh tempo = akhir bulan. Basis bulan mengikuti pilihan di atas."
        >
          <LongLabelSelect
            options={AMOR_MULAI_OPTIONS}
            placeholder="Pilih basis bulan"
            disabled={fieldsLocked}
          />
        </Form.Item>

        <Form.Item label="Mode amortisasi">
          <Input value="Amor flat" disabled />
        </Form.Item>

        <Divider orientation="left">Pair 1 (saat otorisasi)</Divider>

        <Form.Item
          name="coaPair1DebetId"
          label="Pair 1 Debet"
          rules={[{ required: !isPengaturan, message: 'Pair 1 Debet wajib dipilih' }]}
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
            disabled={fieldsLocked || (!isPengaturan && pair1DebetSelect.length === 0)}
          />
        </Form.Item>

        <Form.Item
          name="coaPair1KreditId"
          label="Pair 1 Kredit"
          rules={[{ required: !isPengaturan, message: 'Pair 1 Kredit wajib dipilih' }]}
          extra="Leaf bebas — tanpa COA Master Transaksi (Titipan Nasabah, Kas, Non Tunai)."
        >
          <LongLabelSelect
            showSearch
            optionFilterProp="label"
            options={leafSelect}
            placeholder={optionsLoading ? 'Memuat…' : 'Pilih COA leaf'}
            loading={optionsLoading}
            disabled={fieldsLocked || (!isPengaturan && leafSelect.length === 0)}
          />
        </Form.Item>

        <Divider orientation="left">Pair 2 — amor (EOD per JT)</Divider>

        <Form.Item
          name="coaPair2DebetId"
          label="Pair 2 Debet"
          rules={[{ required: !isPengaturan, message: 'Pair 2 Debet wajib dipilih' }]}
          extra="Leaf bebas — tanpa COA Master Transaksi (Titipan Nasabah, Kas, Non Tunai)."
        >
          <LongLabelSelect
            showSearch
            optionFilterProp="label"
            options={leafSelect}
            placeholder={optionsLoading ? 'Memuat…' : 'Pilih COA leaf'}
            loading={optionsLoading}
            disabled={fieldsLocked || (!isPengaturan && leafSelect.length === 0)}
          />
        </Form.Item>

        <Form.Item
          name="coaPair2KreditId"
          label="Pair 2 Kredit"
          rules={[{ required: !isPengaturan, message: 'Pair 2 Kredit wajib dipilih' }]}
          extra="Leaf bebas (boleh berbeda dari Pair 1 Debet) — tanpa COA Master Transaksi."
        >
          <LongLabelSelect
            showSearch
            optionFilterProp="label"
            options={leafSelect}
            placeholder={optionsLoading ? 'Memuat…' : 'Pilih COA leaf'}
            loading={optionsLoading}
            disabled={fieldsLocked || (!isPengaturan && leafSelect.length === 0)}
          />
        </Form.Item>

        {isPengaturan ? (
          <>
            <Divider orientation="left">Penyelesaian</Divider>
            <Form.Item
              name="keteranganPenyelesaian"
              label="Keterangan penyelesaian"
              rules={[
                { required: true, message: 'Keterangan penyelesaian wajib diisi' },
                { max: 1000, message: 'Keterangan penyelesaian maksimal 1000 karakter' },
              ]}
              extra="Alasan penyelesaian (dijual/rusak/dll.) — dipakai di jurnal penyelesaian (Phase 4)."
            >
              <Input.TextArea
                rows={2}
                maxLength={1000}
                showCount
                placeholder="Contoh: Dijual / Rusak / Hapus buku — uraikan alasan"
                disabled={false}
              />
            </Form.Item>
          </>
        ) : null}

        <Space wrap>
          <Button
            onClick={() => void onPreview()}
            loading={previewLoading}
            disabled={isPengaturan ? false : formDisabled}
          >
            {isPengaturan ? 'Lihat Jadwal' : 'Preview Jadwal'}
          </Button>
          {!isPengaturan ? (
            <Button
              type="primary"
              onClick={() => void onSubmit()}
              loading={submitLoading}
              disabled={formDisabled}
            >
              Simpan
            </Button>
          ) : (
            <Button
              type="primary"
              danger
              onClick={() => void onPenyelesaian?.()}
              loading={penyelesaianLoading}
            >
              Penyelesaian
            </Button>
          )}
        </Space>
      </Form>
    </>
  )
}
