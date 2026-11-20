import { useEffect, useState } from 'react'
import { App, Button, Form, Input, Space, Typography } from 'antd'
import { useNavigate, useParams } from 'react-router-dom'
import {
  createBap,
  downloadBapPdf,
  getBap,
  setBapAktif,
  updateBap,
  type BapDetail,
  type BapForm,
} from '../../api/bap'

const TEXT_FIELDS: { name: keyof BapForm; label: string }[] = [
  { name: 'jenisKendaraan', label: 'Jenis Kendaraan' },
  { name: 'merk', label: 'Merk' },
  { name: 'type', label: 'Type' },
  { name: 'tahunPembuatan', label: 'Tahun Pembuatan' },
  { name: 'nomorPolisi', label: 'Nomor Polisi' },
  { name: 'nomorMesin', label: 'Nomor Mesin' },
  { name: 'nomorRangka', label: 'Nomor Rangka' },
  { name: 'warna', label: 'Warna' },
  { name: 'nomorStnk', label: 'Nomor STNK' },
  { name: 'bpkbAtasNama', label: 'BPKB Atas Nama' },
  { name: 'bpkbNomor', label: 'BPKB Nomor' },
  { name: 'pemilik', label: 'Pemilik' },
  { name: 'namaShowroom', label: 'Nama Showroom' },
]

const MONEY_FIELDS: { name: keyof BapForm; label: string }[] = [
  { name: 'nilaiTaksasiHargaPasar', label: 'Nilai Taksasi Harga Pasar (Rp)' },
  { name: 'nilaiTaksasiInternet', label: 'Nilai Taksasi Internet (Rp)' },
  { name: 'nilaiTaksasiShowroom', label: 'Nilai Taksasi Showroom (Rp)' },
  { name: 'nilaiTaksasiPenjual', label: 'Nilai Taksasi Penjual (Rp)' },
]

function toForm(detail: BapDetail): BapForm {
  return {
    namaDebitur: detail.namaDebitur,
    jenisKendaraan: detail.jenisKendaraan,
    merk: detail.merk,
    type: detail.type,
    tahunPembuatan: detail.tahunPembuatan,
    nomorPolisi: detail.nomorPolisi,
    nomorMesin: detail.nomorMesin,
    nomorRangka: detail.nomorRangka,
    warna: detail.warna,
    nomorStnk: detail.nomorStnk,
    tanggalBerlakuStnkMulai: detail.tanggalBerlakuStnkMulai,
    tanggalBerlakuStnkAkhir: detail.tanggalBerlakuStnkAkhir,
    bpkbAtasNama: detail.bpkbAtasNama,
    bpkbNomor: detail.bpkbNomor,
    bpkbTanggalDikeluarkan: detail.bpkbTanggalDikeluarkan,
    pemilik: detail.pemilik,
    nilaiTaksasiHargaPasar: detail.nilaiTaksasiHargaPasar?.toString() ?? null,
    nilaiTaksasiInternet: detail.nilaiTaksasiInternet?.toString() ?? null,
    nilaiTaksasiShowroom: detail.nilaiTaksasiShowroom?.toString() ?? null,
    namaShowroom: detail.namaShowroom,
    nilaiTaksasiPenjual: detail.nilaiTaksasiPenjual?.toString() ?? null,
    keteranganLainnya: detail.keteranganLainnya,
  }
}

