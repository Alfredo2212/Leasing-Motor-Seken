import { useCallback, useEffect, useMemo, useState } from 'react'
import { fetchLaporanFilterScope } from '../../api/laporanScope'
import {
  Alert,
  App,
  Button,
  Col,
  DatePicker,
  Form,
  Input,
  InputNumber,
  Modal,
  Radio,
  Row,
  Select,
  Space,
  Table,
  Tabs,
  Typography,
  Upload,
} from 'antd'
import { PlusOutlined, ReloadOutlined } from '@ant-design/icons'
import type { ColumnsType } from 'antd/es/table'
import type { UploadFile } from 'antd/es/upload/interface'
import dayjs from 'dayjs'
import {
  getMasterPembukuanPersediaan,
  type MasterPembukuanPersediaan,
} from '../../api/masterPembukuan'
import { listKandidat, type OtorisasiKandidat } from '../../api/otorisasi'
import { type KreditListItem } from '../../api/kredit'
import { RekeningKreditSearchInput } from '../../components/form/RekeningKreditSearchInput'
import {
  coaLabel,
  convertPersediaan,
  createPersediaan,
  getPersediaan,
  listPersediaan,
  listPersediaanDebetOptions,
  listPersediaanKreditOptions,
  persediaanFotoUrl,
  updatePersediaan,
  type CoaOption,
  type CreatePersediaanPayload,
  type PersediaanDetail,
  type PersediaanJenis,
  type PersediaanListItem,
} from '../../api/persediaan'

const { Title, Paragraph, Text } = Typography

type FormValues = {
  harga?: number
  coaDebetId?: number
  coaKreditId?: number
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
  keterangan?: string
  nama?: string
  kuantitas?: number
}

function toIsoDate(value: unknown): string | null {
  if (value == null) return null
  if (dayjs.isDayjs(value)) {
    return value.isValid() ? value.format('YYYY-MM-DD') : null
  }
  return null
}

