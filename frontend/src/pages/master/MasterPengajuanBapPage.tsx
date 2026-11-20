import { useEffect, useState } from 'react'
import { App, Button, Form, Input, Modal, Select, Space, Table } from 'antd'
import {
  deleteCetakGrup,
  listCetakGrup,
  listCetakUsers,
  saveCetakGrup,
  type BapGrup,
  type UserOption,
} from '../../api/bap'

type FormValues = {
  nama: string
  kota: string
  anggotaUserIds: number[]
  disetujuiKiriUserId: number
  disetujuiKananUserId: number
}

export function MasterPengajuanBapPage() {
  const { message, modal } = App.useApp()
  const [users, setUsers] = useState<UserOption[]>([])
  const [rows, setRows] = useState<BapGrup[]>([])
  const [open, setOpen] = useState(false)
  const [editing, setEditing] = useState<BapGrup | null>(null)
  const [form] = Form.useForm<FormValues>()

  const load = async () => {
    const [userRows, grupRows] = await Promise.all([listCetakUsers(), listCetakGrup()])
    setUsers(userRows)
    setRows(grupRows)
  }

  useEffect(() => {
    void load().catch((err: unknown) => {
      message.error(err instanceof Error ? err.message : 'Gagal memuat grup cetak')
    })
  }, [message])

  const userLabel = (id: number) => users.find((user) => user.id === id)?.fullName ?? String(id)
  const options = users.map((user) => ({
    value: user.id,
    label: `${user.fullName} (${user.username})`,
  }))

  const onSave = async () => {
    const values = await form.validateFields()
    try {
      await saveCetakGrup(values, editing?.id)
      message.success('Grup cetak disimpan.')
      setOpen(false)
      await load()
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan grup')
    }
  }

  return (
    <Space direction="vertical" size="middle" style={{ width: '100%' }}>
      <TypographyHint />
      <Button
        type="primary"
        onClick={() => {
          setEditing(null)
          form.resetFields()
          setOpen(true)
        }}
      >
        Tambah grup
      </Button>
      <Table
        rowKey="id"
        dataSource={rows}
        pagination={false}
        columns={[
          { title: 'Nama grup', dataIndex: 'nama' },
          { title: 'Kota', dataIndex: 'kota' },
          {
            title: 'Anggota',
            dataIndex: 'anggotaUserIds',
            render: (ids: number[]) => ids.map(userLabel).join(', ') || '—',
          },
          {
            title: 'Disetujui kiri',
            dataIndex: 'disetujuiKiriUserId',
            render: (id: number) => userLabel(id),
          },
          {
            title: 'Disetujui kanan',
            dataIndex: 'disetujuiKananUserId',
            render: (id: number) => userLabel(id),
          },
          {
            title: 'Aksi',
            render: (_, row) => (
              <Space>
                <Button
                  type="link"
                  onClick={() => {
                    setEditing(row)
                    form.setFieldsValue(row)
                    setOpen(true)
                  }}
                >
                  Ubah
                </Button>
                <Button
                  type="link"
                  danger
                  onClick={() => {
                    modal.confirm({
                      title: 'Hapus grup cetak ini?',
                      okText: 'Hapus',
                      cancelText: 'Batal',
                      onOk: async () => {
                        await deleteCetakGrup(row.id)
                        message.success('Grup cetak dihapus.')
                        await load()
                      },
                    })
                  }}
                >
                  Hapus
                </Button>
              </Space>
            ),
          },
        ]}
      />
      <Modal
        title={editing ? 'Ubah grup cetak' : 'Grup cetak baru'}
        open={open}
        onCancel={() => setOpen(false)}
        onOk={() => void onSave()}
        okText="Simpan"
        cancelText="Batal"
        destroyOnClose
      >
        <Form form={form} layout="vertical">
          <Form.Item name="nama" label="Nama grup" rules={[{ required: true, message: 'Nama grup wajib diisi.' }]}>
            <Input />
          </Form.Item>
          <Form.Item name="kota" label="Kota" rules={[{ required: true, message: 'Kota wajib diisi.' }]}>
            <Input />
          </Form.Item>
          <Form.Item name="anggotaUserIds" label="Anggota">
            <Select mode="multiple" options={options} optionFilterProp="label" />
          </Form.Item>
          <Form.Item
            name="disetujuiKiriUserId"
            label="Disetujui kiri"
            rules={[{ required: true, message: 'Disetujui kiri wajib dipilih.' }]}
          >
            <Select options={options} optionFilterProp="label" />
          </Form.Item>
          <Form.Item
            name="disetujuiKananUserId"
            label="Disetujui kanan"
            rules={[{ required: true, message: 'Disetujui kanan wajib dipilih.' }]}
          >
            <Select options={options} optionFilterProp="label" />
          </Form.Item>
        </Form>
      </Modal>
    </Space>
  )
}

function TypographyHint() {
  return (
    <p style={{ marginTop: 0, color: 'rgba(15, 28, 46, 0.7)' }}>
      Satu user hanya boleh masuk satu grup. Saat cetak PDF, kota dan kedua kolom Disetujui diambil
      dari grup user yang login. Bukan pengaturan Collector.
    </p>
  )
}
