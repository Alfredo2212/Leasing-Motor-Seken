import { useEffect, useState } from 'react'
import { Alert, App, Button, Form, InputNumber, Space } from 'antd'
import { getSessionIdle, updateSessionIdle } from '../../api/security'

type FormValues = {
  sessionIdleMinutes: number
}

export function SessionIdlePage() {
  const { message } = App.useApp()
  const [loading, setLoading] = useState(false)
  const [saving, setSaving] = useState(false)
  const [form] = Form.useForm<FormValues>()

  const load = async () => {
    setLoading(true)
    try {
      const settings = await getSessionIdle()
      form.setFieldsValue({ sessionIdleMinutes: settings.sessionIdleMinutes })
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat pengaturan sesi')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
  }, [])

  const onFinish = async (values: FormValues) => {
    setSaving(true)
    try {
      const result = await updateSessionIdle(values.sessionIdleMinutes)
      form.setFieldsValue({ sessionIdleMinutes: result.session.sessionIdleMinutes })
      message.success(result.message)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan pengaturan sesi')
    } finally {
      setSaving(false)
    }
  }

  return (
    <div>
      <Alert
        type="info"
        showIcon
        style={{ marginBottom: 16 }}
        message="Waktu Session Autokick"
        description="Jika tidak ada aktivitas selama waktu yang ditentukan, sesi pengguna akan diakhiri otomatis tanpa peringatan dan dialihkan ke halaman login. Perubahan berlaku pada aktivitas berikutnya untuk sesi yang sedang berjalan."
      />

      <Form form={form} layout="vertical" onFinish={onFinish} disabled={loading} style={{ maxWidth: 420 }}>
        <Form.Item
          label="Waktu Session Autokick"
          name="sessionIdleMinutes"
          rules={[
            { required: true, message: 'Waktu Session Autokick wajib diisi' },
            {
              type: 'number',
              min: 1,
              message: 'Waktu Session Autokick harus lebih dari 0 menit',
            },
            {
              validator: async (_, value) => {
                if (value === null || value === undefined || value === '') {
                  throw new Error('Waktu Session Autokick wajib diisi')
                }
                if (typeof value !== 'number' || !Number.isFinite(value) || value < 1) {
                  throw new Error('Waktu Session Autokick harus lebih dari 0 menit')
                }
              },
            },
          ]}
          extra="Dalam menit. Contoh: 15"
        >
          <InputNumber min={1} precision={0} style={{ width: '100%' }} addonAfter="menit" />
        </Form.Item>

        <Form.Item>
          <Space>
            <Button type="primary" htmlType="submit" loading={saving}>
              Simpan
            </Button>
            <Button onClick={() => void load()} disabled={saving || loading}>
              Muat ulang
            </Button>
          </Space>
        </Form.Item>
      </Form>
    </div>
  )
}
