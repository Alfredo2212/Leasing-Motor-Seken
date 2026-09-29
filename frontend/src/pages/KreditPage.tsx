import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import {
  Alert,
  Button,
  DatePicker,
  Form,
  Input,
  InputNumber,
  Modal,
  Select,
  Space,
  Table,
  Typography,
  message,
} from 'antd'
import type { ColumnsType } from 'antd/es/table'
import dayjs from 'dayjs'
import { lookupDebitur, type DebiturListItem } from '../api/debitur'
import {
  createKredit,
  deleteKredit,
  getKredit,
  listKredit,
  updateKredit,
  type Kredit,
  type KreditListItem,
  type LoanBiayaStub,
} from '../api/kredit'
import { listProduk, type Produk } from '../api/master'
import {
  listMasterKreditJenisBiaya,
  type MasterKreditJenisBiaya,
} from '../api/coa'

const { Title, Text } = Typography

type BiayaFormRow = {
  jenisBiayaId?: number | null
  nominal?: number | null
}

type FormValues = {
  debtorId: number
  productId?: number | null
  plafon?: number | null
  tenorBulan?: number | null
  sukuBungaFlat?: number | null
  tanggalMulai?: dayjs.Dayjs | null
  keterangan?: string
  biaya?: BiayaFormRow[]
}