export function LaporanBapDetailPage() {
  const { message, modal } = App.useApp()
  const navigate = useNavigate()
  const params = useParams()
  const creating = params.id === 'baru'
  const id = creating ? null : Number(params.id)
  const [form] = Form.useForm<BapForm>()
  const [detail, setDetail] = useState<BapDetail | null>(null)
  const [saving, setSaving] = useState(false)

  useEffect(() => {
    if (creating || id == null || Number.isNaN(id)) return
    void getBap(id)
      .then((row) => {
        setDetail(row)
        form.setFieldsValue(toForm(row))
      })
      .catch((err: unknown) => {
        message.error(err instanceof Error ? err.message : 'Gagal memuat BAP')
      })
  }, [creating, id, form, message])

  const onSave = async () => {
    const values = await form.validateFields()
    setSaving(true)
    try {
      const saved = creating ? await createBap(values) : await updateBap(id as number, values)
      message.success(creating ? 'BAP berhasil dibuat.' : 'BAP berhasil disimpan.')
      navigate(`/pengajuan/bap/${saved.id}`)
      setDetail(saved)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan BAP')
    } finally {
      setSaving(false)
    }
  }

  const onPrint = async () => {
    if (id == null) return
    try {
      await downloadBapPdf(id)
      const fresh = await getBap(id)
      setDetail(fresh)
      message.success('PDF Laporan BAP diunduh.')
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal mencetak PDF')
    }
  }

  const onToggle = () => {
    if (!detail || id == null) return
    const next = !detail.aktif
    modal.confirm({
      title: next ? 'Aktifkan kembali BAP ini?' : 'Nonaktifkan BAP ini?',
      content: next
        ? 'BAP dan Foto Agunan pasangan akan ditampilkan lagi.'
        : 'Foto Agunan pasangan ikut nonaktif. BAP yang sudah punya nomor tidak bisa dinonaktifkan.',
      okText: next ? 'Aktifkan' : 'Nonaktifkan',
      cancelText: 'Batal',
      onOk: async () => {
        try {
          const saved = await setBapAktif(id, next)
          setDetail(saved)
          message.success(next ? 'BAP diaktifkan kembali.' : 'BAP dinonaktifkan.')
        } catch (err) {
          message.error(err instanceof Error ? err.message : 'Gagal mengubah status')
          throw err
        }
      },
    })
  }

  return (
    <Space direction="vertical" size="middle" style={{ width: '100%', maxWidth: 820 }}>
      <Button type="link" onClick={() => navigate('/pengajuan/bap')} style={{ paddingLeft: 0 }}>
        Kembali ke daftar
      </Button>
      {!creating && detail ? (
        <Typography.Paragraph type="secondary">
          Nomor: {detail.nomorBap || 'Belum dicetak'} · Submitter: {detail.submitterName}
          {detail.bapEdgeId ? ` · ID Edge ${detail.bapEdgeId}` : ' · Dibuat di Core'}
        </Typography.Paragraph>
      ) : null}
      <Form form={form} layout="vertical">
        <Form.Item name="namaDebitur" label="Nama Debitur" rules={[{ required: true, message: 'Nama Debitur wajib diisi.' }]}>
          <Input />
        </Form.Item>
        {TEXT_FIELDS.map((field) => (
          <Form.Item key={field.name} name={field.name} label={field.label}>
            <Input />
          </Form.Item>
        ))}
        <Form.Item name="tanggalBerlakuStnkMulai" label="Tanggal Berlaku STNK mulai">
          <Input type="date" />
        </Form.Item>
        <Form.Item name="tanggalBerlakuStnkAkhir" label="Tanggal Berlaku STNK akhir">
          <Input type="date" />
        </Form.Item>
        <Form.Item name="bpkbTanggalDikeluarkan" label="BPKB Tanggal Dikeluarkan">
          <Input type="date" />
        </Form.Item>
        {MONEY_FIELDS.map((field) => (
          <Form.Item key={field.name} name={field.name} label={field.label}>
            <Input inputMode="decimal" placeholder="contoh 15000000" />
          </Form.Item>
        ))}
        <Form.Item name="keteranganLainnya" label="Keterangan Lainnya">
          <Input.TextArea rows={3} />
        </Form.Item>
      </Form>
      <Space wrap>
        <Button type="primary" loading={saving} onClick={() => void onSave()}>
          Simpan
        </Button>
        {!creating ? (
          <Button onClick={() => void onPrint()} disabled={id == null}>
            Cetak PDF Laporan BAP
          </Button>
        ) : null}
        {!creating && detail ? (
          <Button danger={detail.aktif} onClick={onToggle}>
            {detail.aktif ? 'Nonaktifkan' : 'Aktifkan kembali'}
          </Button>
        ) : null}
      </Space>
    </Space>
  )
}
