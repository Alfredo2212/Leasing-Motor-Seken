import { useEffect, useState } from 'react'
import { Alert, App, Button, Form, Input, Space } from 'antd'
import { NumberOutlined } from '@ant-design/icons'
import { getPenomoran, updatePenomoran, type PenomoranSettings } from '../api/penomoran'
import { SettingPageLayout } from './setting/SettingPageLayout'
import styles from './setting/SettingPage.module.css'

type FormValues = {
  kodeTengahKontrak: string
  prefixRekening: string
}

export function PenomoranPage() {
  const { message } = App.useApp()
  const [loading, setLoading] = useState(false)
  const [saving, setSaving] = useState(false)
  const [data, setData] = useState<PenomoranSettings | null>(null)
  const [form] = Form.useForm<FormValues>()

  const kode = Form.useWatch('kodeTengahKontrak', form) ?? ''
  const prefix = Form.useWatch('prefixRekening', form) ?? ''
  const year = new Date().getFullYear()
  // Slot {KODE_CABANG} selalu tampil di preview (Cabang §5 no.63); contoh pusat = 001.
  const previewKontrak = `0001/${kode || '{KODE}'}/001/${year}`
  const previewRekening = `001${prefix}00001`

  const load = async () => {
    setLoading(true)
    try {
      const settings = await getPenomoran()
      setData(settings)
      form.setFieldsValue({
        kodeTengahKontrak: settings.kodeTengahKontrak,
        prefixRekening: settings.prefixRekening,
      })
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat penomoran')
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
      const result = await updatePenomoran({
        kodeTengahKontrak: values.kodeTengahKontrak.trim(),
        prefixRekening: (values.prefixRekening ?? '').trim(),
      })
      setData(result.penomoran)
      form.setFieldsValue({
        kodeTengahKontrak: result.penomoran.kodeTengahKontrak,
        prefixRekening: result.penomoran.prefixRekening,
      })
      message.success(result.message)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan penomoran')
    } finally {
      setSaving(false)
    }
  }

  return (
    <SettingPageLayout
      crumbs={[
        { label: 'Dashboard', to: '/' },
        { label: 'Setting', to: '/setting' },
        { label: 'Penomoran' },
      ]}
      title="Penomoran"
      description="Atur kode tengah nomor kontrak dan prefix rekening kredit. Kode cabang otomatis dari home pengaju saat Setuju. Sequence digenerate sistem saat Setuju."
      icon={<NumberOutlined />}
    >
      <div className={`${styles.panel} ${styles.panelNarrow}`}>
        <Form form={form} layout="vertical" onFinish={onFinish} disabled={loading}>
          <Form.Item
            label="Kode tengah nomor kontrak"
            name="kodeTengahKontrak"
            rules={[{ required: true, message: 'Kode tengah kontrak wajib diisi' }]}
            extra={
              data?.kodeTengahLocked
                ? 'Tidak dapat diubah karena sudah ada nomor kontrak yang terpakai.'
                : 'Contoh pola: 0001/{KODE}/{KODE_CABANG}/tahun'
            }
          >
            <Input disabled={Boolean(data?.kodeTengahLocked)} maxLength={32} />
          </Form.Item>

          {data?.kodeTengahLocked ? (
            <Alert
              type="info"
              showIcon
              style={{ marginBottom: 16 }}
              message="Tidak dapat diubah karena sudah ada nomor kontrak yang terpakai."
            />
          ) : null}

          <Form.Item label="Preview nomor kontrak">
            <Input value={previewKontrak} disabled />
          </Form.Item>

          <Form.Item
            label="Prefix rekening kredit"
            name="prefixRekening"
            rules={[
              {
                pattern: /^[0-9]*$/,
                message: 'Prefix rekening hanya boleh berisi digit (0–9), atau dikosongkan.',
              },
            ]}
            extra={
              data?.prefixLocked
                ? 'Tidak dapat diubah karena sudah ada rekening kredit yang terpakai.'
                : 'Opsional — hanya digit 0–9, atau kosong. Contoh pola: {KODE_CABANG}{PREFIX}00001'
            }
          >
            <Input disabled={Boolean(data?.prefixLocked)} maxLength={32} />
          </Form.Item>

          {data?.prefixLocked ? (
            <Alert
              type="info"
              showIcon
              style={{ marginBottom: 16 }}
              message="Tidak dapat diubah karena sudah ada rekening kredit yang terpakai."
            />
          ) : null}

          <Form.Item label="Preview rekening kredit">
            <Input value={previewRekening} disabled />
          </Form.Item>

          <Space>
            <Button type="primary" htmlType="submit" loading={saving}>
              Simpan
            </Button>
            <Button onClick={() => void load()} disabled={saving}>
              Muat ulang
            </Button>
          </Space>
        </Form>
      </div>
    </SettingPageLayout>
  )
}
