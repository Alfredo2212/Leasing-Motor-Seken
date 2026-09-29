import { useEffect, useState } from 'react'
import { Button, Form, InputNumber, Select, Typography, message } from 'antd'
import { ThunderboltOutlined } from '@ant-design/icons'
import { getAutoDebet, updateAutoDebet } from '../../api/parameter'
import { SettingPageLayout } from '../setting/SettingPageLayout'
import styles from '../setting/SettingPage.module.css'

const { Text } = Typography

const MODE_DENDA = [
  { value: 'SISA_PB', label: 'Denda tergantung sisa pokok + bunga' },
  { value: 'FULL_SAMPAI_SALAH_SATU_NOL', label: 'Denda full sampai pokok/bunga 0' },
  { value: 'FULL_SAMPAI_KEDUANYA_NOL', label: 'Denda full sampai pokok & bunga 0' },
]

export function AutoDebetPage() {
  const [form] = Form.useForm()
  const [loading, setLoading] = useState(false)
  const [saving, setSaving] = useState(false)

  const load = async () => {
    setLoading(true)
    try {
      form.setFieldsValue(await getAutoDebet())
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat pengaturan auto debet')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
  }, [])

  const onSave = async () => {
    try {
      const values = await form.validateFields()
      setSaving(true)
      const result = await updateAutoDebet(values)
      message.success(result.message)
      form.setFieldsValue(result.data)
    } catch (err) {
      if (err instanceof Error) message.error(err.message)
    } finally {
      setSaving(false)
    }
  }

  return (
    <SettingPageLayout
      crumbs={[
        { label: 'Dashboard', to: '/' },
        { label: 'Master', to: '/master' },
        { label: 'Pengaturan Auto Debet' },
      ]}
      title="Pengaturan Auto Debet"
      description="Thresh denda harian dan mode perhitungan denda otomatis"
      icon={<ThunderboltOutlined />}
    >
      <div className={`${styles.panel} ${styles.panelNarrow}`}>
        <Form form={form} layout="vertical" disabled={loading}>
          <Form.Item
            name="threshDendaPct"
            label="% Thresh denda (per hari)"
            rules={[{ required: true, message: 'Thresh denda wajib diisi' }]}
          >
            <InputNumber min={0} step={0.1} style={{ width: '100%' }} />
          </Form.Item>
          <Form.Item
            name="modeDenda"
            label="Mode denda"
            rules={[{ required: true, message: 'Mode denda wajib diisi' }]}
          >
            <Select options={MODE_DENDA} />
          </Form.Item>
          <Text type="secondary">Urutan pemotongan P/B/D diatur di Pengaturan Kolektibilitas.</Text>
          <div style={{ marginTop: 16 }}>
            <Button type="primary" loading={saving} onClick={() => void onSave()}>
              Simpan
            </Button>
          </div>
        </Form>
      </div>
    </SettingPageLayout>
  )
}
