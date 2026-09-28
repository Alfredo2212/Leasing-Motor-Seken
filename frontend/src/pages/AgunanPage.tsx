import { useEffect, useState } from 'react'
import {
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
  Upload,
  message,
} from 'antd'
import type { ColumnsType } from 'antd/es/table'
import type { UploadFile } from 'antd/es/upload/interface'
import dayjs from 'dayjs'
import {
  createAgunanWithFoto,
  getAgunan,
  listAgunan,
  type AgunanListItem,
} from '../api/agunan'
import { lookupKredit, type KreditListItem } from '../api/kredit'

const { Title, Text } = Typography

type FormValues = {
  loanContractId: number
  jenisKendaraan?: string
  merk?: string
  tipe?: string
  tahunPembuatan?: number | null
  nomorPolisi?: string
  nomorMesin?: string
  nomorRangka?: string
  warna?: string
  stnkNomor?: string
  stnkBerlakuMulai?: dayjs.Dayjs | null
  stnkBerlakuSampai?: dayjs.Dayjs | null
  bpkbAtasNama?: string
  bpkbNomor?: string
  bpkbTanggalDikeluarkan?: dayjs.Dayjs | null
  bpkbPemilik?: string
  nilaiTaksasi?: number | null
  keterangan?: string
}

export function AgunanPage() {
  const [rows, setRows] = useState<AgunanListItem[]>([])
  const [loading, setLoading] = useState(false)
  const [saving, setSaving] = useState(false)
  const [modalOpen, setModalOpen] = useState(false)
  const [detailOpen, setDetailOpen] = useState(false)
  const [detailText, setDetailText] = useState<string>('')
  const [kreditOptions, setKreditOptions] = useState<KreditListItem[]>([])
  const [searchingKredit, setSearchingKredit] = useState(false)
  const [fotoList, setFotoList] = useState<UploadFile[]>([])
  const [form] = Form.useForm<FormValues>()

  const load = async () => {
    setLoading(true)
    try {
      setRows(await listAgunan())
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat agunan')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
  }, [])

  const searchKredit = async (q: string) => {
    setSearchingKredit(true)
    try {
      setKreditOptions(await lookupKredit(q))
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal mencari kredit')
    } finally {
      setSearchingKredit(false)
    }
  }

  const openCreate = () => {
    form.resetFields()
    setFotoList([])
    setKreditOptions([])
    setModalOpen(true)
    void searchKredit('')
  }

  const openDetail = async (row: AgunanListItem) => {
    try {
      const d = await getAgunan(row.id)
      const lines = [
        `ID: ${d.id}`,
        `Kredit: ${d.noReferensiInternal ?? '-'} / ${d.nomorKontrak ?? '-'} (${d.loanStatus ?? '-'})`,
        `Nasabah: ${d.debtorCif ?? '-'} — ${d.debtorNama ?? '-'}`,
        `Kendaraan: ${[d.jenisKendaraan, d.merk, d.tipe].filter(Boolean).join(' ') || '-'}`,
        `No. Polisi: ${d.nomorPolisi ?? '-'}`,
        `No. Mesin: ${d.nomorMesin ?? '-'}`,
        `No. Rangka: ${d.nomorRangka ?? '-'}`,
        `Tahun: ${d.tahunPembuatan ?? '-'}  Warna: ${d.warna ?? '-'}`,
        `STNK: ${d.stnkNomor ?? '-'} (${d.stnkBerlakuMulai ?? '?'} s/d ${d.stnkBerlakuSampai ?? '?'})`,
        `BPKB: ${d.bpkbNomor ?? '-'} a.n. ${d.bpkbAtasNama ?? '-'} / pemilik ${d.bpkbPemilik ?? '-'}`,
        `Nilai Taksasi: ${d.nilaiTaksasi == null ? '-' : d.nilaiTaksasi.toLocaleString('id-ID')}`,
        `Keterangan: ${d.keterangan ?? '-'}`,
        `Foto: ${d.foto?.length ?? 0} berkas (tanpa GPS)`,
        ...(d.foto ?? []).map(
          (f) => `  - ${f.originalFilename ?? f.filePath} (${f.filePath})`,
        ),
      ]
      setDetailText(lines.join('\n'))
      setDetailOpen(true)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat detail')
    }
  }

  const onSave = async () => {
    try {
      const values = await form.validateFields()
      setSaving(true)
      const payload = {
        loanContractId: values.loanContractId,
        jenisKendaraan: values.jenisKendaraan?.trim() || null,
        merk: values.merk?.trim() || null,
        tipe: values.tipe?.trim() || null,
        tahunPembuatan: values.tahunPembuatan ?? null,
        nomorPolisi: values.nomorPolisi?.trim() || null,
        nomorMesin: values.nomorMesin?.trim() || null,
        nomorRangka: values.nomorRangka?.trim() || null,
        warna: values.warna?.trim() || null,
        stnkNomor: values.stnkNomor?.trim() || null,
        stnkBerlakuMulai: values.stnkBerlakuMulai
          ? values.stnkBerlakuMulai.format('YYYY-MM-DD')
          : null,
        stnkBerlakuSampai: values.stnkBerlakuSampai
          ? values.stnkBerlakuSampai.format('YYYY-MM-DD')
          : null,
        bpkbAtasNama: values.bpkbAtasNama?.trim() || null,
        bpkbNomor: values.bpkbNomor?.trim() || null,
        bpkbTanggalDikeluarkan: values.bpkbTanggalDikeluarkan
          ? values.bpkbTanggalDikeluarkan.format('YYYY-MM-DD')
          : null,
        bpkbPemilik: values.bpkbPemilik?.trim() || null,
        nilaiTaksasi: values.nilaiTaksasi ?? null,
        keterangan: values.keterangan?.trim() || null,
      }
      const files = fotoList
        .map((f) => f.originFileObj)
        .filter((f): f is File => f instanceof File)
      const result = await createAgunanWithFoto(payload, files)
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

  const columns: ColumnsType<AgunanListItem> = [
    { title: 'ID', dataIndex: 'id', key: 'id', width: 70 },
    {
      title: 'Kredit',
      key: 'kredit',
      render: (_, r) =>
        `${r.noReferensiInternal ?? '-'} / ${r.nomorKontrak ?? '-'} (${r.loanStatus ?? '-'})`,
    },
    {
      title: 'Nasabah',
      key: 'nasabah',
      render: (_, r) => `${r.debtorCif ?? '-'} — ${r.debtorNama ?? '-'}`,
    },
    {
      title: 'Kendaraan',
      key: 'kendaraan',
      render: (_, r) =>
        [r.jenisKendaraan, r.merk, r.tipe].filter(Boolean).join(' ') || '-',
    },
    { title: 'No. Polisi', dataIndex: 'nomorPolisi', key: 'nopol', render: (v) => v ?? '-' },
    {
      title: 'Taksasi',
      dataIndex: 'nilaiTaksasi',
      key: 'taksasi',
      render: (v: number | null) => (v == null ? '-' : v.toLocaleString('id-ID')),
    },
    { title: 'Foto', dataIndex: 'jumlahFoto', key: 'foto', width: 70 },
    {
      title: 'Aksi',
      key: 'aksi',
      render: (_, row) => (
        <Button size="small" onClick={() => void openDetail(row)}>
          Detail
        </Button>
      ),
    },
  ]

  return (
    <div style={{ padding: 24 }}>
      <Space style={{ width: '100%', justifyContent: 'space-between', marginBottom: 16 }}>
        <Title level={3} style={{ margin: 0 }}>
          Agunan
        </Title>
        <Button type="primary" onClick={openCreate}>
          Tambah Agunan
        </Button>
      </Space>
      <Text type="secondary">
        Wajib pilih satu kredit (1 kredit : banyak agunan). Boleh sebelum/sesudah dropping. Foto tanpa
        GPS.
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
        title="Tambah Agunan"
        open={modalOpen}
        onCancel={() => setModalOpen(false)}
        onOk={() => void onSave()}
        confirmLoading={saving}
        okText="Simpan"
        cancelText="Batal"
        width={780}
        destroyOnClose
      >
        <Form form={form} layout="vertical" style={{ marginTop: 8 }}>
          <Form.Item
            name="loanContractId"
            label="Kredit terkait"
            rules={[{ required: true, message: 'Kredit wajib dipilih' }]}
          >
            <Select
              showSearch
              filterOption={false}
              loading={searchingKredit}
              placeholder="Cari No. Ref / kontrak / CIF / nama (semua status)"
              onSearch={(q) => void searchKredit(q)}
              options={kreditOptions.map((k) => ({
                value: k.id,
                label: `${k.noReferensiInternal} — ${k.debtorCif ?? '?'} ${k.debtorNama ?? ''} [${k.status}]`,
              }))}
            />
          </Form.Item>

          <Title level={5}>Informasi Kendaraan</Title>
          <Space wrap style={{ width: '100%' }} size="middle">
            <Form.Item name="jenisKendaraan" label="Jenis">
              <Input style={{ width: 160 }} placeholder="Motor / Mobil" />
            </Form.Item>
            <Form.Item name="merk" label="Merk">
              <Input style={{ width: 140 }} />
            </Form.Item>
            <Form.Item name="tipe" label="Type">
              <Input style={{ width: 140 }} />
            </Form.Item>
            <Form.Item name="tahunPembuatan" label="Tahun">
              <InputNumber min={1980} max={2100} style={{ width: 100 }} />
            </Form.Item>
            <Form.Item name="nomorPolisi" label="No. Polisi">
              <Input style={{ width: 140 }} />
            </Form.Item>
            <Form.Item name="warna" label="Warna">
              <Input style={{ width: 120 }} />
            </Form.Item>
            <Form.Item name="nomorMesin" label="No. Mesin">
              <Input style={{ width: 180 }} />
            </Form.Item>
            <Form.Item name="nomorRangka" label="No. Rangka">
              <Input style={{ width: 180 }} />
            </Form.Item>
          </Space>

          <Title level={5}>STNK</Title>
          <Space wrap size="middle">
            <Form.Item name="stnkNomor" label="Nomor STNK">
              <Input style={{ width: 180 }} />
            </Form.Item>
            <Form.Item name="stnkBerlakuMulai" label="Berlaku mulai">
              <DatePicker format="YYYY-MM-DD" />
            </Form.Item>
            <Form.Item name="stnkBerlakuSampai" label="s/d">
              <DatePicker format="YYYY-MM-DD" />
            </Form.Item>
          </Space>

          <Title level={5}>BPKB</Title>
          <Space wrap size="middle">
            <Form.Item name="bpkbAtasNama" label="Atas Nama">
              <Input style={{ width: 200 }} />
            </Form.Item>
            <Form.Item name="bpkbNomor" label="Nomor BPKB">
              <Input style={{ width: 160 }} />
            </Form.Item>
            <Form.Item name="bpkbTanggalDikeluarkan" label="Tgl. Dikeluarkan">
              <DatePicker format="YYYY-MM-DD" />
            </Form.Item>
            <Form.Item name="bpkbPemilik" label="Pemilik">
              <Input style={{ width: 180 }} />
            </Form.Item>
          </Space>

          <Title level={5}>Nilai Taksasi & Keterangan</Title>
          <Form.Item name="nilaiTaksasi" label="Nilai Taksasi">
            <InputNumber min={0} style={{ width: 220 }} placeholder="Rp" />
          </Form.Item>
          <Form.Item name="keterangan" label="Keterangan">
            <Input.TextArea rows={2} />
          </Form.Item>

          <Title level={5}>Foto (tanpa GPS)</Title>
          <Text type="secondary">JPG/PNG, maks. 2MB per file. Slot bebas.</Text>
          <Upload
            listType="picture"
            multiple
            accept=".jpg,.jpeg,.png"
            fileList={fotoList}
            beforeUpload={() => false}
            onChange={({ fileList }) => setFotoList(fileList)}
            style={{ marginTop: 8 }}
          >
            <Button style={{ marginTop: 8 }}>Pilih foto</Button>
          </Upload>
        </Form>
      </Modal>

      <Modal
        title="Detail Agunan"
        open={detailOpen}
        onCancel={() => setDetailOpen(false)}
        footer={[
          <Button key="close" onClick={() => setDetailOpen(false)}>
            Tutup
          </Button>,
        ]}
        width={640}
      >
        <pre style={{ whiteSpace: 'pre-wrap', margin: 0, fontSize: 13 }}>{detailText}</pre>
      </Modal>
    </div>
  )
}
