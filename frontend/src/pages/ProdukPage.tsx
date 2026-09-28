import { useEffect, useState } from 'react'
import { Button, Form, Input, Modal, Space, Switch, Table, Typography, message } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { createProduk, listProduk, updateProduk, type Produk } from '../api/master'

const { Title } = Typography

type FormValues = {
  kode: string
  nama: string
  aktif: boolean
  keterangan?: string
}

export function ProdukPage() {
  const [rows, setRows] = useState<Produk[]>([])
  const [loading, setLoading] = useState(false)
  const [saving, setSaving] = useState(false)
  const [modalOpen, setModalOpen] = useState(false)
  const [editing, setEditing] = useState<Produk | null>(null)
  const [form] = Form.useForm<FormValues>()

  const load = async () => {
    setLoading(true)
    try {
      setRows(await listProduk())
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat produk')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
  }, [])

  const openCreate = () => {
    setEditing(null)
    form.resetFields()
    form.setFieldsValue({ aktif: true })
    setModalOpen(true)
  }

  const openEdit = (row: Produk) => {
    setEditing(row)
    form.setFieldsValue({
      kode: row.kode,
      nama: row.nama,
      aktif: row.aktif,
      keterangan: row.keterangan ?? undefined,
    })
    setModalOpen(true)
  }

  const onSave = async () => {
    try {
      const values = await form.validateFields()
      setSaving(true)
      const payload = {
        kode: values.kode.trim(),
        nama: values.nama.trim(),
        aktif: values.aktif,
        keterangan: values.keterangan?.trim() || null,
      }
      const result = editing
        ? await updateProduk(editing.id, payload)
        : await createProduk(payload)
      message.success(result.message)
      setModalOpen(false)
      await load()
    } catch (err) {
      if (err instanceof Error) {
        message.error(err.message)
      }
    } finally {
      setSaving(false)
    }
  }

  const columns: ColumnsType<Produk> = [
    { title: 'Kode', dataIndex: 'kode', width: 120 },
    { title: 'Nama', dataIndex: 'nama' },
    {
      title: 'Aktif',
      dataIndex: 'aktif',
      width: 90,
      render: (v: boolean) => (v ? 'Ya' : 'Tidak'),
    },
    { title: 'Keterangan', dataIndex: 'keterangan', ellipsis: true },
    {
      title: 'Aksi',
      key: 'aksi',
      width: 100,
      render: (_, row) => (
        <Button type="link" onClick={() => openEdit(row)}>
          Edit
        </Button>
      ),
    },
  ]

  return (
    <div>
      <Space style={{ width: '100%', justifyContent: 'space-between', marginBottom: 16 }}>
        <Title level={3} style={{ margin: 0 }}>
          Master — Produk
        </Title>
        <Button type="primary" onClick={openCreate}>
          Tambah Produk
        </Button>
      </Space>

      <Table rowKey="id" loading={loading} columns={columns} dataSource={rows} pagination={{ pageSize: 10 }} />

      <Modal
        title={editing ? 'Edit Produk' : 'Tambah Produk'}
        open={modalOpen}
        onCancel={() => setModalOpen(false)}
        onOk={() => void onSave()}
        confirmLoading={saving}
        okText="Simpan"
        cancelText="Batal"
        destroyOnClose
      >
        <Form form={form} layout="vertical" initialValues={{ aktif: true }}>
          <Form.Item
            name="kode"
            label="Kode"
            rules={[{ required: true, message: 'Kode produk wajib diisi' }]}
          >
            <Input maxLength={32} />
          </Form.Item>
          <Form.Item
            name="nama"
            label="Nama"
            rules={[{ required: true, message: 'Nama produk wajib diisi' }]}
          >
            <Input maxLength={128} />
          </Form.Item>
          <Form.Item name="keterangan" label="Keterangan">
            <Input.TextArea rows={2} maxLength={255} />
          </Form.Item>
          <Form.Item name="aktif" label="Aktif" valuePropName="checked">
            <Switch checkedChildren="Aktif" unCheckedChildren="Nonaktif" />
          </Form.Item>
        </Form>
      </Modal>
    </div>
  )
}
