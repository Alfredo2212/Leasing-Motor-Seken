import { useEffect, useState } from 'react'
import { Button, Form, Input, Modal, Select, Space, Switch, Table, Typography, message } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { createBankKas, listBankKas, updateBankKas, type BankKas } from '../api/master'

const { Title } = Typography

type FormValues = {
  kode: string
  nama: string
  tipe: 'BANK' | 'KAS'
  aktif: boolean
  keterangan?: string
}

export function BankKasPage() {
  const [rows, setRows] = useState<BankKas[]>([])
  const [loading, setLoading] = useState(false)
  const [saving, setSaving] = useState(false)
  const [modalOpen, setModalOpen] = useState(false)
  const [editing, setEditing] = useState<BankKas | null>(null)
  const [form] = Form.useForm<FormValues>()

  const load = async () => {
    setLoading(true)
    try {
      setRows(await listBankKas())
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat bank & kas')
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
    form.setFieldsValue({ aktif: true, tipe: 'BANK' })
    setModalOpen(true)
  }

  const openEdit = (row: BankKas) => {
    setEditing(row)
    form.setFieldsValue({
      kode: row.kode,
      nama: row.nama,
      tipe: row.tipe === 'KAS' ? 'KAS' : 'BANK',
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
        tipe: values.tipe,
        aktif: values.aktif,
        keterangan: values.keterangan?.trim() || null,
      }
      const result = editing
        ? await updateBankKas(editing.id, payload)
        : await createBankKas(payload)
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

  const columns: ColumnsType<BankKas> = [
    { title: 'Kode', dataIndex: 'kode', width: 120 },
    { title: 'Nama', dataIndex: 'nama' },
    { title: 'Tipe', dataIndex: 'tipe', width: 90 },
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
          Master — Bank & Kas
        </Title>
        <Button type="primary" onClick={openCreate}>
          Tambah Bank/Kas
        </Button>
      </Space>

      <Table rowKey="id" loading={loading} columns={columns} dataSource={rows} pagination={{ pageSize: 10 }} />

      <Modal
        title={editing ? 'Edit Bank/Kas' : 'Tambah Bank/Kas'}
        open={modalOpen}
        onCancel={() => setModalOpen(false)}
        onOk={() => void onSave()}
        confirmLoading={saving}
        okText="Simpan"
        cancelText="Batal"
        destroyOnClose
      >
        <Form form={form} layout="vertical" initialValues={{ aktif: true, tipe: 'BANK' }}>
          <Form.Item
            name="kode"
            label="Kode"
            rules={[{ required: true, message: 'Kode bank/kas wajib diisi' }]}
          >
            <Input maxLength={32} />
          </Form.Item>
          <Form.Item
            name="nama"
            label="Nama"
            rules={[{ required: true, message: 'Nama bank/kas wajib diisi' }]}
          >
            <Input maxLength={128} />
          </Form.Item>
          <Form.Item
            name="tipe"
            label="Tipe"
            rules={[{ required: true, message: 'Tipe wajib diisi' }]}
          >
            <Select
              options={[
                { value: 'BANK', label: 'BANK' },
                { value: 'KAS', label: 'KAS' },
              ]}
            />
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
