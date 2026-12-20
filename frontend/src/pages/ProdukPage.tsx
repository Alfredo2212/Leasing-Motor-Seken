import { useEffect, useRef, useState } from 'react'
import {
  Alert,
  App,
  Button,
  Form,
  Input,
  InputNumber,
  Modal,
  Select,
  Space,
  Switch,
  Table,
  Typography,
} from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { listCoaLeaves, listMasterKreditJenisBiaya, type CoaNode } from '../api/coa'
import {
  createProduk,
  listProduk,
  updateProduk,
  type Produk,
  type ProdukPayload,
} from '../api/master'

const { Text } = Typography

type BiayaRow = { jenisBiayaId: number | null; nominalDefault: number | null }

type FormValues = {
  kode: string
  nama: string
  aktif: boolean
  keterangan?: string
  sukuBungaFlatDefault?: number | null
  pokokCoaDebitId?: number | null
  pokokCoaCreditId?: number | null
  bungaCoaDebitId?: number | null
  bungaCoaCreditId?: number | null
  dendaCoaDebitId?: number | null
  dendaCoaCreditId?: number | null
  biaya: BiayaRow[]
}

function isValidateError(err: unknown): boolean {
  return (
    typeof err === 'object' &&
    err != null &&
    'errorFields' in err &&
    Array.isArray((err as { errorFields?: unknown }).errorFields)
  )
}

