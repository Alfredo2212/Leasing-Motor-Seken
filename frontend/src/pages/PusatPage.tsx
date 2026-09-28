import { useEffect, useState } from 'react'
import { Button, Form, Input, Space, Switch, Typography, message } from 'antd'
import { getPusat, updatePusat, type Pusat } from '../api/master'

const { Title, Text } = Typography

type FormValues = {
  nama: string
  aktif: boolean
}

export function PusatPage() {
  const [loading, setLoading] = useState(false)
  const [saving, setSaving] = useState(false)
  const [data, setData] = useState<Pusat | null>(null)
  const [form] = Form.useForm<FormValues>()

  const load = async () => {
    setLoading(true)
    try {
      const pusat = await getPusat()
      setData(pusat)
      form.setFieldsValue({ nama: pusat.nama, aktif: pusat.aktif })
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat pusat')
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
      const result = await updatePusat({
        nama: values.nama.trim(),
        aktif: values.aktif,
      })
      setData(result.pusat)
      form.setFieldsValue({ nama: result.pusat.nama, aktif: result.pusat.aktif })
      message.success(result.message)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan pusat')
    } finally {
      setSaving(false)
    }
  }

  return (
    <div>
      <Title level={3} style={{ marginTop: 0 }}>
        Master — Pusat
      </Title>
      <Text type="secondary">
        MVP memakai satu pusat saja. Kode pusat tidak dapat diubah; tidak dapat menambah/menghapus
        pusat.
      </Text>

      <Form
        form={form}
        layout="vertical"
        style={{ marginTop: 24, maxWidth: 480 }}
        onFinish={onFinish}
        disabled={loading}
        initialValues={{ aktif: true }}
      >
        <Form.Item label="Kode">
          <Input value={data?.kode ?? ''} disabled />
        </Form.Item>
        <Form.Item
          label="Nama"
          name="nama"
          rules={[{ required: true, message: 'Nama pusat wajib diisi' }]}
        >
          <Input maxLength={128} />
        </Form.Item>
        <Form.Item label="Aktif" name="aktif" valuePropName="checked">
          <Switch checkedChildren="Aktif" unCheckedChildren="Nonaktif" />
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
  )
}
