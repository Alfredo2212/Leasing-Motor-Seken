import { useEffect, useState } from 'react'
import { App, Button, Form, Input, Modal, Space, Table, Tag, Typography } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import {
  listMasterCabang,
  updateMasterCabang,
  type MasterCabang,
} from '../../api/masterCabang'
import { useAuth } from '../../auth/AuthContext'
import { hasMenu } from '../../access/menuCatalog'

const { Text, Paragraph } = Typography

type FormValues = { nama: string }

export function MasterCabangPage() {
  const { message, modal } = App.useApp()
  const { user } = useAuth()
  const canEdit = hasMenu(user?.menus, 'MASTER_OPERASIONAL', user?.sa)

  const [rows, setRows] = useState<MasterCabang[]>([])
  const [loading, setLoading] = useState(false)
  const [saving, setSaving] = useState(false)
  const [editing, setEditing] = useState<MasterCabang | null>(null)
  const [form] = Form.useForm<FormValues>()

  const load = async () => {
    setLoading(true)
    try {
      setRows(await listMasterCabang())
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat Master Cabang')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
  }, [])

  const openEdit = (row: MasterCabang) => {
    setEditing(row)
    form.setFieldsValue({ nama: row.nama ?? '' })
  }

  const onSaveNama = async () => {
    if (!editing) return
    try {
      const values = await form.validateFields()
      setSaving(true)
      const result = await updateMasterCabang(editing.kodeCabang, {
        nama: values.nama.trim(),
      })
      message.success(result.message)
      setEditing(null)
      await load()
    } catch (err) {
      if (err && typeof err === 'object' && 'errorFields' in err) return
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan nama cabang')
    } finally {
      setSaving(false)
    }
  }

  const setAktif = (row: MasterCabang, aktif: boolean) => {
    const title = aktif ? 'Aktifkan cabang?' : 'Nonaktifkan cabang?'
    const content = aktif
      ? `Cabang ${row.kodeCabang} akan diaktifkan.`
      : `Cabang ${row.kodeCabang} akan dinonaktifkan. Jurnal baru ke cabang ini akan ditolak.`
    modal.confirm({
      title,
      content,
      okText: aktif ? 'Aktifkan' : 'Nonaktifkan',
      cancelText: 'Batal',
      onOk: async () => {
        try {
          const result = await updateMasterCabang(row.kodeCabang, { aktif })
          message.success(result.message)
          await load()
        } catch (err) {
          message.error(err instanceof Error ? err.message : 'Gagal mengubah status cabang')
          throw err
        }
      },
    })
  }

  const columns: ColumnsType<MasterCabang> = [
    { title: 'Kode', dataIndex: 'kodeCabang', width: 90 },
    {
      title: 'Nama',
      dataIndex: 'nama',
      render: (nama: string | null, row) => (
        <Space>
          <Text>{nama?.trim() ? nama : <Text type="secondary">(kosong)</Text>}</Text>
          {row.namaTerkunci ? <Tag>Nama terkunci</Tag> : null}
        </Space>
      ),
    },
    {
      title: 'Status',
      dataIndex: 'aktif',
      width: 120,
      render: (aktif: boolean) =>
        aktif ? <Tag color="success">AKTIF</Tag> : <Tag>NONAKTIF</Tag>,
    },
    {
      title: 'Aksi',
      key: 'aksi',
      width: 280,
      render: (_, row) => (
        <Space wrap>
          <Button size="small" disabled={!canEdit || row.namaTerkunci} onClick={() => openEdit(row)}>
            Ubah nama
          </Button>
          {row.aktif ? (
            <Button
              size="small"
              danger
              disabled={!canEdit || !row.dapatDinonaktifkan}
              onClick={() => setAktif(row, false)}
            >
              Nonaktifkan
            </Button>
          ) : (
            <Button
              size="small"
              type="primary"
              disabled={!canEdit || !(row.nama && row.nama.trim())}
              onClick={() => setAktif(row, true)}
            >
              Aktifkan
            </Button>
          )}
        </Space>
      ),
    },
  ]

  return (
    <div>
      <Paragraph type="secondary" style={{ marginTop: 0 }}>
        Slot cabang dibuat lewat Pengaturan → Lisensi → BRANCH. Isi nama lalu aktifkan. Pusat (001)
        tidak boleh dinonaktifkan. Setelah ada jurnal bertag kode cabang, nama terkunci.
      </Paragraph>
      <Table
        rowKey="kodeCabang"
        loading={loading}
        columns={columns}
        dataSource={rows}
        pagination={false}
        size="middle"
      />

      <Modal
        title={editing ? `Ubah nama cabang ${editing.kodeCabang}` : 'Ubah nama'}
        open={editing != null}
        onCancel={() => setEditing(null)}
        onOk={() => void onSaveNama()}
        confirmLoading={saving}
        okText="Simpan"
        cancelText="Batal"
        destroyOnClose
      >
        <Form form={form} layout="vertical">
          <Form.Item
            name="nama"
            label="Nama cabang"
            rules={[{ required: true, message: 'Nama cabang wajib diisi' }]}
          >
            <Input maxLength={128} placeholder="Contoh: Cabang Bandung" />
          </Form.Item>
        </Form>
      </Modal>
    </div>
  )
}
