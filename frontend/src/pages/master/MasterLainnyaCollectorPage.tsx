import { useEffect, useState } from 'react'
import { App, Button, Checkbox, Form, InputNumber, Switch, Typography } from 'antd'
import {
  getCollectorSettings,
  updateCollectorSettings,
  type CollectorKolFlags,
} from '../../api/collectorSettings'
import { useBranding } from '../../branding/BrandingContext'
import styles from '../setting/SettingPage.module.css'

const KOL_OPTIONS: { value: keyof CollectorKolFlags; label: string }[] = [
  { value: 'l', label: 'L' },
  { value: 'dpk', label: 'DPK' },
  { value: 'kl', label: 'KL' },
  { value: 'd', label: 'D' },
  { value: 'm', label: 'M' },
]

type FormValues = {
  poolX: number
  poolKol: (keyof CollectorKolFlags)[]
  setoranOn: boolean
  setoranX: number
  setoranKol: (keyof CollectorKolFlags)[]
  nplOn: boolean
  nplXmin: number
  nplW: number
}

function keysOf(flags: CollectorKolFlags): (keyof CollectorKolFlags)[] {
  return KOL_OPTIONS.filter((opt) => flags[opt.value]).map((opt) => opt.value)
}

function toFlags(keys: (keyof CollectorKolFlags)[] | undefined): CollectorKolFlags {
  const set = new Set(keys ?? [])
  return {
    l: set.has('l'),
    dpk: set.has('dpk'),
    kl: set.has('kl'),
    d: set.has('d'),
    m: set.has('m'),
  }
}

export function MasterLainnyaCollectorPage() {
  const { message } = App.useApp()
  const { edgeLicensed } = useBranding()
  const [form] = Form.useForm<FormValues>()
  const [loading, setLoading] = useState(false)
  const [saving, setSaving] = useState(false)
  const setoranOn = Form.useWatch('setoranOn', form)
  const nplOn = Form.useWatch('nplOn', form)

  const load = async () => {
    setLoading(true)
    try {
      const data = await getCollectorSettings()
      form.setFieldsValue({
        poolX: data.poolX,
        poolKol: keysOf(data.poolKol),
        setoranOn: data.setoranOn,
        setoranX: data.setoranX,
        setoranKol: keysOf(data.setoranKol),
        nplOn: data.nplOn,
        nplXmin: data.nplXmin,
        nplW: data.nplW,
      })
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat pengaturan Collector')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    if (edgeLicensed) void load()
  }, [edgeLicensed])

  const onSave = async () => {
    try {
      const values = await form.validateFields()
      setSaving(true)
      await updateCollectorSettings({
        poolX: values.poolX,
        poolKol: toFlags(values.poolKol),
        setoranOn: values.setoranOn,
        setoranX: values.setoranX,
        setoranKol: toFlags(values.setoranKol),
        nplOn: values.nplOn,
        nplXmin: values.nplXmin,
        nplW: values.nplW,
      })
      message.success('Pengaturan Collector disimpan. Push terkait dijadwalkan segera.')
    } catch (err) {
      if (err instanceof Error) message.error(err.message)
    } finally {
      setSaving(false)
    }
  }

  if (!edgeLicensed) {
    return (
      <div className={`${styles.panel} ${styles.panelNarrow}`} style={{ maxWidth: 720 }}>
        <Typography.Paragraph>
          Lisensi EDGE belum aktif. Aktifkan di Pengaturan → Lisensi.
        </Typography.Paragraph>
      </div>
    )
  }

  return (
    <div className={`${styles.panel} ${styles.panelNarrow}`} style={{ maxWidth: 720 }}>
      <Typography.Paragraph type="secondary">
        Filter Pool menentukan CIF yang muncul di Edge Collector. Cek Setoran dan Cek NPL hanya
        memengaruhi Pantau, bukan pencarian pool.
      </Typography.Paragraph>
      <Form form={form} layout="vertical" disabled={loading}>
        <Typography.Title level={5}>A. Pool Edge</Typography.Title>
        <Form.Item
          name="poolX"
          label="Hari tunggak … >= (X)"
          rules={[{ required: true, message: 'Hari tunggak Pool wajib diisi' }]}
        >
          <InputNumber min={0} style={{ width: '100%' }} />
        </Form.Item>
        <Form.Item
          name="poolKol"
          label="KOL"
          rules={[{ required: true, message: 'Centang minimal satu KOL untuk Pool Edge.' }]}
        >
          <Checkbox.Group
            options={KOL_OPTIONS.map((opt) => ({ label: opt.label, value: opt.value }))}
          />
        </Form.Item>

        <Typography.Title level={5}>B. Cek Setoran</Typography.Title>
        <Form.Item name="setoranOn" label="Aktif" valuePropName="checked">
          <Switch checkedChildren="ON" unCheckedChildren="OFF" />
        </Form.Item>
        {setoranOn ? (
          <>
            <Form.Item
              name="setoranX"
              label="Hari tunggak … >= (X)"
              rules={[{ required: true, message: 'Hari tunggak Cek Setoran wajib diisi' }]}
            >
              <InputNumber min={0} style={{ width: '100%' }} />
            </Form.Item>
            <Form.Item
              name="setoranKol"
              label="KOL"
              rules={[{ required: true, message: 'Centang minimal satu KOL untuk Cek Setoran.' }]}
            >
              <Checkbox.Group
                options={KOL_OPTIONS.map((opt) => ({ label: opt.label, value: opt.value }))}
              />
            </Form.Item>
          </>
        ) : null}

        <Typography.Title level={5}>C. Cek NPL</Typography.Title>
        <Form.Item name="nplOn" label="Aktif" valuePropName="checked">
          <Switch checkedChildren="ON" unCheckedChildren="OFF" />
        </Form.Item>
        {nplOn ? (
          <>
            <Form.Item
              name="nplXmin"
              label="Hari tunggak minimum (X min)"
              rules={[{ required: true, message: 'X min Cek NPL wajib diisi' }]}
            >
              <InputNumber min={0} style={{ width: '100%' }} />
            </Form.Item>
            <Form.Item
              name="nplW"
              label="Jendela (W) hari"
              extra="Tampil jika X min ≤ hari tunggak ≤ X min + W (inklusif)."
              rules={[{ required: true, message: 'Jendela Cek NPL wajib diisi' }]}
            >
              <InputNumber min={0} style={{ width: '100%' }} />
            </Form.Item>
          </>
        ) : null}

        <Button type="primary" onClick={() => void onSave()} loading={saving} disabled={loading}>
          Simpan
        </Button>
      </Form>
    </div>
  )
}
