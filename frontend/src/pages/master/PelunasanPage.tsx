import { useEffect, useState } from 'react'
import { Button, Form, InputNumber, Select, message } from 'antd'
import { PercentageOutlined } from '@ant-design/icons'
import { getPelunasan, updatePelunasan } from '../../api/parameter'
import { SettingPageLayout } from '../setting/SettingPageLayout'
import styles from '../setting/SettingPage.module.css'

const MODE_BUNGA = [
  { value: 'BUNGA_SAMPAI_JTO_LEWAT', label: 'Mode 1 — bunga sampai JTO terakhir yang sudah lewat' },
  { value: 'BUNGA_SAMPAI_AKHIR_KONTRAK', label: 'Mode 2 — bunga sampai akhir kontrak' },
  { value: 'BUNGA_PROPORSIONAL', label: 'Mode 3 — bunga proporsional (periode berjalan)' },
]

export function PelunasanPage() {
  const [form] = Form.useForm()
  const [loading, setLoading] = useState(false)
  const [saving, setSaving] = useState(false)

  const load = async () => {
    setLoading(true)
    try {
      form.setFieldsValue(await getPelunasan())
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat pengaturan pelunasan')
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
      const result = await updatePelunasan(values)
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
        { label: 'Pengaturan Pelunasan Dipercepat' },
      ]}
      title="Pengaturan Pelunasan Dipercepat"
      description="Mode bunga dan penalty default untuk pelunasan dipercepat"
      icon={<PercentageOutlined />}
    >
      <div className={`${styles.panel} ${styles.panelNarrow}`}>
        <Form form={form} layout="vertical" disabled={loading}>
          <Form.Item
            name="modeBunga"
            label="Mode bunga"
            rules={[{ required: true, message: 'Mode bunga wajib diisi' }]}
          >
            <Select options={MODE_BUNGA} />
          </Form.Item>
          <Form.Item
            name="penaltyPctDefault"
            label="Penalty % default"
            rules={[{ required: true, message: 'Penalty % wajib diisi' }]}
            extra="Label UI: penalty (bukan fee)."
          >
            <InputNumber min={0} step={0.1} style={{ width: '100%' }} />
          </Form.Item>
          <Button type="primary" loading={saving} onClick={() => void onSave()}>
            Simpan
          </Button>
        </Form>
      </div>
    </SettingPageLayout>
  )
}
