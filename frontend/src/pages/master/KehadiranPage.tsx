import { useEffect, useState } from 'react'
import { App, Button, Form, InputNumber, Select, Switch, TimePicker, Typography } from 'antd'
import dayjs, { type Dayjs } from 'dayjs'
import { getKehadiranPoint, updateKehadiranPoint } from '../../api/kehadiran'
import { listMasterCabang, type MasterCabang } from '../../api/masterCabang'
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

function cabangLabel(c: MasterCabang): string {
  const nama = c.nama?.trim()
  return nama ? `${c.kodeCabang} — ${nama}` : c.kodeCabang
}

export function KehadiranPage() {
  const { message } = App.useApp()
  const { edgeLicensed } = useBranding()
  const [form] = Form.useForm()
  const [loading, setLoading] = useState(false)
  const [saving, setSaving] = useState(false)
  const [cabangOptions, setCabangOptions] = useState<MasterCabang[]>([])
  const [kodeCabang, setKodeCabang] = useState<string | null>(null)
  const [hasCoordinates, setHasCoordinates] = useState(false)

  const applyPoint = (point: {
    kodeCabang: string
    jamMasuk: string
    jamPulang: string
    lat: number | null
    lng: number | null
    radiusM: number
    aktif: boolean
    hasCoordinates: boolean
  }) => {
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
  }

  const loadCabangAndPoint = async (preferredKode?: string | null) => {
    setLoading(true)
    try {
      const all = await listMasterCabang()
      const aktif = all.filter((c) => c.aktif)
      setCabangOptions(aktif)
      if (aktif.length === 0) {
        setKodeCabang(null)
        form.resetFields()
        setHasCoordinates(false)
        message.warning('Belum ada cabang aktif. Aktifkan di Master Operasional → Cabang.')
        return
      }
      const next =
        (preferredKode && aktif.some((c) => c.kodeCabang === preferredKode)
          ? preferredKode
          : null) ??
        (kodeCabang && aktif.some((c) => c.kodeCabang === kodeCabang) ? kodeCabang : null) ??
        aktif[0].kodeCabang
      const point = await getKehadiranPoint(next)
      applyPoint(point)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat titik kehadiran')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    if (edgeLicensed) void loadCabangAndPoint()
    // eslint-disable-next-line react-hooks/exhaustive-deps -- initial load saat EDGE licensed
  }, [edgeLicensed])

  const onSelectCabang = async (next: string) => {
    setLoading(true)
    try {
      const point = await getKehadiranPoint(next)
      applyPoint(point)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat titik kehadiran')
    } finally {
      setLoading(false)
    }
  }

  const onSave = async () => {
    if (!kodeCabang) {
      message.warning('Pilih cabang aktif terlebih dahulu.')
      return
    }
    try {
      const values = await form.validateFields()
      setSaving(true)
      const result = await updateKehadiranPoint(kodeCabang, {
        jamMasuk: formatTime(values.jamMasuk),
        jamPulang: formatTime(values.jamPulang),
        lat: values.lat ?? null,
        lng: values.lng ?? null,
        radiusM: values.radiusM,
        aktif: values.aktif,
      })
      message.success(result.message)
      applyPoint(result.data)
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
        Setiap cabang aktif punya jam kerja + titik GPS + radius sendiri. Absen di Edge boleh di
        titik mana pun dalam radius; cabang nonaktif tidak muncul di sini dan tidak di-push ke Edge.
        {!hasCoordinates ? ' Status: koordinat belum diisi.' : ' Status: koordinat siap di-push.'}
      </Typography.Paragraph>
      <Form form={form} layout="vertical" disabled={loading || !kodeCabang}>
        <Form.Item label="Cabang" required>
          <Select
            value={kodeCabang ?? undefined}
            placeholder="Pilih cabang aktif"
            options={cabangOptions.map((c) => ({
              value: c.kodeCabang,
              label: cabangLabel(c),
            }))}
            onChange={(v) => void onSelectCabang(v)}
            disabled={loading || cabangOptions.length === 0}
            style={{ width: '100%' }}
          />
        </Form.Item>
        <Form.Item
          name="jamMasuk"
          label="Jam masuk"
          rules={[{ required: true, message: 'Jam masuk wajib diisi' }]}
        >
          <TimePicker format="HH:mm" style={{ width: '100%' }} />
        </Form.Item>
        <Form.Item
          name="jamPulang"
          label="Jam pulang"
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
        <Form.Item
          name="aktif"
          label="Titik aktif"
          valuePropName="checked"
          initialValue={true}
          extra="Nonaktifkan sementara tanpa menonaktifkan cabang. Menonaktifkan cabang juga mematikan titik ini."
        >
          <Switch checkedChildren="Aktif" unCheckedChildren="Nonaktif" />
        </Form.Item>
        <Button type="primary" loading={saving} disabled={!kodeCabang} onClick={() => void onSave()}>
          Simpan titik
        </Button>
      </Form>
    </div>
  )
}
