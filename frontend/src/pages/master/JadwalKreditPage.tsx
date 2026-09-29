import { useEffect, useState } from 'react'
import { Button, Form, Select, Typography, message } from 'antd'
import { ScheduleOutlined } from '@ant-design/icons'
import { getJto, updateJto } from '../../api/parameter'
import { SettingPageLayout } from '../setting/SettingPageLayout'
import styles from '../setting/SettingPage.module.css'

const { Text } = Typography

const MODE_JTO = [
  { value: 'HITUNG_LIBUR_NORMAL', label: 'Hitung tunggak di hari libur' },
  { value: 'WADAH_TUNGGAK_LIBUR', label: 'Wadah hari tunggak libur' },
]

export function JadwalKreditPage() {
  const [form] = Form.useForm()
  const [loading, setLoading] = useState(false)
  const [saving, setSaving] = useState(false)

  const load = async () => {
    setLoading(true)
    try {
      form.setFieldsValue(await getJto())
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat pengaturan jadwal kredit')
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
      const result = await updateJto(values)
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
        { label: 'Pengaturan Jadwal Kredit' },
      ]}
      title="Pengaturan Jadwal Kredit"
      description="Mode JTO — cara hitung tunggakan terhadap hari libur"
      icon={<ScheduleOutlined />}
    >
      <div className={`${styles.panel} ${styles.panelNarrow}`}>
        <Form form={form} layout="vertical" disabled={loading}>
          <Form.Item
            name="modeJto"
            label="Mode JTO"
            rules={[{ required: true, message: 'Mode JTO wajib diisi' }]}
          >
            <Select options={MODE_JTO} />
          </Form.Item>
          <Text type="secondary">
            Default seed: HITUNG_LIBUR_NORMAL. Ganti mode diblok jika masih ada hari tunggak libur.
          </Text>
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
