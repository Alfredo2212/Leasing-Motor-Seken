import { useEffect, useState } from 'react'
import { App, Button, Form, InputNumber, Switch, TimePicker, Typography } from 'antd'
import dayjs, { type Dayjs } from 'dayjs'
import { getKehadiranDefault, updateKehadiranDefault } from '../../api/kehadiran'
import { useBranding } from '../../branding/BrandingContext'
import styles from '../setting/SettingPage.module.css'

function parseTime(value: string | null | undefined): Dayjs | null {
  if (!value) return null
  const d = dayjs(value, ['HH:mm:ss', 'HH:mm'], true)
  return d.isValid() ? d : null
}

function formatTime(value: Dayjs | null | undefined): string {
  return (value ?? dayjs('08:00', 'HH:mm')).format('HH:mm:ss')
}

export function KehadiranPage() {
  const { message } = App.useApp()
  const { edgeLicensed } = useBranding()
  const [form] = Form.useForm()
  const [loading, setLoading] = useState(false)
  const [saving, setSaving] = useState(false)
  const [kodeCabang, setKodeCabang] = useState('001')
  const [hasCoordinates, setHasCoordinates] = useState(false)

  const load = async () => {
    setLoading(true)
    try {
      const point = await getKehadiranDefault()
      setKodeCabang(point.kodeCabang)
      setHasCoordinates(point.hasCoordinates)
      form.setFieldsValue({
        jamMasuk: parseTime(point.jamMasuk) ?? dayjs('08:00', 'HH:mm'),
        jamPulang: parseTime(point.jamPulang) ?? dayjs('17:00', 'HH:mm'),
        lat: point.lat,
        lng: point.lng,
        radiusM: point.radiusM ?? 100,
        aktif: point.aktif,
      })
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat titik kehadiran')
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
      const result = await updateKehadiranDefault({
        jamMasuk: formatTime(values.jamMasuk),
        jamPulang: formatTime(values.jamPulang),
        lat: values.lat ?? null,
        lng: values.lng ?? null,
        radiusM: values.radiusM,
        aktif: values.aktif,
      })
      message.success(result.message)
      setHasCoordinates(result.data.hasCoordinates)
      form.setFieldsValue({
        jamMasuk: parseTime(result.data.jamMasuk),
        jamPulang: parseTime(result.data.jamPulang),
        lat: result.data.lat,
        lng: result.data.lng,
        radiusM: result.data.radiusM,
        aktif: result.data.aktif,
      })
    } catch (err) {
      if (err instanceof Error) message.error(err.message)
    } finally {
      setSaving(false)
    }
  }

  if (!edgeLicensed) {
    return (
      <div className={`${styles.panel} ${styles.panelNarrow}`} style={{ maxWidth: 640 }}>
        <Typography.Paragraph>
          Lisensi EDGE belum aktif. Aktifkan di Pengaturan → Lisensi.
        </Typography.Paragraph>
      </div>
    )
  }

  return (
    <div className={`${styles.panel} ${styles.panelNarrow}`} style={{ maxWidth: 640 }}>
      <Typography.Title level={4} style={{ marginTop: 0 }}>
        Titik Kehadiran
      </Typography.Title>
      <Typography.Paragraph type="secondary">
        MVP satu titik (cabang {kodeCabang}). Tanpa koordinat, absen GPS di Edge akan ditolak.
        {!hasCoordinates ? ' Status: koordinat belum diisi.' : ' Status: koordinat siap di-push.'}
      </Typography.Paragraph>
      <Form form={form} layout="vertical" disabled={loading}>
        <Form.Item
          name="jamMasuk"
          label="Jam masuk default"
          rules={[{ required: true, message: 'Jam masuk wajib diisi' }]}
        >
          <TimePicker format="HH:mm" style={{ width: '100%' }} />
        </Form.Item>
        <Form.Item
          name="jamPulang"
          label="Jam pulang default"
          rules={[{ required: true, message: 'Jam pulang wajib diisi' }]}
        >
          <TimePicker format="HH:mm" style={{ width: '100%' }} />
        </Form.Item>
        <Form.Item
          name="lat"
          label="Latitude"
          extra="Kosongkan keduanya jika koordinat belum tersedia."
        >
          <InputNumber style={{ width: '100%' }} step={0.000001} placeholder="-6.200000" />
        </Form.Item>
        <Form.Item name="lng" label="Longitude">
          <InputNumber style={{ width: '100%' }} step={0.000001} placeholder="106.816666" />
        </Form.Item>
        <Form.Item
          name="radiusM"
          label="Radius (meter)"
          rules={[{ required: true, message: 'Radius wajib diisi' }]}
          initialValue={100}
        >
          <InputNumber style={{ width: '100%' }} min={10} max={5000} />
        </Form.Item>
        <Form.Item name="aktif" label="Aktif" valuePropName="checked" initialValue={true}>
          <Switch checkedChildren="Aktif" unCheckedChildren="Nonaktif" />
        </Form.Item>
        <Button type="primary" loading={saving} onClick={() => void onSave()}>
          Simpan titik
        </Button>
      </Form>
    </div>
  )
}
