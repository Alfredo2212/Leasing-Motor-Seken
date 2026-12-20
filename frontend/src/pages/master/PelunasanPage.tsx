import { useEffect, useState } from 'react'
import { Alert, App, Button, Form, InputNumber, Select, Space, Typography } from 'antd'
import { listCoaLeaves, type CoaNode } from '../../api/coa'
import {
  listProduk,
  updateProdukPelunasan,
  type Produk,
} from '../../api/master'
import styles from '../setting/SettingPage.module.css'

const { Text } = Typography

const MODE_BUNGA = [
  { value: 'BUNGA_SAMPAI_JTO_LEWAT', label: 'Mode 1 — bunga sampai JTO terakhir yang sudah lewat' },
  { value: 'BUNGA_SAMPAI_AKHIR_KONTRAK', label: 'Mode 2 — bunga sampai akhir kontrak' },
  { value: 'BUNGA_PROPORSIONAL', label: 'Mode 3 — bunga proporsional (periode berjalan)' },
]

const MODE_PENALTY = [
  {
    value: 'SISA_POKOK',
    label: 'Sisa Pokok — Σ sisa pokok angsuran belum lunas',
  },
  {
    value: 'SISA_POKOK_EFEKTIF',
    label: 'Sisa Pokok Ef. — Σ sisa pokok angsuran dengan JTO setelah tanggal sistem',
  },
]

type FormValues = {
  modeBungaPelunasan: string
  modePenaltyPelunasan: string
  penaltyPctDefault: number
  penaltyCoaDebitId?: number | null
  penaltyCoaCreditId?: number | null
}

export function PelunasanPage() {
  const { message } = App.useApp()
  const [form] = Form.useForm<FormValues>()
  const [produkList, setProdukList] = useState<Produk[]>([])
  const [productId, setProductId] = useState<number | null>(null)
  const [leaves, setLeaves] = useState<CoaNode[]>([])
  const [loading, setLoading] = useState(false)
  const [saving, setSaving] = useState(false)

  const selected = produkList.find((p) => p.id === productId) ?? null

  const load = async () => {
    setLoading(true)
    try {
      const [produk, leafList] = await Promise.all([listProduk(), listCoaLeaves()])
      setProdukList(produk)
      setLeaves(leafList)
      const first = produk[0]
      if (first) {
        setProductId(first.id)
        fillForm(first)
      }
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat pengaturan pelunasan')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
  }, [])

  const fillForm = (p: Produk) => {
    form.setFieldsValue({
      modeBungaPelunasan: p.modeBungaPelunasan ?? 'BUNGA_SAMPAI_JTO_LEWAT',
      modePenaltyPelunasan: p.modePenaltyPelunasan ?? 'SISA_POKOK_EFEKTIF',
      penaltyPctDefault: p.penaltyPctDefault ?? 0,
      penaltyCoaDebitId: p.penaltyCoaDebitId,
      penaltyCoaCreditId: p.penaltyCoaCreditId,
    })
  }

  const onSelectProduct = (id: number) => {
    setProductId(id)
    const p = produkList.find((x) => x.id === id)
    if (p) fillForm(p)
  }

  const onSave = async () => {
    if (productId == null) {
      message.warning('Pilih produk terlebih dahulu.')
      return
    }
    try {
      const values = await form.validateFields()
      setSaving(true)
      const result = await updateProdukPelunasan(productId, {
        modeBungaPelunasan: values.modeBungaPelunasan,
        modePenaltyPelunasan: values.modePenaltyPelunasan,
        penaltyPctDefault: values.penaltyPctDefault,
        penaltyCoaDebitId: values.penaltyCoaDebitId ?? null,
        penaltyCoaCreditId: values.penaltyCoaCreditId ?? null,
      })
      message.success(result.message)
      setProdukList((prev) => prev.map((p) => (p.id === result.produk.id ? result.produk : p)))
      fillForm(result.produk)
    } catch (err) {
      if (err instanceof Error) message.error(err.message)
    } finally {
      setSaving(false)
    }
  }

  const leafOptions = leaves
    .filter((l) => !l.khasanah)
    .map((l) => ({
      value: l.id,
      label: `${l.kode} — ${l.nama}`,
    }))

  return (
    <div className={`${styles.panel} ${styles.panelNarrow}`}>
      <Alert
        type="info"
        showIcon
        style={{ marginBottom: 16 }}
        message="Pengaturan per produk: mode bunga, mode penalty, penalty %, dan pasangan COA penalty. COA pokok/bunga/denda diambil dari Master Produk (pelunasan pokok = reverse)."
      />
      <Form layout="vertical" disabled={loading}>
        <Form.Item label="Produk" required>
          <Select
            style={{ width: '100%' }}
            value={productId ?? undefined}
            options={produkList.map((p) => ({
              value: p.id,
              label: `${p.kode} — ${p.nama}${p.pelunasanLengkap ? '' : ' (belum lengkap)'}`,
            }))}
            onChange={onSelectProduct}
            placeholder="Pilih produk"
          />
        </Form.Item>
      </Form>

      {selected && (
        <Space style={{ marginBottom: 12 }}>
          <Text type={selected.pokokCoaLengkap ? 'success' : 'warning'}>
            Pokok: {selected.pokokCoaLengkap ? 'OK' : 'belum'}
          </Text>
          <Text type={selected.bungaCoaLengkap ? 'success' : 'warning'}>
            Bunga: {selected.bungaCoaLengkap ? 'OK' : 'belum'}
          </Text>
          <Text type={selected.dendaCoaLengkap ? 'success' : 'warning'}>
            Denda: {selected.dendaCoaLengkap ? 'OK' : 'belum'}
          </Text>
        </Space>
      )}

      <Form form={form} layout="vertical" disabled={loading || productId == null}>
        <Form.Item
          name="modeBungaPelunasan"
          label="Mode bunga"
          rules={[{ required: true, message: 'Mode bunga wajib diisi' }]}
        >
          <Select options={MODE_BUNGA} />
        </Form.Item>
        <Form.Item
          name="modePenaltyPelunasan"
          label="Mode penalty"
          rules={[{ required: true, message: 'Mode penalty wajib diisi' }]}
          extra="Dasar penalty = pokok saja (bukan pokok + bunga). Mode menentukan mana sisa pokok yang dijumlahkan."
        >
          <Select options={MODE_PENALTY} />
        </Form.Item>
        <Form.Item
          name="penaltyPctDefault"
          label="Penalty % default"
          rules={[{ required: true, message: 'Penalty % wajib diisi' }]}
          extra="Label UI: penalty (bukan fee). Boleh di-override di layar pelunasan."
        >
          <InputNumber min={0} step={0.1} style={{ width: '100%' }} />
        </Form.Item>
        <Form.Item name="penaltyCoaDebitId" label="COA Penalty — Debet">
          <Select allowClear showSearch optionFilterProp="label" options={leafOptions} />
        </Form.Item>
        <Form.Item name="penaltyCoaCreditId" label="COA Penalty — Kredit">
          <Select allowClear showSearch optionFilterProp="label" options={leafOptions} />
        </Form.Item>
        <Button type="primary" loading={saving} onClick={() => void onSave()}>
          Simpan
        </Button>
      </Form>
    </div>
  )
}