export function TransaksiPersediaanPage() {
  const { message } = App.useApp()
  const [jenis, setJenis] = useState<PersediaanJenis>('KENDARAAN')
  const [master, setMaster] = useState<MasterPembukuanPersediaan | null>(null)
  const [debetOptions, setDebetOptions] = useState<CoaOption[]>([])
  const [kreditOptions, setKreditOptions] = useState<CoaOption[]>([])
  const [list, setList] = useState<PersediaanListItem[]>([])
  const [loadingMaster, setLoadingMaster] = useState(true)
  const [loadingCoa, setLoadingCoa] = useState(false)
  const [loadingList, setLoadingList] = useState(false)
  const [saving, setSaving] = useState(false)
  const [fotoList, setFotoList] = useState<UploadFile[]>([])
  const [hapusFotoIds, setHapusFotoIds] = useState<number[]>([])
  const [editing, setEditing] = useState<PersediaanDetail | null>(null)
  const [otorOpen, setOtorOpen] = useState(false)
  const [convertOpen, setConvertOpen] = useState(false)
  const [kandidat, setKandidat] = useState<OtorisasiKandidat[]>([])
  const [assigneeId, setAssigneeId] = useState<number | null>(null)
  const [jalur, setJalur] = useState<'REMOTE' | 'MEJA'>('REMOTE')
  const [password, setPassword] = useState('')
  const [convertLoanId, setConvertLoanId] = useState<number | null>(null)
  const [convertNorek, setConvertNorek] = useState('')
  const [convertTaksasi, setConvertTaksasi] = useState<number | null>(null)
  const [convertCoaDebetKeluarId, setConvertCoaDebetKeluarId] = useState<number | null>(null)
  const [form] = Form.useForm<FormValues>()
  const [userHome, setUserHome] = useState<string | null>(null)

  const canMutateRow = useCallback(
    (row: { kodeCabang?: string | null }) => {
      if (!userHome) return true
      const cap = (row.kodeCabang ?? '').trim()
      return cap === userHome
    },
    [userHome],
  )

  const masterOk =
    jenis === 'KENDARAAN' ? Boolean(master?.kendaraanLengkap) : Boolean(master?.lainnyaLengkap)
  const isEdit = editing != null
  const editLocked = Boolean(editing?.pengkinianMenunggu)

  const reloadMaster = useCallback(async () => {
    setLoadingMaster(true)
    try {
      const data = await getMasterPembukuanPersediaan()
      setMaster(data)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat Master Persediaan')
    } finally {
      setLoadingMaster(false)
    }
  }, [message])

  const reloadList = useCallback(async () => {
    setLoadingList(true)
    try {
      const rows = await listPersediaan({ jenis, status: 'AKTIF' })
      setList(rows)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat daftar Persediaan')
    } finally {
      setLoadingList(false)
    }
  }, [jenis, message])

  const reloadCoa = useCallback(async () => {
    if (!masterOk) {
      setDebetOptions([])
      setKreditOptions([])
      return
    }
    setLoadingCoa(true)
    try {
      const [debet, kredit] = await Promise.all([
        listPersediaanDebetOptions(jenis),
        listPersediaanKreditOptions(),
      ])
      setDebetOptions(debet)
      setKreditOptions(kredit)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat opsi COA')
      setDebetOptions([])
      setKreditOptions([])
    } finally {
      setLoadingCoa(false)
    }
  }, [jenis, masterOk, message])

  useEffect(() => {
    void reloadMaster()
  }, [reloadMaster])

  useEffect(() => {
    void reloadList()
  }, [reloadList])

  useEffect(() => {
    void fetchLaporanFilterScope()
      .then((s) => setUserHome(s.homeBranch?.trim() || null))
      .catch(() => setUserHome(null))
  }, [])

  useEffect(() => {
    void reloadCoa()
  }, [reloadCoa])

  useEffect(() => {
    form.resetFields()
    setFotoList([])
    setHapusFotoIds([])
    setEditing(null)
  }, [jenis, form])

  const loadEdit = async (id: number, row?: PersediaanListItem) => {
    if (row && !canMutateRow(row)) {
      message.warning('Dokumen bukan cabang home Anda — hanya dapat dilihat.')
      return
    }
    try {
      const d = await getPersediaan(id)
      if (!canMutateRow(d)) {
        message.warning('Dokumen bukan cabang home Anda — hanya dapat dilihat.')
        return
      }
      setEditing(d)
      form.setFieldsValue({
        harga: Number(d.harga),
        coaDebetId: d.coaDebetId,
        coaKreditId: d.coaKreditId,
        jenisKendaraan: d.jenisKendaraan ?? undefined,
        merk: d.merk ?? undefined,
        tipe: d.tipe ?? undefined,
        tahunPembuatan: d.tahunPembuatan,
        nomorPolisi: d.nomorPolisi ?? undefined,
        nomorMesin: d.nomorMesin ?? undefined,
        nomorRangka: d.nomorRangka ?? undefined,
        warna: d.warna ?? undefined,
        stnkNomor: d.stnkNomor ?? undefined,
        stnkBerlakuMulai: d.stnkBerlakuMulai ? dayjs(d.stnkBerlakuMulai) : null,
        stnkBerlakuSampai: d.stnkBerlakuSampai ? dayjs(d.stnkBerlakuSampai) : null,
        bpkbAtasNama: d.bpkbAtasNama ?? undefined,
        bpkbNomor: d.bpkbNomor ?? undefined,
        bpkbTanggalDikeluarkan: d.bpkbTanggalDikeluarkan
          ? dayjs(d.bpkbTanggalDikeluarkan)
          : null,
        bpkbPemilik: d.bpkbPemilik ?? undefined,
        keterangan: d.keterangan ?? undefined,
        nama: d.nama ?? undefined,
        kuantitas: d.kuantitas ?? undefined,
      })
      setHapusFotoIds([])
      setFotoList(
        (d.foto ?? []).map((f) => ({
          uid: `existing-${f.id}`,
          name: f.originalFilename || `foto-${f.id}`,
          status: 'done',
          url: persediaanFotoUrl(d.id, f.id),
        })),
      )
      if (d.pengkinianMenunggu) {
        message.warning('Pengkinian / convert menunggu otorisasi — form dikunci.')
      }
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat detail')
    }
  }

  const clearEdit = () => {
    setEditing(null)
    form.resetFields()
    setFotoList([])
    setHapusFotoIds([])
  }

  const onFotoChange = (nextList: UploadFile[]) => {
    const next = nextList.slice(0, 12)
    const keepExistingIds = new Set(
      next
        .filter((f) => typeof f.uid === 'string' && f.uid.startsWith('existing-'))
        .map((f) => Number(String(f.uid).replace('existing-', '')))
        .filter((n) => Number.isFinite(n)),
    )
    const prevExistingIds = fotoList
      .filter((f) => typeof f.uid === 'string' && f.uid.startsWith('existing-'))
      .map((f) => Number(String(f.uid).replace('existing-', '')))
      .filter((n) => Number.isFinite(n))
    const removed = prevExistingIds.filter((id) => !keepExistingIds.has(id))
    if (removed.length > 0) {
      setHapusFotoIds((prev) => [...new Set([...prev, ...removed])])
    }
    setFotoList(next)
  }

  const openOtorModal = async () => {
    try {
      const list = await listKandidat('OTOR_PERSEDIAAN')
      setKandidat(list)
      setAssigneeId(null)
      setJalur('REMOTE')
      setPassword('')
      setOtorOpen(true)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat kandidat otor')
    }
  }

  const openConvertModal = async () => {
    if (!editing || editing.jenis !== 'KENDARAAN') return
    if (editLocked) {
      message.warning('Sudah ada pengkinian / convert yang menunggu otorisasi.')
      return
    }
    try {
      const list = await listKandidat('OTOR_PERSEDIAAN')
      setKandidat(list)
      setAssigneeId(null)
      setJalur('REMOTE')
      setPassword('')
      setConvertLoanId(null)
      setConvertNorek('')
      setConvertTaksasi(null)
      setConvertCoaDebetKeluarId(null)
      setConvertOpen(true)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat kandidat otor')
    }
  }

  const onKreditPickedConvert = (item: KreditListItem) => {
    setConvertLoanId(item.id)
    setConvertNorek(item.nomorRekeningKredit?.trim() ?? '')
  }

  const clearKreditConvert = () => {
    setConvertLoanId(null)
    setConvertNorek('')
  }

  const onConfirmConvert = async () => {
    if (!editing) return
    if (convertLoanId == null) {
      message.error('Kontrak kredit wajib dipilih.')
      return
    }
    if (convertTaksasi == null || convertTaksasi <= 0) {
      message.error('Nilai taksasi wajib diisi.')
      return
    }
    if (convertCoaDebetKeluarId == null) {
      message.error('COA Debet keluar wajib dipilih.')
      return
    }
    if (convertCoaDebetKeluarId === editing.coaDebetId) {
      message.error('COA Debet keluar tidak boleh sama dengan leaf Persediaan.')
      return
    }
    if (!assigneeId) {
      message.error('Pilih petugas otorisasi.')
      return
    }
    if (jalur === 'MEJA' && !password.trim()) {
      message.error('Password tukang otor wajib diisi.')
      return
    }
    try {
      setSaving(true)
      const res = await convertPersediaan(editing.id, {
        loanContractId: convertLoanId,
        nilaiTaksasi: convertTaksasi,
        coaDebetKeluarId: convertCoaDebetKeluarId,
        pengkinianAssigneeUserId: assigneeId,
        pengkinianJalur: jalur,
        pengkinianPassword: jalur === 'MEJA' ? password : undefined,
      })
      message.success(res.message)
      setConvertOpen(false)
      clearEdit()
      await reloadList()
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal mengajukan convert')
    } finally {
      setSaving(false)
    }
  }

  const debetSelect = useMemo(
    () => debetOptions.map((o) => ({ value: o.id, label: coaLabel(o) })),
    [debetOptions],
  )
  const kreditSelect = useMemo(
    () => kreditOptions.map((o) => ({ value: o.id, label: coaLabel(o) })),
    [kreditOptions],
  )

  const buildFieldPayload = (values: FormValues) => {
    const base = {
      harga: values.harga!,
      keterangan: values.keterangan?.trim() || null,
    }
    if (jenis === 'KENDARAAN') {
      return {
        ...base,
        jenisKendaraan: values.jenisKendaraan?.trim() || null,
        merk: values.merk?.trim() || null,
        tipe: values.tipe?.trim() || null,
        tahunPembuatan: values.tahunPembuatan ?? null,
        nomorPolisi: values.nomorPolisi?.trim() || null,
        nomorMesin: values.nomorMesin?.trim() || null,
        nomorRangka: values.nomorRangka?.trim() || null,
        warna: values.warna?.trim() || null,
        stnkNomor: values.stnkNomor?.trim() || null,
        stnkBerlakuMulai: toIsoDate(values.stnkBerlakuMulai),
        stnkBerlakuSampai: toIsoDate(values.stnkBerlakuSampai),
        bpkbAtasNama: values.bpkbAtasNama?.trim() || null,
        bpkbNomor: values.bpkbNomor?.trim() || null,
        bpkbTanggalDikeluarkan: toIsoDate(values.bpkbTanggalDikeluarkan),
        bpkbPemilik: values.bpkbPemilik?.trim() || null,
      }
    }
    return {
      ...base,
      nama: values.nama?.trim() || null,
      kuantitas: values.kuantitas ?? null,
    }
  }

  const onSubmitCreate = async () => {
    if (!masterOk) {
      message.warning('COA Belum diatur')
      return
    }
    try {
      const values = await form.validateFields()
      if (!values.harga || !values.coaDebetId || !values.coaKreditId) {
        message.error('Harga dan COA Debet/Kredit wajib diisi.')
        return
      }
      if (values.coaDebetId === values.coaKreditId) {
        message.error('COA Debet dan Kredit tidak boleh sama.')
        return
      }
      const payload: CreatePersediaanPayload = {
        jenis,
        coaDebetId: values.coaDebetId,
        coaKreditId: values.coaKreditId,
        ...buildFieldPayload(values),
      }
      const files = fotoList.flatMap((item) => {
        const f = item.originFileObj
        return f instanceof File ? [f] : []
      })
      setSaving(true)
      const res = await createPersediaan(payload, files.length ? files : undefined)
      message.success(res.message)
      clearEdit()
      await reloadList()
    } catch (err) {
      if (err && typeof err === 'object' && 'errorFields' in err) return
      message.error(err instanceof Error ? err.message : 'Gagal mencatat Persediaan')
    } finally {
      setSaving(false)
    }
  }

  const onConfirmPengkinian = async () => {
    if (!editing) return
    if (!assigneeId) {
      message.error('Pilih petugas otorisasi.')
      return
    }
    if (jalur === 'MEJA' && !password.trim()) {
      message.error('Password tukang otor wajib diisi.')
      return
    }
    try {
      const values = await form.validateFields()
      if (!values.harga) {
        message.error('Harga wajib diisi.')
        return
      }
      const files = fotoList.flatMap((item) => {
        const f = item.originFileObj
        return f instanceof File ? [f] : []
      })
      setSaving(true)
      const res = await updatePersediaan(
        editing.id,
        {
          ...buildFieldPayload(values),
          pengkinianAssigneeUserId: assigneeId,
          pengkinianJalur: jalur,
          pengkinianPassword: jalur === 'MEJA' ? password : undefined,
          hapusFotoIds: hapusFotoIds.length ? hapusFotoIds : undefined,
        },
        files.length ? files : undefined,
      )
      message.success(res.message)
      setOtorOpen(false)
      clearEdit()
      await reloadList()
    } catch (err) {
      if (err && typeof err === 'object' && 'errorFields' in err) return
      message.error(err instanceof Error ? err.message : 'Gagal mengajukan pengkinian')
    } finally {
      setSaving(false)
    }
  }

  const columns: ColumnsType<PersediaanListItem> = [
    { title: 'ID', dataIndex: 'id', width: 70 },
    { title: 'Tanggal', dataIndex: 'tanggalSet', width: 120 },
    { title: 'Ringkasan', dataIndex: 'ringkasan' },
    {
      title: 'Harga',
      dataIndex: 'harga',
      width: 140,
      align: 'right',
      render: (v: number) => `Rp ${Number(v).toLocaleString('id-ID')}`,
    },
    { title: 'Cabang', dataIndex: 'kodeCabang', width: 80 },
    { title: 'Foto', dataIndex: 'jumlahFoto', width: 70 },
  ]

  const formDisabled =
    (!isEdit && (!masterOk || loadingMaster || loadingCoa)) || editLocked

  return (
    <div style={{ padding: 16 }}>
      <Title level={4} style={{ marginTop: 0 }}>
        Persediaan
      </Title>
      <Paragraph type="secondary">
        Create langsung tanpa otorisasi. Pengkinian field/harga/foto dan convert Kendaraan → Agunan
        wajib OTOR_PERSEDIAAN — live tidak berubah sampai Setuju. COA create terkunci.
      </Paragraph>

      <Alert
        type={masterOk ? 'success' : 'warning'}
        showIcon
        style={{ marginBottom: 16 }}
        message={
          masterOk
            ? 'Induk COA siap untuk tab ini.'
            : 'COA Belum diatur — lengkapi Master Pembukuan → Persediaan sebelum create.'
        }
      />

      <Tabs
        activeKey={jenis}
        onChange={(k) => setJenis(k as PersediaanJenis)}
        items={[
          { key: 'KENDARAAN', label: 'Kendaraan' },
          { key: 'LAINNYA', label: 'Lainnya' },
        ]}
      />

      <Form form={form} layout="vertical" disabled={formDisabled} style={{ maxWidth: 960 }}>
        {jenis === 'KENDARAAN' ? (
          <>
            <Row gutter={12}>
              <Col xs={24} md={8}>
                <Form.Item name="jenisKendaraan" label="Jenis Kendaraan">
                  <Input allowClear />
                </Form.Item>
              </Col>
              <Col xs={24} md={8}>
                <Form.Item name="merk" label="Merk">
                  <Input allowClear />
                </Form.Item>
              </Col>
              <Col xs={24} md={8}>
                <Form.Item name="tipe" label="Tipe">
                  <Input allowClear />
                </Form.Item>
              </Col>
            </Row>
            <Row gutter={12}>
              <Col xs={24} md={6}>
                <Form.Item name="tahunPembuatan" label="Tahun">
                  <InputNumber style={{ width: '100%' }} min={1900} max={2100} />
                </Form.Item>
              </Col>
              <Col xs={24} md={6}>
                <Form.Item name="nomorPolisi" label="No. Polisi">
                  <Input allowClear />
                </Form.Item>
              </Col>
              <Col xs={24} md={6}>
                <Form.Item name="warna" label="Warna">
                  <Input allowClear />
                </Form.Item>
              </Col>
              <Col xs={24} md={6}>
                <Form.Item name="nomorMesin" label="No. Mesin">
                  <Input allowClear />
                </Form.Item>
              </Col>
            </Row>
            <Row gutter={12}>
              <Col xs={24} md={8}>
                <Form.Item name="nomorRangka" label="No. Rangka">
                  <Input allowClear />
                </Form.Item>
              </Col>
              <Col xs={24} md={8}>
                <Form.Item name="stnkNomor" label="STNK Nomor">
                  <Input allowClear />
                </Form.Item>
              </Col>
              <Col xs={24} md={4}>
                <Form.Item name="stnkBerlakuMulai" label="STNK Mulai">
                  <DatePicker style={{ width: '100%' }} format="YYYY-MM-DD" />
                </Form.Item>
              </Col>
              <Col xs={24} md={4}>
                <Form.Item name="stnkBerlakuSampai" label="STNK s.d.">
                  <DatePicker style={{ width: '100%' }} format="YYYY-MM-DD" />
                </Form.Item>
              </Col>
            </Row>
            <Row gutter={12}>
              <Col xs={24} md={8}>
                <Form.Item name="bpkbAtasNama" label="BPKB Atas Nama">
                  <Input allowClear />
                </Form.Item>
              </Col>
              <Col xs={24} md={8}>
                <Form.Item name="bpkbNomor" label="BPKB Nomor">
                  <Input allowClear />
                </Form.Item>
              </Col>
              <Col xs={24} md={8}>
                <Form.Item name="bpkbTanggalDikeluarkan" label="BPKB Tanggal">
                  <DatePicker style={{ width: '100%' }} format="YYYY-MM-DD" />
                </Form.Item>
              </Col>
            </Row>
            <Form.Item name="bpkbPemilik" label="BPKB Pemilik">
              <Input allowClear />
            </Form.Item>
            <Form.Item label="Foto (opsional)">
              <Upload
                listType="picture-card"
                fileList={fotoList}
                beforeUpload={() => false}
                onChange={({ fileList: fl }) => onFotoChange(fl)}
                accept="image/jpeg,image/png,.jpg,.jpeg,.png"
                disabled={editLocked}
              >
                {fotoList.length >= 12 ? null : (
                  <div>
                    <PlusOutlined />
                    <div style={{ marginTop: 8 }}>Unggah</div>
                  </div>
                )}
              </Upload>
            </Form.Item>
          </>
        ) : (
          <Row gutter={12}>
            <Col xs={24} md={12}>
              <Form.Item
                name="nama"
                label="Nama"
                rules={[{ required: true, message: 'Nama wajib diisi' }]}
              >
                <Input allowClear />
              </Form.Item>
            </Col>
            <Col xs={24} md={6}>
              <Form.Item
                name="kuantitas"
                label="Kuantitas"
                rules={[{ required: true, message: 'Kuantitas wajib diisi' }]}
                extra="Pencatatan saja — tidak mengalikan harga."
              >
                <InputNumber style={{ width: '100%' }} min={1} precision={0} />
              </Form.Item>
            </Col>
          </Row>
        )}

        <Form.Item name="keterangan" label="Keterangan">
          <Input.TextArea rows={2} maxLength={1000} showCount />
        </Form.Item>

        <Row gutter={12}>
          <Col xs={24} md={8}>
            <Form.Item
              name="harga"
              label={jenis === 'LAINNYA' ? 'Harga total' : 'Harga'}
              rules={[{ required: true, message: 'Harga wajib diisi' }]}
            >
              <InputNumber style={{ width: '100%' }} min={1} precision={0} />
            </Form.Item>
          </Col>
          <Col xs={24} md={8}>
            <Form.Item
              name="coaDebetId"
              label="COA Debet"
              rules={isEdit ? undefined : [{ required: true, message: 'COA Debet wajib dipilih' }]}
              extra={
                isEdit
                  ? 'Terkunci (tidak bisa diganti di pengkinian).'
                  : 'Leaf di bawah induk Master Persediaan.'
              }
            >
              <Select
                showSearch
                optionFilterProp="label"
                options={debetSelect}
                placeholder={masterOk ? 'Pilih leaf Debet' : 'COA Belum diatur'}
                loading={loadingCoa}
                disabled={isEdit}
              />
            </Form.Item>
          </Col>
          <Col xs={24} md={8}>
            <Form.Item
              name="coaKreditId"
              label="COA Kredit"
              rules={isEdit ? undefined : [{ required: true, message: 'COA Kredit wajib dipilih' }]}
              extra={
                isEdit
                  ? 'Terkunci (tidak bisa diganti di pengkinian).'
                  : 'Leaf bebas (bukan Titipan/Kas).'
              }
            >
              <Select
                showSearch
                optionFilterProp="label"
                options={kreditSelect}
                placeholder={masterOk ? 'Pilih leaf Kredit' : 'COA Belum diatur'}
                loading={loadingCoa}
                disabled={isEdit}
              />
            </Form.Item>
          </Col>
        </Row>

        <Space style={{ marginBottom: 24 }} wrap>
          {isEdit ? (
            <>
              <Button
                type="primary"
                loading={saving}
                disabled={formDisabled}
                onClick={() => void openOtorModal()}
              >
                Ajukan Pengkinian
              </Button>
              {jenis === 'KENDARAAN' ? (
                <Button
                  loading={saving}
                  disabled={editLocked}
                  onClick={() => void openConvertModal()}
                >
                  Jadikan Agunan
                </Button>
              ) : null}
              <Button onClick={clearEdit}>Batal edit</Button>
              <Text type="secondary">
                Edit #{editing.id}
                {editLocked ? ' — menunggu otorisasi' : ''}
              </Text>
            </>
          ) : (
            <>
              <Button
                type="primary"
                loading={saving}
                disabled={formDisabled}
                onClick={() => void onSubmitCreate()}
              >
                Simpan & Posting Jurnal
              </Button>
              <Text type="secondary">Tanpa otorisasi — langsung AKTIF.</Text>
            </>
          )}
        </Space>
      </Form>

      <Modal
        title="Window otor — Pengkinian Persediaan"
        open={otorOpen}
        onCancel={() => setOtorOpen(false)}
        onOk={() => void onConfirmPengkinian()}
        okText="Kirim"
        cancelText="Batal"
        confirmLoading={saving}
        destroyOnClose
      >
        <Form layout="vertical">
          <Form.Item label="Petugas otorisasi" required>
            <Select
              showSearch
              optionFilterProp="label"
              placeholder="User ber-HAK Otorisasi Persediaan"
              value={assigneeId ?? undefined}
              onChange={(v) => setAssigneeId(v)}
              options={kandidat.map((k) => ({
                value: k.userId,
                label: `${k.fullName} (${k.username})`,
              }))}
            />
          </Form.Item>
          <Form.Item label="Jalur">
            <Radio.Group
              value={jalur}
              onChange={(e) => setJalur(e.target.value as 'REMOTE' | 'MEJA')}
              options={[
                { value: 'REMOTE', label: 'Remote' },
                { value: 'MEJA', label: 'Meja' },
              ]}
            />
          </Form.Item>
          {jalur === 'MEJA' ? (
            <Form.Item label="Password tukang otor" required>
              <Input.Password value={password} onChange={(e) => setPassword(e.target.value)} />
            </Form.Item>
          ) : null}
        </Form>
      </Modal>

      <Modal
        title="Jadikan Agunan — Convert Persediaan"
        open={convertOpen}
        onCancel={() => setConvertOpen(false)}
        onOk={() => void onConfirmConvert()}
        okText="Ajukan Convert"
        cancelText="Batal"
        confirmLoading={saving}
        destroyOnClose
        width={560}
      >
        <Alert
          type="info"
          showIcon
          style={{ marginBottom: 16 }}
          message="One-way: setelah Setuju, stok keluar (DIPINDAHKAN_AGUNAN) dan Agunan COMPLETE terikat kontrak."
        />
        <Form layout="vertical">
          <Form.Item
            label="Kontrak kredit (ACTIVE)"
            required
            extra="Cari no. rekening / nama / CIF."
          >
            <RekeningKreditSearchInput
              value={convertNorek}
              onChange={setConvertNorek}
              onPicked={onKreditPickedConvert}
              onCleared={clearKreditConvert}
              activeOnly
              placeholder="Cari no. rekening / nama / CIF"
            />
          </Form.Item>
          <Form.Item label="Nilai taksasi" required>
            <InputNumber
              style={{ width: '100%' }}
              min={1}
              precision={0}
              value={convertTaksasi ?? undefined}
              onChange={(v) => setConvertTaksasi(typeof v === 'number' ? v : null)}
            />
          </Form.Item>
          <Form.Item
            label="COA Debet keluar"
            required
            extra="Leaf bebas (bukan leaf Persediaan create)."
          >
            <Select
              showSearch
              optionFilterProp="label"
              placeholder="Pilih leaf Debet keluar"
              value={convertCoaDebetKeluarId ?? undefined}
              onChange={(v) => setConvertCoaDebetKeluarId(v)}
              options={kreditSelect.filter((o) => o.value !== editing?.coaDebetId)}
            />
          </Form.Item>
          <Form.Item label="Petugas otorisasi" required>
            <Select
              showSearch
              optionFilterProp="label"
              placeholder="User ber-HAK Otorisasi Persediaan"
              value={assigneeId ?? undefined}
              onChange={(v) => setAssigneeId(v)}
              options={kandidat.map((k) => ({
                value: k.userId,
                label: `${k.fullName} (${k.username})`,
              }))}
            />
          </Form.Item>
          <Form.Item label="Jalur">
            <Radio.Group
              value={jalur}
              onChange={(e) => setJalur(e.target.value as 'REMOTE' | 'MEJA')}
              options={[
                { value: 'REMOTE', label: 'Remote' },
                { value: 'MEJA', label: 'Meja' },
              ]}
            />
          </Form.Item>
          {jalur === 'MEJA' ? (
            <Form.Item label="Password tukang otor" required>
              <Input.Password value={password} onChange={(e) => setPassword(e.target.value)} />
            </Form.Item>
          ) : null}
        </Form>
      </Modal>

      <Space style={{ marginBottom: 8 }}>
        <Title level={5} style={{ margin: 0 }}>
          Daftar AKTIF — {jenis === 'KENDARAAN' ? 'Kendaraan' : 'Lainnya'}
        </Title>
        <Button
          icon={<ReloadOutlined />}
          size="small"
          loading={loadingList}
          onClick={() => void reloadList()}
        >
          Muat ulang
        </Button>
      </Space>
      <Table
        rowKey="id"
        size="small"
        loading={loadingList}
        columns={columns}
        dataSource={list}
        pagination={{ pageSize: 10 }}
        onRow={(row) => ({
          onDoubleClick: () => void loadEdit(row.id, row),
          style: { cursor: canMutateRow(row) ? 'pointer' : 'default' },
        })}
      />
      <Paragraph type="secondary" style={{ marginTop: 8 }}>
        Double-click baris untuk pengkinian (COA tetap terkunci). Tab Kendaraan: tombol Jadikan
        Agunan saat edit.
      </Paragraph>
    </div>
  )
}