export function ProdukPage() {
  const { message } = App.useApp()
  const [rows, setRows] = useState<Produk[]>([])
  const [leaves, setLeaves] = useState<CoaNode[]>([])
  const [jenisAktifOptions, setJenisAktifOptions] = useState<{ value: number; label: string }[]>(
    [],
  )
  const [jenisOptions, setJenisOptions] = useState<{ value: number; label: string }[]>([])
  const [loading, setLoading] = useState(false)
  const [saving, setSaving] = useState(false)
  const [modalOpen, setModalOpen] = useState(false)
  const [editing, setEditing] = useState<Produk | null>(null)
  const pendingRowRef = useRef<Produk | null>(null)
  const [form] = Form.useForm<FormValues>()

  const load = async () => {
    setLoading(true)
    try {
      const [produk, leafList, jenisList] = await Promise.all([
        listProduk(),
        listCoaLeaves(),
        listMasterKreditJenisBiaya({ aktifOnly: true }),
      ])
      setRows(produk)
      setLeaves(leafList)
      const opts = jenisList.map((j) => ({ value: j.id, label: j.nama }))
      setJenisAktifOptions(opts)
      setJenisOptions(opts)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat produk')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
  }, [])

  const leafOptions = leaves
    .filter((l) => !l.khasanah)
    .map((l) => ({
      value: l.id,
      label: `${l.kode} — ${l.nama}`,
    }))

  const fillForm = (row: Produk | null) => {
    form.resetFields()
    if (!row) {
      form.setFieldsValue({ aktif: true, biaya: [] })
      return
    }
    form.setFieldsValue({
      kode: row.kode,
      nama: row.nama,
      aktif: row.aktif,
      keterangan: row.keterangan ?? undefined,
      sukuBungaFlatDefault: row.sukuBungaFlatDefault,
      pokokCoaDebitId: row.pokokCoaDebitId,
      pokokCoaCreditId: row.pokokCoaCreditId,
      bungaCoaDebitId: row.bungaCoaDebitId,
      bungaCoaCreditId: row.bungaCoaCreditId,
      dendaCoaDebitId: row.dendaCoaDebitId,
      dendaCoaCreditId: row.dendaCoaCreditId,
      biaya:
        row.biaya?.length > 0
          ? row.biaya.map((b) => ({
              jenisBiayaId: b.jenisBiayaId,
              nominalDefault: b.nominalDefault,
            }))
          : [],
    })
  }

  const openCreate = () => {
    pendingRowRef.current = null
    setEditing(null)
    setJenisOptions(jenisAktifOptions)
    setModalOpen(true)
  }

  const openEdit = (row: Produk) => {
    pendingRowRef.current = row
    setEditing(row)
    const merged = [...jenisAktifOptions]
    for (const b of row.biaya ?? []) {
      if (!merged.some((o) => o.value === b.jenisBiayaId)) {
        merged.push({
          value: b.jenisBiayaId,
          label: `${b.namaJenisBiaya ?? `Jenis #${b.jenisBiayaId}`} (nonaktif)`,
        })
      }
    }
    setJenisOptions(merged)
    setModalOpen(true)
  }

  const onModalOpenChange = (open: boolean) => {
    if (!open) {
      form.resetFields()
      pendingRowRef.current = null
      return
    }
    // Isi form SETELAH Modal/Form termount (hindari race destroyOnClose + initialValues).
    fillForm(pendingRowRef.current)
  }

  const buildPayload = (values: FormValues): ProdukPayload => ({
    kode: values.kode.trim(),
    nama: values.nama.trim(),
    aktif: values.aktif ?? true,
    keterangan: values.keterangan?.trim() || null,
    sukuBungaFlatDefault: values.sukuBungaFlatDefault ?? null,
    pokokCoaDebitId: values.pokokCoaDebitId ?? null,
    pokokCoaCreditId: values.pokokCoaCreditId ?? null,
    bungaCoaDebitId: values.bungaCoaDebitId ?? null,
    bungaCoaCreditId: values.bungaCoaCreditId ?? null,
    dendaCoaDebitId: values.dendaCoaDebitId ?? null,
    dendaCoaCreditId: values.dendaCoaCreditId ?? null,
    biaya: (values.biaya ?? [])
      .filter((b) => b.jenisBiayaId != null)
      .map((b) => ({
        jenisBiayaId: b.jenisBiayaId!,
        nominalDefault: b.nominalDefault ?? 0,
      })),
  })

  const onSave = async () => {
    try {
      const values = await form.validateFields()
      setSaving(true)
      const payload = buildPayload(values)
      const result = editing
        ? await updateProduk(editing.id, payload)
        : await createProduk(payload)
      message.success(result.message || 'Data produk berhasil disimpan.')
      setModalOpen(false)
      await load()
    } catch (err) {
      if (isValidateError(err)) {
        message.warning('Lengkapi field yang wajib diisi.')
        return
      }
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan produk')
    } finally {
      setSaving(false)
    }
  }

  const columns: ColumnsType<Produk> = [
    { title: 'Kode', dataIndex: 'kode', width: 110 },
    { title: 'Nama', dataIndex: 'nama' },
    {
      title: 'Biaya',
      key: 'biaya',
      width: 80,
      render: (_, row) => row.biaya?.length ?? 0,
    },
    {
      title: 'COA',
      key: 'coa',
      width: 160,
      render: (_, row) => {
        const ok = row.pokokCoaLengkap && row.bungaCoaLengkap && row.dendaCoaLengkap
        return <Text type={ok ? 'success' : 'warning'}>{ok ? 'Lengkap' : 'Belum lengkap'}</Text>
      },
    },
    {
      title: 'Pelunasan',
      key: 'pelunasan',
      width: 120,
      render: (_, row) => (
        <Text type={row.pelunasanLengkap ? 'success' : 'secondary'}>
          {row.pelunasanLengkap ? 'Siap' : 'Belum'}
        </Text>
      ),
    },
    {
      title: 'Aktif',
      dataIndex: 'aktif',
      width: 80,
      render: (v: boolean) => (v ? 'Ya' : 'Tidak'),
    },
    {
      title: 'Aksi',
      key: 'aksi',
      width: 90,
      render: (_, row) => (
        <Button type="link" onClick={() => openEdit(row)}>
          Edit
        </Button>
      ),
    },
  ]

  return (
    <div>
      <Alert
        type="info"
        showIcon
        style={{ marginBottom: 16 }}
        message="COA pokok = arah drop (Dr aset / Cr titipan). Bayar & pelunasan memakai reverse. Bunga & denda = arah pembayaran. Penalty di menu Pelunasan Dipercepat."
      />
      <Space style={{ width: '100%', justifyContent: 'flex-end', marginBottom: 16 }}>
        <Button type="primary" onClick={openCreate}>
          Tambah Produk
        </Button>
      </Space>

      <Table
        rowKey="id"
        loading={loading}
        columns={columns}
        dataSource={rows}
        pagination={{ pageSize: 10 }}
      />

      <Modal
        title={editing ? 'Edit Produk' : 'Tambah Produk'}
        open={modalOpen}
        onCancel={() => setModalOpen(false)}
        onOk={() => void onSave()}
        afterOpenChange={onModalOpenChange}
        confirmLoading={saving}
        okText="Simpan"
        cancelText="Batal"
        destroyOnClose
        width={720}
      >
        <Form form={form} layout="vertical" scrollToFirstError>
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
          <Form.Item
            name="sukuBungaFlatDefault"
            label="Suku bunga flat default"
            tooltip="% per tahun (p.a.)"
            extra="Boleh di-override saat drop kredit."
          >
            <InputNumber min={0} step={0.01} style={{ width: '100%' }} addonAfter="% p.a." />
          </Form.Item>
          <Form.Item name="aktif" label="Aktif" valuePropName="checked" initialValue={true}>
            <Switch checkedChildren="Aktif" unCheckedChildren="Nonaktif" />
          </Form.Item>

          <Text strong>COA Pokok (arah drop)</Text>
          <Space style={{ width: '100%', marginBottom: 8 }} styles={{ item: { flex: 1 } }}>
            <Form.Item name="pokokCoaDebitId" label="Debet" style={{ flex: 1, marginBottom: 8 }}>
              <Select allowClear showSearch optionFilterProp="label" options={leafOptions} />
            </Form.Item>
            <Form.Item name="pokokCoaCreditId" label="Kredit" style={{ flex: 1, marginBottom: 8 }}>
              <Select allowClear showSearch optionFilterProp="label" options={leafOptions} />
            </Form.Item>
          </Space>

          <Text strong>COA Bunga (arah pembayaran)</Text>
          <Space style={{ width: '100%', marginBottom: 8 }} styles={{ item: { flex: 1 } }}>
            <Form.Item name="bungaCoaDebitId" label="Debet" style={{ flex: 1, marginBottom: 8 }}>
              <Select allowClear showSearch optionFilterProp="label" options={leafOptions} />
            </Form.Item>
            <Form.Item name="bungaCoaCreditId" label="Kredit" style={{ flex: 1, marginBottom: 8 }}>
              <Select allowClear showSearch optionFilterProp="label" options={leafOptions} />
            </Form.Item>
          </Space>

          <Text strong>COA Denda (arah pembayaran)</Text>
          <Space style={{ width: '100%', marginBottom: 8 }} styles={{ item: { flex: 1 } }}>
            <Form.Item name="dendaCoaDebitId" label="Debet" style={{ flex: 1, marginBottom: 8 }}>
              <Select allowClear showSearch optionFilterProp="label" options={leafOptions} />
            </Form.Item>
            <Form.Item name="dendaCoaCreditId" label="Kredit" style={{ flex: 1, marginBottom: 8 }}>
              <Select allowClear showSearch optionFilterProp="label" options={leafOptions} />
            </Form.Item>
          </Space>

          <Text strong style={{ display: 'block', marginBottom: 8 }}>
            Biaya kredit (subset katalog global)
          </Text>
          <Form.List name="biaya">
            {(fields, { add, remove }) => (
              <>
                {fields.map(({ key, name, ...restField }) => (
                  <div
                    key={key}
                    style={{
                      display: 'flex',
                      gap: 8,
                      alignItems: 'flex-start',
                      marginBottom: 8,
                      flexWrap: 'wrap',
                    }}
                  >
                    <Form.Item
                      {...restField}
                      name={[name, 'jenisBiayaId']}
                      rules={[{ required: true, message: 'Pilih jenis biaya' }]}
                      style={{ marginBottom: 0, minWidth: 260, flex: '1 1 260px' }}
                    >
                      <Select
                        placeholder="Jenis biaya"
                        options={jenisOptions}
                        showSearch
                        optionFilterProp="label"
                      />
                    </Form.Item>
                    <Form.Item
                      {...restField}
                      name={[name, 'nominalDefault']}
                      rules={[{ required: true, message: 'Nominal wajib' }]}
                      style={{ marginBottom: 0 }}
                    >
                      <InputNumber min={0} placeholder="Nominal default" style={{ width: 160 }} />
                    </Form.Item>
                    <Button type="link" danger onClick={() => remove(name)} style={{ paddingTop: 4 }}>
                      Hapus
                    </Button>
                  </div>
                ))}
                <Button
                  type="dashed"
                  onClick={() => add({ jenisBiayaId: null, nominalDefault: 0 })}
                  block
                >
                  Tambah biaya
                </Button>
              </>
            )}
          </Form.List>
        </Form>
      </Modal>
    </div>
  )
}
