import { MailOutlined } from '@ant-design/icons'
import { App, Alert, Button, Form, Input, InputNumber, Space, Switch, Typography } from 'antd'
import { useEffect, useState } from 'react'
import {
  getIntegrationSettings,
  updateIntegrationSettings,
  type IntegrationSettings,
} from '../../api/integrationSettings'
import { useBranding } from '../../branding/BrandingContext'
import { SettingPageLayout } from './SettingPageLayout'

const { Paragraph, Text } = Typography

type FormValues = {
  smtpHost?: string
  smtpPort?: number | null
  smtpUsername?: string
  smtpPassword?: string
  smtpFromEmail?: string
  smtpFromName?: string
  smtpUseTls: boolean
  googleApiKey?: string
}

export function SmtpSettingsPage() {
  const { message } = App.useApp()
  const { edgeLicensed } = useBranding()
  const [form] = Form.useForm<FormValues>()
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [settings, setSettings] = useState<IntegrationSettings | null>(null)

  const load = async () => {
    setLoading(true)
    try {
      const next = await getIntegrationSettings()
      setSettings(next)
      form.setFieldsValue({
        smtpHost: next.smtpHost ?? '',
        smtpPort: next.smtpPort ?? 587,
        smtpUsername: next.smtpUsername ?? '',
        smtpPassword: '',
        smtpFromEmail: next.smtpFromEmail ?? '',
        smtpFromName: next.smtpFromName ?? '',
        smtpUseTls: next.smtpUseTls !== false,
        googleApiKey: '',
      })
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat pengaturan.')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
  }, [])

  const onSave = async (values: FormValues) => {
    setSaving(true)
    try {
      const body: Parameters<typeof updateIntegrationSettings>[0] = {
        smtpHost: values.smtpHost?.trim() ?? '',
        smtpPort: values.smtpPort ?? null,
        smtpUsername: values.smtpUsername?.trim() ?? '',
        smtpFromEmail: values.smtpFromEmail?.trim() ?? '',
        smtpFromName: values.smtpFromName?.trim() ?? '',
        smtpUseTls: values.smtpUseTls,
      }
      const smtpPass = values.smtpPassword?.trim()
      if (smtpPass) {
        body.smtpPassword = smtpPass
      }
      if (edgeLicensed) {
        const googleKey = values.googleApiKey?.trim()
        if (googleKey) {
          body.googleApiKey = googleKey
        }
      }
      const next = await updateIntegrationSettings(body)
      setSettings(next)
      form.setFieldsValue({ smtpPassword: '', googleApiKey: '' })
      message.success('Pengaturan SMTP / Google disimpan.')
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan pengaturan.')
    } finally {
      setSaving(false)
    }
  }

  return (
    <SettingPageLayout
      crumbs={[
        { label: 'Dashboard', to: '/' },
        { label: 'Setting', to: '/setting' },
        { label: 'SMTP' },
      ]}
      title="SMTP & Google API"
      description="Kredensial email otorisasi dan kunci Google Maps (Routes + Static) untuk CORE."
      icon={<MailOutlined />}
    >
      <Paragraph type="secondary">
        Password SMTP dan Google API key tidak ditampilkan ulang setelah disimpan. Isi ulang hanya
        jika ingin mengganti. Pengiriman email otor penuh menyusul phase berikutnya.
      </Paragraph>

      <Form
        form={form}
        layout="vertical"
        onFinish={(v) => void onSave(v)}
        disabled={loading || saving}
        style={{ maxWidth: 560 }}
        initialValues={{ smtpPort: 587, smtpUseTls: true }}
      >
        <Text strong>SMTP</Text>
        <Form.Item name="smtpHost" label="Host" style={{ marginTop: 12 }}>
          <Input placeholder="smtp.contoh.com" autoComplete="off" />
        </Form.Item>
        <Form.Item name="smtpPort" label="Port">
          <InputNumber min={1} max={65535} style={{ width: 160 }} />
        </Form.Item>
        <Form.Item name="smtpUsername" label="Username">
          <Input autoComplete="off" />
        </Form.Item>
        <Form.Item
          name="smtpPassword"
          label="Password"
          extra={
            settings?.hasSmtpPassword
              ? 'Password sudah tersimpan. Isi ulang hanya jika ingin mengganti.'
              : 'Belum ada password tersimpan.'
          }
        >
          <Input.Password autoComplete="new-password" placeholder="Password SMTP" />
        </Form.Item>
        <Form.Item name="smtpFromEmail" label="From email">
          <Input placeholder="noreply@perusahaan.com" />
        </Form.Item>
        <Form.Item name="smtpFromName" label="From name">
          <Input placeholder="Xentrix" />
        </Form.Item>
        <Form.Item name="smtpUseTls" label="TLS / STARTTLS" valuePropName="checked">
          <Switch checkedChildren="ON" unCheckedChildren="OFF" />
        </Form.Item>

        {edgeLicensed ? (
          <>
            <Text strong>Google API (Denah — hanya CORE)</Text>
            <Paragraph type="secondary" style={{ marginTop: 8 }}>
              Kunci untuk Routes API + Maps Static. Tidak dikirim ke Edge.
            </Paragraph>
            <Form.Item
              name="googleApiKey"
              label="Google API key"
              extra={
                settings?.hasGoogleApiKey
                  ? 'API key sudah tersimpan. Isi ulang hanya jika ingin mengganti.'
                  : 'Belum ada API key tersimpan.'
              }
            >
              <Input.Password autoComplete="new-password" placeholder="Tempel Google API key" />
            </Form.Item>
          </>
        ) : (
          <Alert
            type="info"
            showIcon
            style={{ marginBottom: 16 }}
            message="Lisensi EDGE belum aktif"
            description="Bag Google API key (Denah) disembunyikan sampai lisensi EDGE aktif."
          />
        )}

        <Space>
          <Button type="primary" htmlType="submit" loading={saving}>
            Simpan
          </Button>
        </Space>
      </Form>
    </SettingPageLayout>
  )
}
