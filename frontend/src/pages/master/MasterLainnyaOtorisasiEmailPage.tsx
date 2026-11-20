import { useEffect, useState } from 'react'
import { App, Button, Form, Switch, Typography } from 'antd'
import {
  getOtorisasiEmailSettings,
  updateOtorisasiEmailSettings,
} from '../../api/otorisasiEmailSettings'
import { useBranding } from '../../branding/BrandingContext'
import styles from '../setting/SettingPage.module.css'

type FormValues = {
  masterOn: boolean
  requestCore: boolean
  requestEdge: boolean
  statusCore: boolean
  statusEdge: boolean
}

export function MasterLainnyaOtorisasiEmailPage() {
  const { message } = App.useApp()
  const { edgeLicensed } = useBranding()
  const [form] = Form.useForm<FormValues>()
  const [loading, setLoading] = useState(false)
  const [saving, setSaving] = useState(false)
  const masterOn = Form.useWatch('masterOn', form)

  const load = async () => {
    setLoading(true)
    try {
      const data = await getOtorisasiEmailSettings()
      form.setFieldsValue({
        masterOn: data.masterOn,
        requestCore: data.requestCore,
        requestEdge: data.requestEdge,
        statusCore: data.statusCore,
        statusEdge: data.statusEdge,
      })
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat pengaturan email otorisasi')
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
      const saved = await updateOtorisasiEmailSettings({
        masterOn: values.masterOn,
        requestCore: values.requestCore,
        requestEdge: edgeLicensed ? values.requestEdge : false,
        statusCore: values.statusCore,
        statusEdge: edgeLicensed ? values.statusEdge : false,
      })
      form.setFieldsValue({
        masterOn: saved.masterOn,
        requestCore: saved.requestCore,
        requestEdge: saved.requestEdge,
        statusCore: saved.statusCore,
        statusEdge: saved.statusEdge,
      })
      message.success('Pengaturan Otorisasi Email disimpan.')
    } catch (err) {
      if (err instanceof Error) message.error(err.message)
    } finally {
      setSaving(false)
    }
  }

  return (
    <div className={`${styles.panel} ${styles.panelNarrow}`} style={{ maxWidth: 640 }}>
      <Typography.Paragraph type="secondary">
        Master OFF mematikan semua email otorisasi. Child Edge otomatis nonaktif jika lisensi Edge
        tidak aktif atau assignee tanpa menu Edge Otorisasi.
      </Typography.Paragraph>
      <Form form={form} layout="vertical" disabled={loading}>
        <Form.Item name="masterOn" label="Master email otorisasi" valuePropName="checked">
          <Switch checkedChildren="ON" unCheckedChildren="OFF" />
        </Form.Item>
        <Form.Item
          name="requestCore"
          label="Request otorisasi Core"
          valuePropName="checked"
          extra="Email saat permintaan otor dibuat (jalur Core)."
        >
          <Switch disabled={!masterOn} />
        </Form.Item>
        <Form.Item
          name="requestEdge"
          label="Request otorisasi Edge"
          valuePropName="checked"
          extra="Email saat pending di-push ke Edge (deep link → gate wajah)."
        >
          <Switch disabled={!masterOn || !edgeLicensed} />
        </Form.Item>
        <Form.Item
          name="statusCore"
          label="Status otorisasi Core"
          valuePropName="checked"
          extra="Email hasil putusan di Core."
        >
          <Switch disabled={!masterOn} />
        </Form.Item>
        <Form.Item
          name="statusEdge"
          label="Status otorisasi Edge"
          valuePropName="checked"
          extra="Email hasil / konfirmasi jalur Edge."
        >
          <Switch disabled={!masterOn || !edgeLicensed} />
        </Form.Item>
        <Button type="primary" onClick={() => void onSave()} loading={saving}>
          Simpan
        </Button>
      </Form>
    </div>
  )
}
