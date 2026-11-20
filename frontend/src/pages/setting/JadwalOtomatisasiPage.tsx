import { CloudSyncOutlined } from '@ant-design/icons'
import { App, Alert, Button, Form, Input, InputNumber, Space, Typography } from 'antd'
import { useEffect, useState } from 'react'
import {
  getEdgeConnection,
  runEdgeSyncNow,
  updateEdgeConnection,
  type EdgeConnectionSettings,
} from '../../api/edgeConnection'
import { getCekUlang, saveCekUlang } from '../../api/modelAi'
import { useBranding } from '../../branding/BrandingContext'
import { SettingPageLayout } from './SettingPageLayout'

const { Text, Paragraph } = Typography

type FormValues = {
  baseUrl: string
  apiKey: string
  intervalMinutes: number
}

export function JadwalOtomatisasiPage() {
  const { message } = App.useApp()
  const { edgeLicensed } = useBranding()
  const [form] = Form.useForm<FormValues>()
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [running, setRunning] = useState(false)
  const [settings, setSettings] = useState<EdgeConnectionSettings | null>(null)
  const [cekMenit, setCekMenit] = useState(10)
  const [cekHari, setCekHari] = useState(3)

  const load = async () => {
    setLoading(true)
    try {
      const next = await getEdgeConnection()
      setSettings(next)
      const model = await getCekUlang().catch(() => null)
      if (model) {
        setCekMenit(model.intervalMenit)
        setCekHari(model.hariKerja)
      }
      form.setFieldsValue({
        baseUrl: next.baseUrl ?? '',
        apiKey: '',
        intervalMinutes: next.intervalMinutes ?? 5,
      })
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat pengaturan Edge.')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    if (edgeLicensed) {
      void load()
    } else {
      setLoading(false)
    }
  }, [edgeLicensed])

  const onSave = async (values: FormValues) => {
    setSaving(true)
    try {
      const body: Parameters<typeof updateEdgeConnection>[0] = {
        baseUrl: values.baseUrl?.trim() ?? '',
        intervalMinutes: values.intervalMinutes,
      }
      const key = values.apiKey?.trim()
      if (key) {
        body.apiKey = key
      }
      const next = await updateEdgeConnection(body)
      setSettings(next)
      form.setFieldValue('apiKey', '')
      message.success('Pengaturan koneksi Edge disimpan.')
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan pengaturan Edge.')
    } finally {
      setSaving(false)
    }
  }

  const onRunNow = async () => {
    setRunning(true)
    try {
      const next = await runEdgeSyncNow()
      setSettings(next)
      message.success('Permintaan sinkronisasi masuk antrian.')
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menjalankan sinkronisasi.')
    } finally {
      setRunning(false)
    }
  }

  if (!edgeLicensed) {
    return (
      <SettingPageLayout
        crumbs={[
          { label: 'Dashboard', to: '/' },
          { label: 'Setting', to: '/setting' },
          { label: 'Jadwal Otomatisasi' },
        ]}
        title="Jadwal Otomatisasi"
        description="Sinkronisasi CORE ↔ Edge."
        icon={<CloudSyncOutlined />}
      >
        <Alert
          type="warning"
          showIcon
          message="Lisensi EDGE belum aktif"
          description="Aktifkan lisensi EDGE di Pengaturan → Lisensi sebelum mengisi URL dan jadwal."
        />
      </SettingPageLayout>
    )
  }

  return (
    <SettingPageLayout
      crumbs={[
        { label: 'Dashboard', to: '/' },
        { label: 'Setting', to: '/setting' },
        { label: 'Jadwal Otomatisasi' },
      ]}
      title="Jadwal Otomatisasi"
      description="URL Edge, API key, dan jadwal sync serial (Push User + slot lain). Default 5 menit."
      icon={<CloudSyncOutlined />}
    >
      <Paragraph type="secondary">
        Satu CORE terhubung ke satu URL Edge. Worker sync berjalan serial (Push User, Kehadiran, BAP,
        Absensi, Denah, Collector pool/angsuran/Pantau, tarik feedback).
      </Paragraph>

      {settings?.lastStatus ? (
        <Alert
          style={{ marginBottom: 16 }}
          type={settings.lastStatus === 'OK' ? 'success' : 'info'}
          showIcon
          message={`Status terakhir: ${settings.lastStatus}`}
          description={
            <Space direction="vertical" size={0}>
              {settings.lastMessage ? <Text>{settings.lastMessage}</Text> : null}
              {settings.lastRunAt ? (
                <Text type="secondary">Waktu: {new Date(settings.lastRunAt).toLocaleString('id-ID')}</Text>
              ) : null}
            </Space>
          }
        />
      ) : null}

      <Form
        form={form}
        layout="vertical"
        onFinish={onSave}
        disabled={loading || saving}
        style={{ maxWidth: 560 }}
      >
        <Form.Item
          name="baseUrl"
          label="URL Edge (base)"
          rules={[{ required: true, message: 'URL Edge wajib diisi.' }]}
        >
          <Input placeholder="https://edge.contoh.local" />
        </Form.Item>
        <Form.Item
          name="apiKey"
          label="API key"
          extra={
            settings?.hasApiKey
              ? 'API key sudah tersimpan. Isi ulang hanya jika ingin mengganti.'
              : 'Belum ada API key tersimpan.'
          }
        >
          <Input.Password placeholder="Tempel API key Edge" autoComplete="new-password" />
        </Form.Item>
        <Form.Item
          name="intervalMinutes"
          label="Interval tarik Edge (menit)"
          rules={[{ required: true, message: 'Interval wajib diisi.' }]}
        >
          <InputNumber min={1} max={1440} style={{ width: 160 }} />
        </Form.Item>
        <Space>
          <Button type="primary" htmlType="submit" loading={saving}>
            Simpan
          </Button>
          <Button onClick={() => void onRunNow()} loading={running}>
            Jalankan sekarang
          </Button>
        </Space>
      </Form>
      <Form
        layout="inline"
        style={{ marginTop: 24 }}
        onFinish={() =>
          void saveCekUlang(cekMenit, cekHari)
            .then(() => message.success('Jadwal cek ulang Model AI disimpan.'))
            .catch((err: unknown) =>
              message.error(err instanceof Error ? err.message : 'Gagal menyimpan jadwal cek ulang.'),
            )
        }
      >
        <Form.Item label="Cek ulang tiap X menit">
          <InputNumber min={1} max={1440} value={cekMenit} onChange={(value) => setCekMenit(value ?? 10)} />
        </Form.Item>
        <Form.Item label="Jendela Y hari kerja">
          <InputNumber min={1} max={30} value={cekHari} onChange={(value) => setCekHari(value ?? 3)} />
        </Form.Item>
        <Button htmlType="submit">Simpan cek ulang</Button>
      </Form>
    </SettingPageLayout>
  )
}
