import { useEffect, useState } from 'react'
import { App, Button, Form, Switch, Typography } from 'antd'
import { getPeringatanKredit, updatePeringatanKredit } from '../../api/parameter'
import styles from '../setting/SettingPage.module.css'

const { Text } = Typography

export function PeringatanKreditPage() {
  const { message } = App.useApp()
  const [form] = Form.useForm()
  const [loading, setLoading] = useState(false)
  const [saving, setSaving] = useState(false)

  const load = async () => {
    setLoading(true)
    try {
      form.setFieldsValue(await getPeringatanKredit())
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat pengaturan peringatan kredit')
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
      const result = await updatePeringatanKredit(values)
      message.success(result.message)
      form.setFieldsValue(result.data)
    } catch (err) {
      if (err instanceof Error) message.error(err.message)
    } finally {
      setSaving(false)
    }
  }

  return (
    <div className={`${styles.panel} ${styles.panelNarrow}`}>
      <Form
        form={form}
        layout="vertical"
        disabled={loading}
        initialValues={{ peringatanAgunanGanda: true, peringatanKolGrup: true }}
      >
        <Form.Item
          name="peringatanAgunanGanda"
          label="Peringatan agunan ganda"
          valuePropName="checked"
        >
          <Switch checkedChildren="Aktif" unCheckedChildren="Nonaktif" />
        </Form.Item>
        <Form.Item
          name="peringatanKolGrup"
          label="Peringatan KOL grup"
          valuePropName="checked"
        >
          <Switch checkedChildren="Aktif" unCheckedChildren="Nonaktif" />
        </Form.Item>
        <Text type="secondary">
          Peringatan ini bisa dimatikan; kalau mati, simpan agunan dan dropping berjalan tanpa
          pertanyaan.
        </Text>
        <div style={{ marginTop: 16 }}>
          <Button type="primary" loading={saving} onClick={() => void onSave()}>
            Simpan
          </Button>
        </div>
      </Form>
    </div>
  )
}
