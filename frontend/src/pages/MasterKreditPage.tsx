import { useEffect, useState } from 'react'
import {
  Button,
  Form,
  Input,
  Modal,
  Popconfirm,
  Select,
  Space,
  Table,
  Tag,
  Typography,
  App,
} from 'antd'
import type { ColumnsType } from 'antd/es/table'
import {
  createMasterKreditJenisBiaya,
  listCoaLeaves,
  listMasterKreditJenisBiaya,
  setMasterKreditJenisBiayaAktif,
  updateMasterKreditJenisBiaya,
  type CoaNode,
  type MasterKreditJenisBiaya,
} from '../api/coa'

const { Title, Paragraph, Text } = Typography

type JenisFormValues = {
  nama: string
  pair1CoaDebitId?: number | null
  pair1CoaCreditId?: number | null
  pair2CoaDebitId?: number | null
  pair2CoaCreditId?: number | null
}

function leafIsAmor(leaves: CoaNode[], id?: number | null): boolean {
  if (id == null) return false
  return leaves.find((l) => l.id === id)?.amortisasi === true
}

function computeModeAmor(
  leaves: CoaNode[],
  debitId?: number | null,
  creditId?: number | null,
): boolean {
  const n = (leafIsAmor(leaves, debitId) ? 1 : 0) + (leafIsAmor(leaves, creditId) ? 1 : 0)
  return n === 1
}