export function KreditPage() {
  const navigate = useNavigate()
  const [rows, setRows] = useState<KreditListItem[]>([])
  const [loading, setLoading] = useState(false)
  const [saving, setSaving] = useState(false)
  const [modalOpen, setModalOpen] = useState(false)
  const [editingId, setEditingId] = useState<number | null>(null)
  const [noRef, setNoRef] = useState<string | null>(null)
  const [lastOtor, setLastOtor] = useState<string | null>(null)
  const [produk, setProduk] = useState<Produk[]>([])
  const [jenisBiaya, setJenisBiaya] = useState<MasterKreditJenisBiaya[]>([])
  const [debtorOptions, setDebtorOptions] = useState<DebiturListItem[]>([])
  const [searchingDebtor, setSearchingDebtor] = useState(false)
  const [form] = Form.useForm<FormValues>()
  const [detailOpen, setDetailOpen] = useState(false)
  const [detail, setDetail] = useState<Kredit | null>(null)

  const load = async () => {
    setLoading(true)
    try {
      setRows(await listKredit())
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat kredit')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
    void listProduk()
      .then(setProduk)
      .catch(() => {
        /* butuh MASTER_KREDIT atau KREDIT; jika gagal, dropdown kosong */
      })
    void listMasterKreditJenisBiaya({ aktifOnly: true })
      .then(setJenisBiaya)
      .catch(() => {
        /* butuh MASTER_KREDIT atau KREDIT */
      })
  }, [])

  const searchDebtor = async (q: string) => {
    setSearchingDebtor(true)
    try {
      const list = await lookupDebitur({ q, aktifOnly: true })
      setDebtorOptions(list)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal mencari nasabah')
    } finally {
      setSearchingDebtor(false)
    }
  }

  const openCreate = () => {
    setEditingId(null)
    setNoRef(null)
    setLastOtor(null)
    form.resetFields()
    form.setFieldsValue({ biaya: [{ jenisBiayaId: null, nominal: null }] })
    setDebtorOptions([])
    setModalOpen(true)
    void searchDebtor('')
    void listMasterKreditJenisBiaya({ aktifOnly: true })
      .then(setJenisBiaya)
      .catch(() => {
        /* ignore */
      })
  }

  const openDetail = async (row: KreditListItem) => {
    try {
      setDetail(await getKredit(row.id))
      setDetailOpen(true)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat detail')
    }
  }

  const openEdit = async (row: KreditListItem) => {
    try {
      const detail = await getKredit(row.id)
      setEditingId(detail.id)
      setNoRef(detail.noReferensiInternal)
      setLastOtor(detail.lastOtorKeterangan)
      setDebtorOptions([
        {
          id: detail.debtorId,
          cif: detail.debtorCif ?? '',
          nik: detail.debtorNik ?? '',
          namaLengkap: detail.debtorNama ?? '',
          nomorHandphone: null,
          aktif: true,
          createdAt: detail.createdAt,
        },
      ])
      setJenisBiaya((prev) => {
        const next = [...prev]
        for (const b of detail.biaya ?? []) {
          if (b.jenisBiayaId == null) continue
          if (!next.some((j) => j.id === b.jenisBiayaId)) {
            next.push({
              id: b.jenisBiayaId,
              nama: `${b.nama ?? `Jenis #${b.jenisBiayaId}`} (nonaktif)`,
              pair1CoaDebitId: null,
              pair1CoaDebitLabel: null,
              pair1CoaCreditId: null,
              pair1CoaCreditLabel: null,
              pair2CoaDebitId: null,
              pair2CoaDebitLabel: null,
              pair2CoaCreditId: null,
              pair2CoaCreditLabel: null,
              modeAmor: false,
              pair1Lengkap: false,
              pair2Lengkap: false,
              mappingLengkap: false,
              usedFlag: true,
              aktif: false,
              updatedAt: '',
            })
          }
        }
        return next
      })
      form.setFieldsValue({
        debtorId: detail.debtorId,
        productId: detail.productId,
        plafon: detail.plafon,
        tenorBulan: detail.tenorBulan,
        sukuBungaFlat: detail.sukuBungaFlat,
        tanggalMulai: detail.tanggalMulai ? dayjs(detail.tanggalMulai) : null,
        keterangan: detail.keterangan ?? undefined,
        biaya:
          detail.biaya?.length > 0
            ? detail.biaya.map((b) => ({
                jenisBiayaId: b.jenisBiayaId,
                nominal: b.nominal,
              }))
            : [{ jenisBiayaId: null, nominal: null }],
      })
      setModalOpen(true)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat detail')
    }
  }

  const onSave = async () => {
    try {
      const values = await form.validateFields()
      setSaving(true)
      const biaya: LoanBiayaStub[] = (values.biaya ?? [])
        .filter((b) => b.jenisBiayaId != null)
        .map((b) => ({
          jenisBiayaId: Number(b.jenisBiayaId),
          nominal: Number(b.nominal ?? 0),
        }))
      const payload = {
        debtorId: values.debtorId,
        productId: values.productId ?? null,
        plafon: values.plafon ?? null,
        tenorBulan: values.tenorBulan ?? null,
        sukuBungaFlat: values.sukuBungaFlat ?? null,
        tanggalMulai: values.tanggalMulai ? values.tanggalMulai.format('YYYY-MM-DD') : null,
        keterangan: values.keterangan?.trim() || null,
        biaya,
      }
      const result =
        editingId == null
          ? await createKredit(payload)
          : await updateKredit(editingId, payload)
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

  const onDelete = (row: KreditListItem) => {
    if (row.status !== 'DRAFT_INPUT') {
      message.warning('Hanya draft yang bisa dihapus.')
      return
    }
    Modal.confirm({
      title: 'Hapus draft kredit?',
      content: `No. Ref ${row.noReferensiInternal} akan dihapus.`,
      okText: 'Hapus',
      cancelText: 'Batal',
      okButtonProps: { danger: true },
      onOk: async () => {
        try {
          const result = await deleteKredit(row.id)
          message.success(result.message)
          await load()
        } catch (err) {
          message.error(err instanceof Error ? err.message : 'Gagal menghapus')
        }
      },
    })
  }

  const columns: ColumnsType<KreditListItem> = [
    { title: 'No. Ref', dataIndex: 'noReferensiInternal', key: 'ref' },
    {
      title: 'Nasabah',
      key: 'nasabah',
      render: (_, r) => `${r.debtorCif ?? '-'} — ${r.debtorNama ?? '-'}`,
    },
    { title: 'Produk', dataIndex: 'productKode', key: 'produk', render: (v) => v ?? '-' },
    { title: 'Status', dataIndex: 'status', key: 'status' },
    {
      title: 'No. Kontrak',
      dataIndex: 'nomorKontrak',
      key: 'nomorKontrak',
      render: (v: string | null) => v ?? '-',
    },
    {
      title: 'Rekening',
      dataIndex: 'nomorRekeningKredit',
      key: 'norek',
      render: (v: string | null) => v ?? '-',
    },
    {
      title: 'Plafon',
      dataIndex: 'plafon',
      key: 'plafon',
      render: (v: number | null) => (v == null ? '-' : v.toLocaleString('id-ID')),
    },
    { title: 'Tenor', dataIndex: 'tenorBulan', key: 'tenor', render: (v) => (v == null ? '-' : `${v} bln`) },
    {
      title: 'Aksi',
      key: 'aksi',
      render: (_, row) => (
        <Space>
          <Button size="small" onClick={() => void openDetail(row)}>
            Detail
          </Button>
          <Button size="small" onClick={() => void openEdit(row)} disabled={row.status !== 'DRAFT_INPUT'}>
            Edit
          </Button>
          {row.status === 'DRAFT_INPUT' && (
            <Button size="small" type="primary" onClick={() => navigate('/proses/dropping')}>
              Ajukan Dropping
            </Button>
          )}
          <Button size="small" danger onClick={() => onDelete(row)} disabled={row.status !== 'DRAFT_INPUT'}>
            Hapus
          </Button>
        </Space>
      ),
    },
  ]

  return (
    <div style={{ padding: 24 }}>
      <Space style={{ width: '100%', justifyContent: 'space-between', marginBottom: 16 }}>
        <Title level={3} style={{ margin: 0 }}>
          Kredit
        </Title>
        <Button type="primary" onClick={openCreate}>
          Draft Baru
        </Button>
      </Space>
      <Text type="secondary">
        Draft → Dropping → Setuju (ACTIVE + nomor kontrak / rekening). Isi Tanggal Mulai sebelum Setuju.
      </Text>
      <Table
        style={{ marginTop: 16 }}
        rowKey="id"
        loading={loading}
        columns={columns}
        dataSource={rows}
        pagination={{ pageSize: 20 }}
      />

      <Modal
        title={editingId == null ? 'Draft Kredit Baru' : `Edit Draft — ${noRef ?? ''}`}
        open={modalOpen}
        onCancel={() => setModalOpen(false)}
        onOk={() => void onSave()}
        confirmLoading={saving}
        okText="Simpan"
        cancelText="Batal"
        width={720}
        destroyOnClose
      >
        {lastOtor && (
          <Alert
            type="warning"
            showIcon
            style={{ marginBottom: 12 }}
            message={`Keterangan Otorisasi : ${lastOtor}`}
          />
        )}
        <Form form={form} layout="vertical" style={{ marginTop: 8 }}>
          <Form.Item
            name="debtorId"
            label="Nasabah"
            rules={[{ required: true, message: 'Nasabah wajib dipilih' }]}
          >
            <Select
              showSearch
              filterOption={false}
              loading={searchingDebtor}
              placeholder="Cari CIF / NIK / nama (aktif saja)"
              onSearch={(q) => void searchDebtor(q)}
              options={debtorOptions.map((d) => ({
                value: d.id,
                label: `${d.cif} — ${d.namaLengkap} (${d.nik})`,
              }))}
            />
          </Form.Item>

          <Form.Item name="productId" label="Produk">
            <Select
              allowClear
              placeholder="Pilih produk (opsional)"
              options={produk
                .filter((p) => p.aktif)
                .map((p) => ({ value: p.id, label: `${p.kode} — ${p.nama}` }))}
            />
          </Form.Item>

          <Space wrap style={{ width: '100%' }} size="middle">
            <Form.Item name="plafon" label="Plafon">
              <InputNumber min={0} style={{ width: 200 }} placeholder="Rp" />
            </Form.Item>
            <Form.Item name="tenorBulan" label="Tenor (bulan)">
              <InputNumber min={1} style={{ width: 120 }} />
            </Form.Item>
            <Form.Item name="sukuBungaFlat" label="Bunga flat % p.a.">
              <InputNumber min={0} step={0.1} style={{ width: 140 }} />
            </Form.Item>
            <Form.Item
              name="tanggalMulai"
              label="Tanggal Mulai / JT pertama"
              tooltip="Wajib sebelum Setuju dropping — acuan generate jadwal"
            >
              <DatePicker format="YYYY-MM-DD" style={{ width: 160 }} />
            </Form.Item>
          </Space>

          <Form.Item name="keterangan" label="Keterangan">
            <Input.TextArea rows={2} maxLength={500} showCount />
          </Form.Item>

          <Title level={5}>Biaya</Title>
          <Text type="secondary">
            Pilih jenis dari Master Kredit + nominal. Mapping Pair 1/2 di Master → Master Kredit.
          </Text>
          <Form.List name="biaya">
            {(fields, { add, remove }) => (
              <>
                {fields.map((field) => (
                  <Space key={field.key} align="baseline" style={{ display: 'flex', marginTop: 8 }}>
                    <Form.Item {...field} name={[field.name, 'jenisBiayaId']}>
                      <Select
                        allowClear
                        placeholder="Jenis biaya"
                        style={{ width: 260 }}
                        options={jenisBiaya.map((j) => ({
                          value: j.id,
                          label: `${j.nama}${j.mappingLengkap ? '' : ' (COA belum lengkap)'}`,
                        }))}
                      />
                    </Form.Item>
                    <Form.Item {...field} name={[field.name, 'nominal']}>
                      <InputNumber min={0} placeholder="Nominal" style={{ width: 160 }} />
                    </Form.Item>
                    <Button type="link" danger onClick={() => remove(field.name)}>
                      Hapus
                    </Button>
                  </Space>
                ))}
                <Button type="dashed" onClick={() => add()} block style={{ marginTop: 8 }}>
                  Tambah baris biaya
                </Button>
              </>
            )}
          </Form.List>
        </Form>
      </Modal>

      <Modal
        title={
          detail
            ? `Overview Kredit — ${detail.noReferensiInternal}`
            : 'Overview Kredit'
        }
        open={detailOpen}
        onCancel={() => {
          setDetailOpen(false)
          setDetail(null)
        }}
        footer={[
          <Button
            key="close"
            onClick={() => {
              setDetailOpen(false)
              setDetail(null)
            }}
          >
            Tutup
          </Button>,
        ]}
        width={720}
      >
        {detail && (
          <Space direction="vertical" style={{ width: '100%' }} size="middle">
            <div>
              <Text strong>Nasabah: </Text>
              <Text>
                {detail.debtorCif ?? '-'} — {detail.debtorNama ?? '-'} ({detail.debtorNik ?? '-'})
              </Text>
            </div>
            <div>
              <Text strong>Status: </Text>
              <Text>{detail.status}</Text>
              {detail.nomorKontrak && (
                <>
                  {' '}
                  <Text type="secondary">
                    | Kontrak {detail.nomorKontrak} | Rek. {detail.nomorRekeningKredit}
                  </Text>
                </>
              )}
            </div>
            <div>
              <Text strong>Plafon: </Text>
              <Text>
                {detail.plafon == null ? '-' : detail.plafon.toLocaleString('id-ID')}
              </Text>
            </div>
            <div>
              <Text strong>LTV: </Text>
              {detail.ltvPercent == null ? (
                <Text type="secondary">— (belum ada Σ nilai taksasi agunan)</Text>
              ) : (
                <Text type={detail.ltvOver90 ? 'danger' : undefined} strong={!!detail.ltvOver90}>
                  {detail.ltvPercent.toLocaleString('id-ID')}%
                  {detail.ltvOver90 ? ' (peringatan > 90%)' : ''}
                </Text>
              )}
            </div>
            <Title level={5} style={{ marginBottom: 0 }}>
              Daftar Agunan
            </Title>
            <Text type="secondary">Kelola di menu Agunan. Bukan syarat dropping.</Text>
            <Table
              size="small"
              rowKey="id"
              pagination={false}
              dataSource={detail.agunan ?? []}
              locale={{ emptyText: 'Belum ada agunan' }}
              columns={[
                {
                  title: 'Kendaraan',
                  key: 'k',
                  render: (_, r) =>
                    [r.jenisKendaraan, r.merk, r.tipe].filter(Boolean).join(' ') || '-',
                },
                {
                  title: 'No. Polisi',
                  dataIndex: 'nomorPolisi',
                  render: (v: string | null) => v ?? '-',
                },
                {
                  title: 'Taksasi',
                  dataIndex: 'nilaiTaksasi',
                  render: (v: number | null) =>
                    v == null ? '-' : v.toLocaleString('id-ID'),
                },
                { title: 'Foto', dataIndex: 'jumlahFoto', width: 60 },
              ]}
            />
          </Space>
        )}
      </Modal>
    </div>
  )
}
