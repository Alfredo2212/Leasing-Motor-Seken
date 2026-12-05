import { useEffect, useState } from 'react'
import { App, Button, Form, Input, Modal, Space, Table, Tag, Tooltip, Typography } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import {
  listMasterCabang,
  profilCabangLengkap,
  updateMasterCabang,
  type MasterCabang,
} from '../../api/masterCabang'
import { useAuth } from '../../auth/AuthContext'
import { hasMenu } from '../../access/menuCatalog'

const { Text, Paragraph } = Typography

type FormValues = {
  nama: string
  pengurus: string
  noSkPengurus: string
  telpKantor: string
  alamat: string
}

function teksAtauKosong(value: string | null | undefined) {
  const trimmed = value?.trim()
  return trimmed ? <Text>{trimmed}</Text> : <Text type="secondary">(kosong)</Text>
}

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

  useEffect(() => {
    if (!editing) return
    form.setFieldsValue({
      nama: editing.nama ?? '',
      pengurus: editing.pengurus ?? '',
      noSkPengurus: editing.noSkPengurus ?? '',
      telpKantor: editing.telpKantor ?? '',
      alamat: editing.alamat ?? '',
    })
  }, [editing, form])

  const openEdit = (row: MasterCabang) => {
    setEditing(row)
  }

  const onSave = async () => {
    if (!editing) return
    try {
      const values = await form.validateFields()
      setSaving(true)
      const result = await updateMasterCabang(editing.kodeCabang, {
        nama: editing.namaTerkunci ? (editing.nama ?? '').trim() : values.nama.trim(),
        pengurus: values.pengurus.trim(),
        noSkPengurus: values.noSkPengurus.trim(),
        telpKantor: values.telpKantor.trim(),
        alamat: values.alamat.trim(),
      })
      message.success(result.message)
      setEditing(null)
      await load()
    } catch (err) {
      if (err && typeof err === 'object' && 'errorFields' in err) return
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan data cabang')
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
    { title: 'Kode', dataIndex: 'kodeCabang', width: 80, fixed: 'left' },
    {
      title: 'Nama',
      dataIndex: 'nama',
      width: 200,
      render: (nama: string | null, row) => (
        <Space>
          {teksAtauKosong(nama)}
          {row.namaTerkunci ? <Tag>Nama terkunci</Tag> : null}
        </Space>
      ),
    },
    {
      title: 'Pengurus',
      dataIndex: 'pengurus',
      width: 180,
      ellipsis: true,
      render: (value: string | null) => teksAtauKosong(value),
    },
    {
      title: 'No SK Pengurus',
      dataIndex: 'noSkPengurus',
      width: 160,
      ellipsis: true,
      render: (value: string | null) => teksAtauKosong(value),
    },
    {
      title: 'Telp Kantor',
      dataIndex: 'telpKantor',
      width: 150,
      render: (value: string | null) => teksAtauKosong(value),
    },
    {
      title: 'Alamat',
      dataIndex: 'alamat',
      width: 260,
      ellipsis: true,
      render: (value: string | null) => teksAtauKosong(value),
    },
    {
      title: 'Status',
      dataIndex: 'aktif',
      width: 110,
      render: (aktif: boolean) =>
        aktif ? <Tag color="success">AKTIF</Tag> : <Tag>NONAKTIF</Tag>,
    },
    {
      title: 'Aksi',
      key: 'aksi',
      width: 220,
      fixed: 'right',
      render: (_, row) => {
        const lengkap = profilCabangLengkap(row)
        const tombolAktifkan = (
          <Button
            size="small"
            type="primary"
            disabled={!canEdit || !lengkap}
            onClick={() => setAktif(row, true)}
          >
            Aktifkan
          </Button>
        )
        return (
          <Space wrap>
            <Button size="small" disabled={!canEdit} onClick={() => openEdit(row)}>
              Ubah data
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
            ) : lengkap ? (
              tombolAktifkan
            ) : (
              <Tooltip title="Isi nama, pengurus, no SK pengurus, telp kantor, dan alamat terlebih dahulu.">
                <span>{tombolAktifkan}</span>
              </Tooltip>
            )}
          </Space>
        )
      },
    },
  ]

  return (
    <div>
      <Paragraph type="secondary" style={{ marginTop: 0 }}>
        Slot cabang dibuat lewat Pengaturan → Lisensi → BRANCH. Isi nama, pengurus, no SK
        pengurus, telp kantor, dan alamat, lalu aktifkan. Pusat (001) tidak boleh dinonaktifkan.
        Setelah ada jurnal bertag kode cabang, nama terkunci; data pengurus dan alamat tetap bisa
        diubah.
      </Paragraph>
      <Table
        rowKey="kodeCabang"
        loading={loading}
        columns={columns}
        dataSource={rows}
        pagination={false}
        size="middle"
        scroll={{ x: 1360 }}
      />

      <Modal
        title={editing ? `Data cabang ${editing.kodeCabang}` : 'Data cabang'}
        open={editing != null}
        onCancel={() => setEditing(null)}
        onOk={() => void onSave()}
        confirmLoading={saving}
        okText="Simpan"
        cancelText="Batal"
        destroyOnClose
      >
        <Form form={form} layout="vertical">
          <Form.Item
            name="nama"
            label="Nama"
            rules={[{ required: true, whitespace: true, message: 'Nama cabang wajib diisi' }]}
            extra={
              editing?.namaTerkunci
                ? 'Nama terkunci karena sudah ada jurnal bertag kode ini.'
                : undefined
            }
          >
            <Input
              maxLength={128}
              placeholder="Contoh: Cabang Bandung"
              disabled={editing?.namaTerkunci}
            />
          </Form.Item>
          <Form.Item
            name="pengurus"
            label="Pengurus"
            rules={[{ required: true, whitespace: true, message: 'Pengurus wajib diisi' }]}
          >
            <Input maxLength={128} placeholder="Nama pengurus cabang" />
          </Form.Item>
          <Form.Item
            name="noSkPengurus"
            label="No SK Pengurus"
            rules={[{ required: true, whitespace: true, message: 'No SK pengurus wajib diisi' }]}
          >
            <Input maxLength={64} placeholder="Contoh: SK-001/2026" />
          </Form.Item>
          <Form.Item
            name="telpKantor"
            label="Telp Kantor"
            rules={[{ required: true, whitespace: true, message: 'Telp kantor wajib diisi' }]}
          >
            <Input maxLength={100} placeholder="Contoh: 022-5550101" />
          </Form.Item>
          <Form.Item
            name="alamat"
            label="Alamat"
            rules={[{ required: true, whitespace: true, message: 'Alamat wajib diisi' }]}
          >
            <Input.TextArea
              maxLength={300}
              rows={3}
              placeholder="Alamat kantor cabang"
              showCount
            />
          </Form.Item>
        </Form>
      </Modal>
    </div>
  )
}