export function MasterKreditPage() {
  const { message } = App.useApp()
  const [leaves, setLeaves] = useState<CoaNode[]>([])
  const [rows, setRows] = useState<MasterKreditJenisBiaya[]>([])
  const [savingJenis, setSavingJenis] = useState(false)
  const [modalOpen, setModalOpen] = useState(false)
  const [editing, setEditing] = useState<MasterKreditJenisBiaya | null>(null)
  const [jenisForm] = Form.useForm<JenisFormValues>()

  const pair1Debit = Form.useWatch('pair1CoaDebitId', jenisForm)
  const pair1Credit = Form.useWatch('pair1CoaCreditId', jenisForm)
  const modeAmor = computeModeAmor(leaves, pair1Debit, pair1Credit)

  const load = async () => {
    try {
      const [leafList, jenisList] = await Promise.all([
        listCoaLeaves(),
        listMasterKreditJenisBiaya(),
      ])
      setLeaves(leafList)
      setRows(jenisList)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat Biaya Kredit')
    }
  }

  useEffect(() => {
    void load()
  }, [])

  useEffect(() => {
    if (!modeAmor && modalOpen) {
      jenisForm.setFieldsValue({ pair2CoaDebitId: null, pair2CoaCreditId: null })
    }
  }, [modeAmor, modalOpen, jenisForm])

  const leafOptions = leaves.map((l) => ({
    value: l.id,
    label: `${l.kode} — ${l.nama}${l.amortisasi ? ' (amor)' : ''}`,
  }))

  const openCreate = () => {
    setEditing(null)
    jenisForm.resetFields()
    jenisForm.setFieldsValue({
      nama: '',
      pair1CoaDebitId: null,
      pair1CoaCreditId: null,
      pair2CoaDebitId: null,
      pair2CoaCreditId: null,
    })
    setModalOpen(true)
  }

  const openEdit = (row: MasterKreditJenisBiaya) => {
    setEditing(row)
    jenisForm.setFieldsValue({
      nama: row.nama,
      pair1CoaDebitId: row.pair1CoaDebitId,
      pair1CoaCreditId: row.pair1CoaCreditId,
      pair2CoaDebitId: row.pair2CoaDebitId,
      pair2CoaCreditId: row.pair2CoaCreditId,
    })
    setModalOpen(true)
  }

  const onSaveJenis = async () => {
    const values = await jenisForm.validateFields()
    if (!values.nama.trim()) {
      message.error('Nama biaya wajib diisi.')
      return
    }
    const amor = computeModeAmor(leaves, values.pair1CoaDebitId, values.pair1CoaCreditId)
    setSavingJenis(true)
    try {
      const payload = {
        nama: values.nama.trim(),
        pair1CoaDebitId: values.pair1CoaDebitId ?? null,
        pair1CoaCreditId: values.pair1CoaCreditId ?? null,
        pair2CoaDebitId: amor ? (values.pair2CoaDebitId ?? null) : null,
        pair2CoaCreditId: amor ? (values.pair2CoaCreditId ?? null) : null,
      }
      const res =
        editing == null
          ? await createMasterKreditJenisBiaya(payload)
          : await updateMasterKreditJenisBiaya(editing.id, payload)
      message.success(res.message)
      setModalOpen(false)
      await load()
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan jenis biaya')
    } finally {
      setSavingJenis(false)
    }
  }

  const onToggleAktif = async (row: MasterKreditJenisBiaya, aktif: boolean) => {
    try {
      const res = await setMasterKreditJenisBiayaAktif(row.id, aktif)
      message.success(res.message)
      await load()
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal mengubah status')
    }
  }

  const columns: ColumnsType<MasterKreditJenisBiaya> = [
    {
      title: 'Nama biaya',
      dataIndex: 'nama',
      render: (nama: string, row) => (
        <Space direction="vertical" size={0}>
          <Text type={row.aktif ? undefined : 'secondary'}>
            {nama}
          </Text>
          {row.usedFlag ? <Text type="secondary">Sudah pernah dipakai</Text> : null}
        </Space>
      ),
    },
    {
      title: 'Mode',
      width: 110,
      render: (_, row) => (row.modeAmor ? 'Amor' : 'Langsung'),
    },
    {
      title: 'Mapping',
      width: 120,
      render: (_, row) =>
        row.mappingLengkap ? (
          <Tag color="success">Lengkap</Tag>
        ) : (
          <Tag color="warning">Belum</Tag>
        ),
    },
    {
      title: 'Status',
      width: 120,
      render: (_, row) =>
        row.aktif ? <Tag color="blue">Aktif</Tag> : <Tag>Nonaktif</Tag>,
    },
    {
      title: 'Aksi',
      width: 220,
      render: (_, row) => (
        <Space wrap>
          <Button type="link" size="small" onClick={() => openEdit(row)}>
            Ubah
          </Button>
          {row.aktif ? (
            <Popconfirm
              title="Nonaktifkan jenis biaya ini?"
              description="Ke depan tidak bisa dipilih di form kredit/produk. Data histori tetap aman."
              okText="Nonaktifkan"
              cancelText="Batal"
              onConfirm={() => void onToggleAktif(row, false)}
            >
              <Button type="link" danger size="small">
                Nonaktifkan
              </Button>
            </Popconfirm>
          ) : (
            <Popconfirm
              title="Aktifkan kembali jenis biaya ini?"
              okText="Aktifkan"
              cancelText="Batal"
              onConfirm={() => void onToggleAktif(row, true)}
            >
              <Button type="link" size="small">
                Aktifkan
              </Button>
            </Popconfirm>
          )}
        </Space>
      ),
    },
  ]

  return (
    <div>
      <Paragraph type="secondary">
        Katalog jenis biaya global (Pair 1/2). Subset + nominal default per produk diatur di Master
        Kredit → Produk. Mapping COA PPKA ada di Kolektabilitas. Jenis nonaktif tidak bisa dipilih
        ke depan; kontrak lama tetap utuh.
      </Paragraph>

      <Title level={5}>Jenis biaya</Title>
      <Table
        size="small"
        rowKey="id"
        pagination={false}
        columns={columns}
        dataSource={rows}
        style={{ marginBottom: 8 }}
      />
      <Button type="dashed" onClick={openCreate} style={{ marginBottom: 24 }}>
        + Tambah biaya
      </Button>

      <Modal
        title={editing ? 'Ubah jenis biaya' : 'Tambah jenis biaya'}
        open={modalOpen}
        onCancel={() => setModalOpen(false)}
        onOk={() => void onSaveJenis()}
        confirmLoading={savingJenis}
        okText="Simpan"
        cancelText="Batal"
        destroyOnClose
        width={560}
      >
        <Form form={jenisForm} layout="vertical" style={{ marginTop: 8 }}>
          <Form.Item
            name="nama"
            label="Nama biaya"
            rules={[{ required: true, message: 'Nama biaya wajib diisi' }]}
          >
            <Input placeholder="Contoh: Provisi" maxLength={128} />
          </Form.Item>
          <Form.Item name="pair1CoaDebitId" label="Pair 1 Debet">
            <Select
              allowClear
              options={leafOptions}
              placeholder="Pilih leaf COA"
              showSearch
              optionFilterProp="label"
            />
          </Form.Item>
          <Form.Item name="pair1CoaCreditId" label="Pair 1 Kredit">
            <Select
              allowClear
              options={leafOptions}
              placeholder="Pilih leaf COA"
              showSearch
              optionFilterProp="label"
            />
          </Form.Item>
          <Text type="secondary" style={{ display: 'block', marginBottom: 12 }}>
            Mode: {modeAmor ? 'Amortisasi (Pair 2 wajib)' : 'Langsung'}
          </Text>
          {modeAmor ? (
            <>
              <Form.Item
                name="pair2CoaDebitId"
                label="Pair 2 Debet"
                rules={[{ required: true, message: 'Pair 2 Debet wajib diisi' }]}
              >
                <Select
                  allowClear
                  options={leafOptions}
                  placeholder="Pilih leaf COA"
                  showSearch
                  optionFilterProp="label"
                />
              </Form.Item>
              <Form.Item
                name="pair2CoaCreditId"
                label="Pair 2 Kredit"
                rules={[{ required: true, message: 'Pair 2 Kredit wajib diisi' }]}
              >
                <Select
                  allowClear
                  options={leafOptions}
                  placeholder="Pilih leaf COA"
                  showSearch
                  optionFilterProp="label"
                />
              </Form.Item>
            </>
          ) : null}
        </Form>
      </Modal>
    </div>
  )
}
