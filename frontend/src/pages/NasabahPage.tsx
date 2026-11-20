import { useEffect, useMemo, useRef, useState } from 'react'
import {
  CheckCircleFilled,
  CloseCircleOutlined,
  PlusOutlined,
  SaveOutlined,
  TeamOutlined,
  UserAddOutlined,
} from '@ant-design/icons'
import {
  Alert,
  Button,
  Checkbox,
  Col,
  DatePicker,
  Divider,
  Form,
  Input,
  InputNumber,
  Modal,
  Row,
  Select,
  Space,
  Steps,
  Switch,
  Table,
  Tag,
  Tabs,
  Typography,
  Upload,
  App,
} from 'antd'
import type { ColumnsType } from 'antd/es/table'
import type { UploadFile } from 'antd/es/upload/interface'
import dayjs from 'dayjs'
import {
  checkNik,
  createDebitur,
  fetchDebiturFotoBlob,
  getDebitur,
  listDebitur,
  listWilayah,
  setDebiturAktif,
  updateDebitur,
  type CreateDebiturPayload,
  type Debitur,
  type DebiturFotoJenis,
  type DebiturListItem,
  type Wilayah,
} from '../api/debitur'
import { listKandidat, type OtorisasiKandidat } from '../api/otorisasi'
import { SettingPageLayout } from './setting/SettingPageLayout'
import styles from './NasabahPage.module.css'

const { Text } = Typography

type FormValues = Record<string, unknown>
type NikStatus = 'idle' | 'checking' | 'ok' | 'error'

function toIsoDate(value: unknown): string | null {
  if (value == null) return null
  if (dayjs.isDayjs(value)) {
    return value.isValid() ? value.format('YYYY-MM-DD') : null
  }
  return null
}

function isFormValidateError(err: unknown): boolean {
  return (
    typeof err === 'object' &&
    err != null &&
    'errorFields' in err &&
    Array.isArray((err as { errorFields?: unknown }).errorFields)
  )
}

const JENIS_KELAMIN = [
  { value: 'LAKI_LAKI', label: 'Laki-laki' },
  { value: 'PEREMPUAN', label: 'Perempuan' },
]

const STATUS_KAWIN = [
  { value: 'BELUM_KAWIN', label: 'Belum Kawin' },
  { value: 'KAWIN', label: 'Kawin' },
  { value: 'CERAI_HIDUP', label: 'Cerai Hidup' },
  { value: 'CERAI_MATI', label: 'Cerai Mati' },
]

const AGAMA = ['Islam', 'Kristen', 'Katolik', 'Hindu', 'Buddha', 'Konghucu', 'Lainnya'].map((v) => ({
  value: v,
  label: v,
}))

const PENDIDIKAN = [
  'SD',
  'SMP',
  'SMA/SMK',
  'D1',
  'D2',
  'D3',
  'S1',
  'S2',
  'S3',
  'Lainnya',
].map((v) => ({ value: v, label: v }))

const STATUS_RUMAH = [
  { value: 'MILIK_SENDIRI', label: 'Milik Sendiri' },
  { value: 'MILIK_ORANG_TUA', label: 'Milik Orang Tua' },
  { value: 'SEWA_KONTRAK', label: 'Sewa/Kontrak' },
  { value: 'RUMAH_DINAS', label: 'Rumah Dinas' },
]

const STATUS_KERJA = [
  'Karyawan Swasta',
  'PNS',
  'BUMN',
  'Profesional',
  'Wirausaha',
  'TNI/Polri',
].map((v) => ({ value: v, label: v }))

const JABATAN = ['Staff', 'Supervisor', 'Manajer', 'Direktur', 'Pemilik'].map((v) => ({
  value: v,
  label: v,
}))

const STATUS_PEGAWAI = [
  { value: 'TETAP', label: 'Tetap' },
  { value: 'KONTRAK', label: 'Kontrak' },
  { value: 'PROBATION', label: 'Probation' },
]

const STEP_ITEMS = [
  { title: 'Identitas' },
  { title: 'Alamat' },
  { title: 'Kontak' },
  { title: 'Pekerjaan' },
]

function fileFromList(list: UploadFile[] | undefined): File | null {
  const raw = list?.[0]?.originFileObj
  return raw instanceof File ? raw : null
}

function OkMark({ show }: { show: boolean }) {
  if (!show) return null
  return <CheckCircleFilled className={styles.checkOk} />
}

function WilayahSelect(props: {
  label: string
  name: string
  options: Wilayah[]
  disabled?: boolean
  loading?: boolean
  /** Pesan saat induk belum dipilih (select dinonaktifkan). */
  waitParentHint?: string
  onChange?: (id: number | undefined) => void
  placeholder?: string
}) {
  const emptyHint = props.disabled
    ? (props.waitParentHint ?? 'Pilih wilayah induk terlebih dahulu')
    : props.loading
      ? 'Memuat data wilayah…'
      : props.options.length === 0
        ? 'Data wilayah tidak tersedia'
        : 'Tidak ditemukan'

  return (
    <Form.Item name={props.name} label={props.label}>
      <Select
        allowClear
        showSearch
        optionFilterProp="label"
        filterOption={(input, option) =>
          String(option?.label ?? '')
            .toLowerCase()
            .includes(input.trim().toLowerCase())
        }
        disabled={props.disabled}
        loading={props.loading}
        placeholder={
          props.disabled
            ? (props.waitParentHint ?? 'Pilih wilayah induk terlebih dahulu')
            : (props.placeholder ?? 'Pilih…')
        }
        options={props.options.map((w) => ({ value: w.id, label: w.nama }))}
        notFoundContent={emptyHint}
        onChange={(v) => props.onChange?.(v as number | undefined)}
      />
    </Form.Item>
  )
}

function PhotoDragger(props: {
  name: string
  existingUrl?: string | null
  existingLoading?: boolean
  existingError?: string | null
  label: string
  maxBytes?: number
}) {
  const { message } = App.useApp()
  const fileList = (Form.useWatch(props.name) as UploadFile[] | undefined) ?? []
  return (
    <div className={styles.fotoSlot}>
      {props.existingUrl ? (
        <div className={styles.fotoPreviewCard}>
          <img src={props.existingUrl} alt={`Foto ${props.label} tersimpan`} />
          <p className={styles.fotoPreviewCaption}>Foto tersimpan — unggah baru untuk mengganti</p>
        </div>
      ) : props.existingLoading ? (
        <p className={styles.fotoExisting}>Memuat foto {props.label}…</p>
      ) : props.existingError ? (
        <p className={styles.fotoExisting}>{props.existingError}</p>
      ) : null}
      <Form.Item
        name={props.name}
        valuePropName="fileList"
        getValueFromEvent={(e) => (Array.isArray(e) ? e : e?.fileList)}
        style={{ marginBottom: 8 }}
      >
        <Upload
          listType="picture-card"
          beforeUpload={(file) => {
            if (props.maxBytes && file.size > props.maxBytes) {
              message.error('Foto lokasi maksimal 250 KB.')
              return Upload.LIST_IGNORE
            }
            return false
          }}
          maxCount={1}
          accept=".jpg,.jpeg,.png,image/jpeg,image/png"
          multiple={false}
        >
          {fileList.length >= 1 ? null : (
            <div>
              <PlusOutlined />
              <div style={{ marginTop: 8 }}>Upload</div>
            </div>
          )}
        </Upload>
      </Form.Item>
    </div>
  )
}

const LOKASI_MAX_BYTES = 250 * 1024

function formatKoordinat(lat?: number | null, lng?: number | null) {
  if (lat == null || lng == null) return undefined
  return `${lat}, ${lng}`
}

function parseKoordinat(raw: unknown, slot: 'ktp' | 'dom' | 'kantor') {
  const text = String(raw ?? '').trim()
  const latKey = slot === 'ktp' ? 'ktpLat' : slot === 'dom' ? 'domLat' : 'kantorLat'
  const lngKey = slot === 'ktp' ? 'ktpLng' : slot === 'dom' ? 'domLng' : 'kantorLng'
  if (!text) return { [latKey]: null, [lngKey]: null }
  const parts = text.split(',').map((part) => part.trim())
  const lat = Number(parts[0])
  const lng = Number(parts[1])
  if (parts.length !== 2 || !Number.isFinite(lat) || !Number.isFinite(lng)) {
    throw new Error(
      'Koordinat harus berformat latitude, longitude. Contoh: -6.200000, 106.816666',
    )
  }
  return { [latKey]: lat, [lngKey]: lng }
}

export function NasabahPage() {
  const { message, modal } = App.useApp()
  const [rows, setRows] = useState<DebiturListItem[]>([])
  const [loading, setLoading] = useState(false)
  const [mode, setMode] = useState<'list' | 'create' | 'edit'>('list')
  const [editingId, setEditingId] = useState<number | null>(null)
  const [editingCif, setEditingCif] = useState<string | null>(null)
  const [editingStatus, setEditingStatus] = useState<string | null>(null)
  const [fotoHint, setFotoHint] = useState<{
    nasabah?: string
    ktp?: string
    npwp?: string
    'lokasi-ktp'?: string
    'lokasi-dom'?: string
    'lokasi-kantor'?: string
  }>({})
  const [existingFotoPreview, setExistingFotoPreview] = useState<
    Partial<Record<DebiturFotoJenis, { url: string | null; loading: boolean; error: string | null }>>
  >({})
  const [step, setStep] = useState(0)
  const [saving, setSaving] = useState(false)
  const [listQ, setListQ] = useState('')
  const [pengkinianMenunggu, setPengkinianMenunggu] = useState(false)
  const [otorOpen, setOtorOpen] = useState(false)
  const [kandidat, setKandidat] = useState<OtorisasiKandidat[]>([])
  const [form] = Form.useForm<FormValues>()
  const [otorForm] = Form.useForm<{ assigneeUserId?: number; password?: string }>()

  const [provinsi, setProvinsi] = useState<Wilayah[]>([])
  const [provinsiLoading, setProvinsiLoading] = useState(true)
  const [ktpKab, setKtpKab] = useState<Wilayah[]>([])
  const [ktpKec, setKtpKec] = useState<Wilayah[]>([])
  const [ktpKel, setKtpKel] = useState<Wilayah[]>([])
  const [domKab, setDomKab] = useState<Wilayah[]>([])
  const [domKec, setDomKec] = useState<Wilayah[]>([])
  const [domKel, setDomKel] = useState<Wilayah[]>([])
  const [ktpKabLoading, setKtpKabLoading] = useState(false)
  const [ktpKecLoading, setKtpKecLoading] = useState(false)
  const [ktpKelLoading, setKtpKelLoading] = useState(false)
  const [domKabLoading, setDomKabLoading] = useState(false)
  const [domKecLoading, setDomKecLoading] = useState(false)
  const [domKelLoading, setDomKelLoading] = useState(false)

  const [nikStatus, setNikStatus] = useState<NikStatus>('idle')
  const [nikMessage, setNikMessage] = useState('')
  const nikTimer = useRef<ReturnType<typeof setTimeout> | null>(null)

  const penghasilan = Form.useWatch(
    ['penghasilanPokok', 'tunjanganTetap', 'tunjanganTidakTetap', 'penghasilanLainnya'],
    form,
  )
  const pengeluaran = Form.useWatch(
    ['biayaRumahTangga', 'cicilanKreditLain', 'biayaPendidikan', 'biayaLainnya'],
    form,
  )
  const domisiliBerbeda = Form.useWatch('domisiliBerbedaKtp', form)
  const watchedNik = Form.useWatch('nik', form)
  const watchedNama = Form.useWatch('namaLengkap', form)
  const watchedHp = Form.useWatch('nomorHandphone', form)
  const watchedKk = Form.useWatch('nomorKk', form)
  const ktpProvinsiId = Form.useWatch('ktpProvinsiId', form) as number | undefined
  const ktpKabkotaId = Form.useWatch('ktpKabkotaId', form) as number | undefined
  const ktpKecamatanId = Form.useWatch('ktpKecamatanId', form) as number | undefined
  const domProvinsiId = Form.useWatch('domProvinsiId', form) as number | undefined
  const domKabkotaId = Form.useWatch('domKabkotaId', form) as number | undefined
  const domKecamatanId = Form.useWatch('domKecamatanId', form) as number | undefined

  const totalPenghasilan = useMemo(() => {
    const vals = [
      form.getFieldValue('penghasilanPokok'),
      form.getFieldValue('tunjanganTetap'),
      form.getFieldValue('tunjanganTidakTetap'),
      form.getFieldValue('penghasilanLainnya'),
    ]
    void penghasilan
    return vals.reduce((a: number, b) => a + (typeof b === 'number' ? b : 0), 0)
  }, [form, penghasilan])

  const totalPengeluaran = useMemo(() => {
    const vals = [
      form.getFieldValue('biayaRumahTangga'),
      form.getFieldValue('cicilanKreditLain'),
      form.getFieldValue('biayaPendidikan'),
      form.getFieldValue('biayaLainnya'),
    ]
    void pengeluaran
    return vals.reduce((a: number, b) => a + (typeof b === 'number' ? b : 0), 0)
  }, [form, pengeluaran])

  const filteredRows = useMemo(() => {
    const q = listQ.trim().toLowerCase()
    if (!q) return rows
    return rows.filter(
      (r) =>
        r.cif.toLowerCase().includes(q) ||
        r.nik.toLowerCase().includes(q) ||
        r.namaLengkap.toLowerCase().includes(q) ||
        (r.nomorHandphone ?? '').toLowerCase().includes(q),
    )
  }, [rows, listQ])

  const loadList = async () => {
    setLoading(true)
    try {
      setRows(await listDebitur())
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat debitur')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void loadList()
    setProvinsiLoading(true)
    void listWilayah({ level: 1 })
      .then(setProvinsi)
      .catch(() => setProvinsi([]))
      .finally(() => setProvinsiLoading(false))
  }, [])

  useEffect(() => {
    if (nikTimer.current) clearTimeout(nikTimer.current)
    const nik = String(watchedNik ?? '').trim()
    if (!nik) {
      setNikStatus('idle')
      setNikMessage('')
      return
    }
    if (!/^\d{16}$/.test(nik)) {
      setNikStatus('error')
      setNikMessage('NIK harus 16 digit angka')
      return
    }
    setNikStatus('checking')
    setNikMessage('Memeriksa ketersediaan NIK…')
    nikTimer.current = setTimeout(() => {
      void checkNik(nik, editingId)
        .then((res) => {
          setNikStatus(res.available ? 'ok' : 'error')
          setNikMessage(res.message)
        })
        .catch((err) => {
          setNikStatus('error')
          setNikMessage(err instanceof Error ? err.message : 'Gagal cek NIK')
        })
    }, 450)
    return () => {
      if (nikTimer.current) clearTimeout(nikTimer.current)
    }
  }, [watchedNik, editingId])

  const backToList = () => {
    setMode('list')
    setEditingId(null)
    setEditingCif(null)
    setEditingStatus(null)
    setFotoHint({})
    setExistingFotoPreview({})
    setNikStatus('idle')
    setNikMessage('')
    setPengkinianMenunggu(false)
    setOtorOpen(false)
  }

  const openCreate = () => {
    form.resetFields()
    form.setFieldsValue({
      kewarganegaraan: 'WNI',
      domisiliBerbedaKtp: false,
      aktif: true,
      kontakDarurat: [{ nama: '', hubungan: '', nomorHp: '' }],
    })
    setEditingId(null)
    setEditingCif(null)
    setEditingStatus(null)
    setFotoHint({})
    setExistingFotoPreview({})
    setKtpKab([])
    setKtpKec([])
    setKtpKel([])
    setDomKab([])
    setDomKec([])
    setDomKel([])
    setStep(0)
    setNikStatus('idle')
    setNikMessage('')
    setPengkinianMenunggu(false)
    setOtorOpen(false)
    setMode('create')
  }

  useEffect(() => {
    if (mode !== 'edit' || editingId == null) {
      setExistingFotoPreview((prev) => {
        for (const slot of Object.values(prev)) {
          if (slot?.url) URL.revokeObjectURL(slot.url)
        }
        return {}
      })
      return
    }

    const slots: DebiturFotoJenis[] = [
      'nasabah',
      'ktp',
      'npwp',
      'lokasi-ktp',
      'lokasi-dom',
      'lokasi-kantor',
    ]
    const active = slots.filter((jenis) => Boolean(fotoHint[jenis]))
    if (active.length === 0) {
      setExistingFotoPreview({})
      return
    }

    let cancelled = false
    const createdUrls: string[] = []
    setExistingFotoPreview(
      Object.fromEntries(
        active.map((jenis) => [jenis, { url: null, loading: true, error: null }]),
      ),
    )

    void (async () => {
      await Promise.all(
        active.map(async (jenis) => {
          try {
            const blob = await fetchDebiturFotoBlob(editingId, jenis)
            if (cancelled) return
            const url = URL.createObjectURL(blob)
            if (cancelled) {
              URL.revokeObjectURL(url)
              return
            }
            createdUrls.push(url)
            setExistingFotoPreview((prev) => ({
              ...prev,
              [jenis]: { url, loading: false, error: null },
            }))
          } catch (err) {
            if (cancelled) return
            setExistingFotoPreview((prev) => ({
              ...prev,
              [jenis]: {
                url: null,
                loading: false,
                error: err instanceof Error ? err.message : 'Gagal memuat foto',
              },
            }))
          }
        }),
      )
    })()

    return () => {
      cancelled = true
      for (const u of createdUrls) URL.revokeObjectURL(u)
    }
  }, [
    mode,
    editingId,
    fotoHint.nasabah,
    fotoHint.ktp,
    fotoHint.npwp,
    fotoHint['lokasi-ktp'],
    fotoHint['lokasi-dom'],
    fotoHint['lokasi-kantor'],
  ])

  const fillFormFromDetail = async (detail: Debitur) => {
    if (detail.ktpProvinsiId) {
      setKtpKab(await listWilayah({ parentId: detail.ktpProvinsiId }).catch(() => []))
    } else setKtpKab([])
    if (detail.ktpKabkotaId) {
      setKtpKec(await listWilayah({ parentId: detail.ktpKabkotaId }).catch(() => []))
    } else setKtpKec([])
    if (detail.ktpKecamatanId) {
      setKtpKel(await listWilayah({ parentId: detail.ktpKecamatanId }).catch(() => []))
    } else setKtpKel([])
    if (detail.domProvinsiId) {
      setDomKab(await listWilayah({ parentId: detail.domProvinsiId }).catch(() => []))
    } else setDomKab([])
    if (detail.domKabkotaId) {
      setDomKec(await listWilayah({ parentId: detail.domKabkotaId }).catch(() => []))
    } else setDomKec([])
    if (detail.domKecamatanId) {
      setDomKel(await listWilayah({ parentId: detail.domKecamatanId }).catch(() => []))
    } else setDomKel([])

    form.setFieldsValue({
      nik: detail.nik,
      nomorKk: detail.nomorKk ?? undefined,
      namaLengkap: detail.namaLengkap?.startsWith('Draft — ') ? undefined : detail.namaLengkap,
      namaPanggilan: detail.namaPanggilan ?? undefined,
      tempatLahir: detail.tempatLahir ?? undefined,
      tanggalLahir: detail.tanggalLahir ? dayjs(detail.tanggalLahir) : undefined,
      jenisKelamin: detail.jenisKelamin ?? undefined,
      statusPerkawinan: detail.statusPerkawinan ?? undefined,
      kewarganegaraan: detail.kewarganegaraan ?? 'WNI',
      namaGadisIbuKandung: detail.namaGadisIbuKandung ?? undefined,
      agama: detail.agama ?? undefined,
      pendidikanTerakhir: detail.pendidikanTerakhir ?? undefined,
      npwpPribadi: detail.npwpPribadi ?? undefined,
      email: detail.email ?? undefined,
      nomorHandphone: detail.nomorHandphone ?? undefined,
      ktpProvinsiId: detail.ktpProvinsiId ?? undefined,
      ktpKabkotaId: detail.ktpKabkotaId ?? undefined,
      ktpKecamatanId: detail.ktpKecamatanId ?? undefined,
      ktpKelurahanId: detail.ktpKelurahanId ?? undefined,
      ktpKodePos: detail.ktpKodePos ?? undefined,
      ktpRt: detail.ktpRt ?? undefined,
      ktpRw: detail.ktpRw ?? undefined,
      ktpAlamatLengkap: detail.ktpAlamatLengkap ?? undefined,
      ktpKoordinat: formatKoordinat(detail.ktpLat, detail.ktpLng),
      domisiliBerbedaKtp: detail.domisiliBerbedaKtp ?? false,
      domProvinsiId: detail.domProvinsiId ?? undefined,
      domKabkotaId: detail.domKabkotaId ?? undefined,
      domKecamatanId: detail.domKecamatanId ?? undefined,
      domKelurahanId: detail.domKelurahanId ?? undefined,
      domKodePos: detail.domKodePos ?? undefined,
      domRt: detail.domRt ?? undefined,
      domRw: detail.domRw ?? undefined,
      domAlamatLengkap: detail.domAlamatLengkap ?? undefined,
      domKoordinat: formatKoordinat(detail.domLat, detail.domLng),
      statusKepemilikanRumah: detail.statusKepemilikanRumah ?? undefined,
      lamaTinggalTahun: detail.lamaTinggalTahun ?? undefined,
      lamaTinggalBulan: detail.lamaTinggalBulan ?? undefined,
      teleponRumah: detail.teleponRumah ?? undefined,
      statusPekerjaan: detail.statusPekerjaan ?? undefined,
      namaPerusahaan: detail.namaPerusahaan ?? undefined,
      bidangUsaha: detail.bidangUsaha ?? undefined,
      jabatan: detail.jabatan ?? undefined,
      tanggalMasukKerja: detail.tanggalMasukKerja ? dayjs(detail.tanggalMasukKerja) : undefined,
      statusKepegawaian: detail.statusKepegawaian ?? undefined,
      teleponKantor: detail.teleponKantor ?? undefined,
      npwpPerusahaan: detail.npwpPerusahaan ?? undefined,
      alamatKantor: detail.alamatKantor ?? undefined,
      kantorKoordinat: formatKoordinat(detail.kantorLat, detail.kantorLng),
      penghasilanPokok: detail.penghasilanPokok ?? undefined,
      tunjanganTetap: detail.tunjanganTetap ?? undefined,
      tunjanganTidakTetap: detail.tunjanganTidakTetap ?? undefined,
      penghasilanLainnya: detail.penghasilanLainnya ?? undefined,
      biayaRumahTangga: detail.biayaRumahTangga ?? undefined,
      cicilanKreditLain: detail.cicilanKreditLain ?? undefined,
      biayaPendidikan: detail.biayaPendidikan ?? undefined,
      biayaLainnya: detail.biayaLainnya ?? undefined,
      aktif: detail.aktif,
      kontakDarurat:
        detail.kontakDarurat && detail.kontakDarurat.length > 0
          ? detail.kontakDarurat
          : [{ nama: '', hubungan: '', nomorHp: '' }],
      fotoNasabah: [],
      fotoKtp: [],
      fotoNpwp: [],
      fotoLokasiKtp: [],
      fotoLokasiDom: [],
      fotoLokasiKantor: [],
    })
    setFotoHint({
      nasabah: detail.fotoNasabahPath ?? undefined,
      ktp: detail.fotoKtpPath ?? undefined,
      npwp: detail.fotoNpwpPath ?? undefined,
      'lokasi-ktp': detail.fotoLokasiKtpPath ?? undefined,
      'lokasi-dom': detail.fotoLokasiDomPath ?? undefined,
      'lokasi-kantor': detail.fotoLokasiKantorPath ?? undefined,
    })
  }

  const openEdit = async (row: DebiturListItem) => {
    setLoading(true)
    try {
      const detail = await getDebitur(row.id)
      setEditingId(detail.id)
      setEditingCif(detail.cif)
      setEditingStatus(detail.status)
      setPengkinianMenunggu(Boolean(detail.pengkinianMenunggu))
      await fillFormFromDetail(detail)
      setStep(0)
      setMode('edit')
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat detail')
    } finally {
      setLoading(false)
    }
  }

  const confirmSetAktif = (row: DebiturListItem, aktif: boolean) => {
    const label = aktif ? 'aktifkan kembali' : 'nonaktifkan'
    modal.confirm({
      title: `${aktif ? 'Aktifkan' : 'Nonaktifkan'} debitur?`,
      content: `CIF ${row.cif} — ${row.namaLengkap} akan di${label}. Data tetap tersimpan.`,
      okText: aktif ? 'Aktifkan' : 'Nonaktifkan',
      cancelText: 'Batal',
      okButtonProps: aktif ? undefined : { danger: true },
      onOk: async () => {
        try {
          const result = await setDebiturAktif(row.id, aktif)
          message.success(result.message)
          await loadList()
        } catch (err) {
          message.error(err instanceof Error ? err.message : 'Gagal mengubah status')
          throw err
        }
      },
    })
  }

  const loadChildren = async (
    parentId: number | undefined,
    setter: (rows: Wilayah[]) => void,
    setLoading?: (v: boolean) => void,
  ) => {
    if (parentId == null) {
      setter([])
      setLoading?.(false)
      return
    }
    setLoading?.(true)
    try {
      setter(await listWilayah({ parentId }))
    } catch {
      setter([])
    } finally {
      setLoading?.(false)
    }
  }

  const applyKelurahanKodePos = (
    kelurahanId: number | undefined,
    options: Wilayah[],
    field: 'ktpKodePos' | 'domKodePos',
  ) => {
    if (kelurahanId == null) {
      form.setFieldsValue({ [field]: undefined })
      return
    }
    const found = options.find((w) => w.id === kelurahanId)
    // Isi otomatis bila ada; kosongkan bila kelurahan tanpa kode pos (user tetap bisa isi manual).
    form.setFieldsValue({ [field]: found?.kodePos ?? undefined })
  }

  const buildPayload = (values: FormValues): CreateDebiturPayload => {
    const kontakRaw = (values.kontakDarurat as Array<Record<string, string>> | undefined) ?? []
    const kontakDarurat = kontakRaw
      .filter((k) => k?.nama?.trim())
      .map((k) => ({
        nama: k.nama.trim(),
        hubungan: k.hubungan?.trim() || null,
        nomorHp: k.nomorHp?.trim() || null,
      }))

    return {
      nik: String(values.nik ?? '').trim(),
      nomorKk: (values.nomorKk as string)?.trim() || null,
      namaLengkap: String(values.namaLengkap ?? '').trim(),
      namaPanggilan: (values.namaPanggilan as string)?.trim() || null,
      tempatLahir: (values.tempatLahir as string)?.trim() || null,
      tanggalLahir: toIsoDate(values.tanggalLahir),
      jenisKelamin: (values.jenisKelamin as string) || null,
      statusPerkawinan: (values.statusPerkawinan as string) || null,
      kewarganegaraan: (values.kewarganegaraan as string) || null,
      namaGadisIbuKandung: (values.namaGadisIbuKandung as string)?.trim() || null,
      agama: (values.agama as string) || null,
      pendidikanTerakhir: (values.pendidikanTerakhir as string) || null,
      npwpPribadi: (values.npwpPribadi as string)?.trim() || null,
      email: (values.email as string)?.trim() || null,
      nomorHandphone: (values.nomorHandphone as string)?.trim() || null,
      ktpProvinsiId: (values.ktpProvinsiId as number) ?? null,
      ktpKabkotaId: (values.ktpKabkotaId as number) ?? null,
      ktpKecamatanId: (values.ktpKecamatanId as number) ?? null,
      ktpKelurahanId: (values.ktpKelurahanId as number) ?? null,
      ktpKodePos: (values.ktpKodePos as string)?.trim() || null,
      ktpRt: (values.ktpRt as string)?.trim() || null,
      ktpRw: (values.ktpRw as string)?.trim() || null,
      ktpAlamatLengkap: (values.ktpAlamatLengkap as string)?.trim() || null,
      ...parseKoordinat(values.ktpKoordinat, 'ktp'),
      domisiliBerbedaKtp: Boolean(values.domisiliBerbedaKtp),
      domProvinsiId: (values.domProvinsiId as number) ?? null,
      domKabkotaId: (values.domKabkotaId as number) ?? null,
      domKecamatanId: (values.domKecamatanId as number) ?? null,
      domKelurahanId: (values.domKelurahanId as number) ?? null,
      domKodePos: (values.domKodePos as string)?.trim() || null,
      domRt: (values.domRt as string)?.trim() || null,
      domRw: (values.domRw as string)?.trim() || null,
      domAlamatLengkap: (values.domAlamatLengkap as string)?.trim() || null,
      ...parseKoordinat(values.domKoordinat, 'dom'),
      statusKepemilikanRumah: (values.statusKepemilikanRumah as string) || null,
      lamaTinggalTahun: (values.lamaTinggalTahun as number) ?? null,
      lamaTinggalBulan: (values.lamaTinggalBulan as number) ?? null,
      teleponRumah: (values.teleponRumah as string)?.trim() || null,
      statusPekerjaan: (values.statusPekerjaan as string) || null,
      namaPerusahaan: (values.namaPerusahaan as string)?.trim() || null,
      bidangUsaha: (values.bidangUsaha as string)?.trim() || null,
      jabatan: (values.jabatan as string) || null,
      tanggalMasukKerja: toIsoDate(values.tanggalMasukKerja),
      statusKepegawaian: (values.statusKepegawaian as string) || null,
      teleponKantor: (values.teleponKantor as string)?.trim() || null,
      npwpPerusahaan: (values.npwpPerusahaan as string)?.trim() || null,
      alamatKantor: (values.alamatKantor as string)?.trim() || null,
      ...parseKoordinat(values.kantorKoordinat, 'kantor'),
      penghasilanPokok: (values.penghasilanPokok as number) ?? null,
      tunjanganTetap: (values.tunjanganTetap as number) ?? null,
      tunjanganTidakTetap: (values.tunjanganTidakTetap as number) ?? null,
      penghasilanLainnya: (values.penghasilanLainnya as number) ?? null,
      biayaRumahTangga: (values.biayaRumahTangga as number) ?? null,
      cicilanKreditLain: (values.cicilanKreditLain as number) ?? null,
      biayaPendidikan: (values.biayaPendidikan as number) ?? null,
      biayaLainnya: (values.biayaLainnya as number) ?? null,
      kontakDarurat,
    }
  }

  const persist = async (opts: {
    asDraft: boolean
    goNext?: boolean
    leaveToList?: boolean
    otor?: { assigneeUserId: number; jalur: 'REMOTE' | 'MEJA'; password?: string }
  }) => {
    if (pengkinianMenunggu) {
      message.warning('Perubahan nasabah ini masih menunggu otorisasi.')
      return
    }
    const nik = String(form.getFieldValue('nik') ?? '').trim()
    if (!nik) {
      message.warning('NIK wajib diisi untuk menyimpan.')
      setStep(0)
      return
    }
    if (nikStatus === 'error') {
      message.error(nikMessage || 'NIK tidak valid / sudah terdaftar.')
      setStep(0)
      return
    }
    if (!opts.asDraft) {
      const nama = String(form.getFieldValue('namaLengkap') ?? '').trim()
      if (!nama) {
        message.warning('Nama lengkap wajib diisi untuk menyimpan final.')
        setStep(0)
        return
      }
    }

    try {
      setSaving(true)
      const values = form.getFieldsValue(true) as FormValues
      const base = buildPayload(values)
      const fotoNasabah = fileFromList(values.fotoNasabah as UploadFile[] | undefined)
      const fotoKtp = fileFromList(values.fotoKtp as UploadFile[] | undefined)
      const fotoNpwp = fileFromList(values.fotoNpwp as UploadFile[] | undefined)
      const fotoLokasiKtp = fileFromList(values.fotoLokasiKtp as UploadFile[] | undefined)
      const fotoLokasiDom = fileFromList(values.fotoLokasiDom as UploadFile[] | undefined)
      const fotoLokasiKantor = fileFromList(values.fotoLokasiKantor as UploadFile[] | undefined)

      let result: { message: string; debitur: Debitur }
      if (editingId != null || mode === 'edit') {
        const id = editingId
        if (id == null) throw new Error('ID debitur tidak ditemukan')
        result = await updateDebitur(id, {
          data: {
            ...base,
            aktif: values.aktif !== false,
            ...(opts.otor
              ? {
                  pengkinianAssigneeUserId: opts.otor.assigneeUserId,
                  pengkinianJalur: opts.otor.jalur,
                  pengkinianPassword: opts.otor.password ?? null,
                }
              : {}),
          },
          fotoNasabah,
          fotoKtp,
          fotoNpwp,
          fotoLokasiKtp,
          fotoLokasiDom,
          fotoLokasiKantor,
          asDraft: opts.asDraft,
        })
      } else {
        result = await createDebitur({
          data: base,
          fotoNasabah,
          fotoKtp,
          fotoNpwp,
          fotoLokasiKtp,
          fotoLokasiDom,
          fotoLokasiKantor,
          asDraft: opts.asDraft,
        })
        setEditingId(result.debitur.id)
        setEditingCif(result.debitur.cif)
        setMode('edit')
      }
      setEditingStatus(result.debitur.status)
      setOtorOpen(false)

      if (result.message === 'Tidak ada perubahan data.') {
        message.info(result.message)
        return
      }
      if (result.debitur.pengkinianMenunggu) {
        await fillFormFromDetail(result.debitur)
        setPengkinianMenunggu(true)
        message.success(result.message)
        return
      }

      if (opts.leaveToList) {
        backToList()
        await loadList()
        // Toast setelah kembali ke list agar tidak hilang saat unmount form
        message.success(result.message)
        return
      }
      if (opts.goNext && step < 3) {
        message.success(result.message)
        setStep((s) => s + 1)
        return
      }
      if (!opts.asDraft && !opts.goNext) {
        backToList()
        await loadList()
        message.success(result.message)
        return
      }
      message.success(result.message)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan nasabah')
    } finally {
      setSaving(false)
    }
  }

  const openOtorPengkinian = async () => {
    if (pengkinianMenunggu) {
      message.warning('Perubahan nasabah ini masih menunggu otorisasi.')
      return
    }
    const nik = String(form.getFieldValue('nik') ?? '').trim()
    if (!nik) {
      message.warning('NIK wajib diisi untuk menyimpan.')
      setStep(0)
      return
    }
    if (nikStatus === 'error') {
      message.error(nikMessage || 'NIK tidak valid / sudah terdaftar.')
      setStep(0)
      return
    }
    const nama = String(form.getFieldValue('namaLengkap') ?? '').trim()
    if (!nama) {
      message.warning('Nama lengkap wajib diisi untuk menyimpan final.')
      setStep(0)
      return
    }
    try {
      setSaving(true)
      const list = await listKandidat('PENGKINIAN_DATA')
      setKandidat(list)
      if (!list.length) {
        modal.warning({
          title: 'Belum ada petugas otorisasi',
          content:
            'Tidak ada user ber-HAK Pengkinian Data selain Anda. Atur di Setting → Hak Otorisasi, lalu coba lagi.',
          okText: 'Mengerti',
        })
        return
      }
      otorForm.resetFields()
      setOtorOpen(true)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat petugas otorisasi')
    } finally {
      setSaving(false)
    }
  }

  const submitPengkinian = async (jalur: 'REMOTE' | 'MEJA') => {
    try {
      const fields = jalur === 'MEJA' ? (['assigneeUserId', 'password'] as const) : (['assigneeUserId'] as const)
      const v = await otorForm.validateFields([...fields])
      await persist({
        asDraft: false,
        otor: {
          assigneeUserId: v.assigneeUserId!,
          jalur,
          password: v.password,
        },
      })
    } catch (err) {
      if (isFormValidateError(err)) {
        message.warning(
          jalur === 'MEJA'
            ? 'Lengkapi petugas otorisasi dan password login.'
            : 'Pilih petugas otorisasi terlebih dahulu.',
        )
      }
    }
  }

  const onSimpanDraft = () => void persist({ asDraft: true, leaveToList: true })
  const onSimpanLanjutkan = () => {
    if (editingStatus === 'COMPLETE') {
      if (step < 3) {
        setStep((s) => s + 1)
        return
      }
      void openOtorPengkinian()
      return
    }
    if (step < 3) {
      void persist({ asDraft: true, goNext: true })
    } else {
      void persist({ asDraft: false })
    }
  }

  const columns: ColumnsType<DebiturListItem> = [
    { title: 'CIF', dataIndex: 'cif', width: 90 },
    { title: 'NIK', dataIndex: 'nik', width: 160 },
    { title: 'Nama Lengkap', dataIndex: 'namaLengkap' },
    { title: 'HP', dataIndex: 'nomorHandphone', width: 140 },
    {
      title: 'Status',
      key: 'status',
      width: 120,
      render: (_, row) =>
        row.status === 'DRAFT' ? (
          <Tag color="gold">Draft</Tag>
        ) : row.aktif ? (
          <Tag color="green">Aktif</Tag>
        ) : (
          <Tag>Nonaktif</Tag>
        ),
    },
    {
      title: 'Aksi',
      key: 'aksi',
      width: 220,
      render: (_, row) => (
        <Space size="small">
          <Button type="link" onClick={() => void openEdit(row)}>
            {row.status === 'DRAFT' ? 'Lanjutkan' : 'Edit'}
          </Button>
          {row.status !== 'DRAFT' &&
            (row.aktif ? (
              <Button type="link" danger onClick={() => confirmSetAktif(row, false)}>
                Nonaktif
              </Button>
            ) : (
              <Button type="link" onClick={() => confirmSetAktif(row, true)}>
                Aktifkan
              </Button>
            ))}
        </Space>
      ),
    },
  ]

  if (mode === 'create' || mode === 'edit') {
    const pageTitle =
      mode === 'edit'
        ? editingStatus === 'DRAFT'
          ? `Lanjutkan Draft — CIF ${editingCif ?? ''}`
          : `Edit Nasabah — CIF ${editingCif ?? ''}`
        : 'Input Data Nasabah'

    return (
      <SettingPageLayout
        crumbs={[
          { label: 'Dashboard', to: '/' },
          // Parent menu: dulu "Proses Pinjam" → "Admin Kredit"
          { label: 'Admin Kredit' },
          { label: 'Nasabah', to: '/proses/nasabah' },
          { label: mode === 'edit' ? 'Edit' : 'Input Data Nasabah' },
        ]}
        title={pageTitle}
        description="Lengkapi data identitas, alamat, kontak, dan pekerjaan nasabah (perorangan)."
        icon={<UserAddOutlined />}
        showDate
      >
        <div className={styles.wizardBody}>
          <div className={styles.stepsWrap}>
            <Steps current={step} onChange={setStep} items={STEP_ITEMS} />
          </div>

          {pengkinianMenunggu ? (
            <Alert
              type="warning"
              showIcon
              style={{ marginBottom: 16 }}
              message="Perubahan nasabah menunggu otorisasi."
              description="Data yang tampil adalah data tersimpan. Form dikunci sampai permintaan disetujui, ditolak, direvisi, atau dicabut."
            />
          ) : null}

          <Form form={form} layout="vertical" requiredMark="optional" disabled={pengkinianMenunggu}>
            <div style={{ display: step === 0 ? 'block' : 'none' }}>
              <div className={styles.grid3}>
                <section className={styles.card}>
                  <h3 className={styles.cardTitle}>Identitas Nasabah</h3>
                  <div className={styles.jenisBadge}>Jenis Nasabah: Perorangan</div>
                  {mode === 'edit' && (
                    <Row gutter={12}>
                      <Col span={12}>
                        <Form.Item label="CIF">
                          <Input value={editingCif ?? ''} disabled />
                        </Form.Item>
                      </Col>
                      <Col span={12}>
                        <Form.Item name="aktif" label="Status Aktif" valuePropName="checked">
                          <Switch checkedChildren="Aktif" unCheckedChildren="Nonaktif" />
                        </Form.Item>
                      </Col>
                    </Row>
                  )}
                  <Form.Item
                    name="nik"
                    label={
                      <span>
                        NIK <OkMark show={nikStatus === 'ok'} />
                      </span>
                    }
                    rules={[{ required: true, message: 'NIK wajib diisi' }]}
                    help={nikMessage || undefined}
                    validateStatus={
                      nikStatus === 'ok'
                        ? 'success'
                        : nikStatus === 'error'
                          ? 'error'
                          : nikStatus === 'checking'
                            ? 'validating'
                            : undefined
                    }
                  >
                    <Input maxLength={16} placeholder="16 digit NIK" inputMode="numeric" />
                  </Form.Item>
                  <Form.Item
                    name="nomorKk"
                    label={
                      <span>
                        Nomor KK <OkMark show={String(watchedKk ?? '').trim().length === 16} />
                      </span>
                    }
                  >
                    <Input maxLength={16} placeholder="16 digit Nomor KK" />
                  </Form.Item>
                  <Form.Item
                    name="namaLengkap"
                    label={
                      <span>
                        Nama Lengkap <OkMark show={String(watchedNama ?? '').trim().length > 2} />
                      </span>
                    }
                    rules={[{ required: true, message: 'Nama lengkap wajib diisi' }]}
                  >
                    <Input maxLength={255} placeholder="Sesuai KTP" />
                  </Form.Item>
                  <Form.Item name="namaPanggilan" label="Nama Panggilan">
                    <Input maxLength={128} />
                  </Form.Item>
                  <Row gutter={12}>
                    <Col span={12}>
                      <Form.Item name="tempatLahir" label="Tempat Lahir">
                        <Input maxLength={128} />
                      </Form.Item>
                    </Col>
                    <Col span={12}>
                      <Form.Item name="tanggalLahir" label="Tanggal Lahir">
                        <DatePicker style={{ width: '100%' }} format="DD/MM/YYYY" />
                      </Form.Item>
                    </Col>
                  </Row>
                  <Row gutter={12}>
                    <Col span={12}>
                      <Form.Item name="jenisKelamin" label="Jenis Kelamin">
                        <Select allowClear options={JENIS_KELAMIN} placeholder="Pilih" />
                      </Form.Item>
                    </Col>
                    <Col span={12}>
                      <Form.Item name="statusPerkawinan" label="Status Perkawinan">
                        <Select allowClear options={STATUS_KAWIN} placeholder="Pilih" />
                      </Form.Item>
                    </Col>
                  </Row>
                  <Form.Item name="kewarganegaraan" label="Kewarganegaraan">
                    <Select
                      options={[
                        { value: 'WNI', label: 'WNI' },
                        { value: 'WNA', label: 'WNA' },
                      ]}
                    />
                  </Form.Item>
                  <Form.Item name="namaGadisIbuKandung" label="Nama Gadis Ibu Kandung">
                    <Input maxLength={255} />
                  </Form.Item>
                  <Row gutter={12}>
                    <Col span={12}>
                      <Form.Item name="agama" label="Agama">
                        <Select allowClear options={AGAMA} />
                      </Form.Item>
                    </Col>
                    <Col span={12}>
                      <Form.Item name="pendidikanTerakhir" label="Pendidikan Terakhir">
                        <Select allowClear options={PENDIDIKAN} />
                      </Form.Item>
                    </Col>
                  </Row>
                  <Form.Item name="npwpPribadi" label="NPWP Pribadi">
                    <Input maxLength={20} />
                  </Form.Item>
                  <Form.Item name="email" label="Email">
                    <Input maxLength={255} placeholder="nama@email.com" />
                  </Form.Item>
                  <Form.Item
                    name="nomorHandphone"
                    label={
                      <span>
                        Nomor Handphone{' '}
                        <OkMark show={String(watchedHp ?? '').trim().length >= 10} />
                      </span>
                    }
                  >
                    <Input maxLength={32} placeholder="08xxxxxxxxxx" />
                  </Form.Item>
                </section>

                <section className={styles.card}>
                  <h3 className={styles.cardTitle}>Alamat KTP</h3>
                  <WilayahSelect
                    name="ktpProvinsiId"
                    label="Provinsi"
                    options={provinsi}
                    loading={provinsiLoading}
                    placeholder="Cari / pilih provinsi"
                    onChange={(id) => {
                      form.setFieldsValue({
                        ktpKabkotaId: undefined,
                        ktpKecamatanId: undefined,
                        ktpKelurahanId: undefined,
                        ktpKodePos: undefined,
                      })
                      setKtpKec([])
                      setKtpKel([])
                      void loadChildren(id, setKtpKab, setKtpKabLoading)
                    }}
                  />
                  <WilayahSelect
                    name="ktpKabkotaId"
                    label="Kabupaten / Kota"
                    options={ktpKab}
                    disabled={ktpProvinsiId == null}
                    loading={ktpKabLoading}
                    waitParentHint="Pilih provinsi terlebih dahulu"
                    placeholder="Cari / pilih kab/kota"
                    onChange={(id) => {
                      form.setFieldsValue({
                        ktpKecamatanId: undefined,
                        ktpKelurahanId: undefined,
                        ktpKodePos: undefined,
                      })
                      setKtpKel([])
                      void loadChildren(id, setKtpKec, setKtpKecLoading)
                    }}
                  />
                  <WilayahSelect
                    name="ktpKecamatanId"
                    label="Kecamatan"
                    options={ktpKec}
                    disabled={ktpKabkotaId == null}
                    loading={ktpKecLoading}
                    waitParentHint="Pilih kab/kota terlebih dahulu"
                    placeholder="Cari / pilih kecamatan"
                    onChange={(id) => {
                      form.setFieldsValue({ ktpKelurahanId: undefined, ktpKodePos: undefined })
                      void loadChildren(id, setKtpKel, setKtpKelLoading)
                    }}
                  />
                  <WilayahSelect
                    name="ktpKelurahanId"
                    label="Kelurahan / Desa"
                    options={ktpKel}
                    disabled={ktpKecamatanId == null}
                    loading={ktpKelLoading}
                    waitParentHint="Pilih kecamatan terlebih dahulu"
                    placeholder="Cari / pilih kelurahan"
                    onChange={(id) => applyKelurahanKodePos(id, ktpKel, 'ktpKodePos')}
                  />
                  <Row gutter={12}>
                    <Col span={8}>
                      <Form.Item name="ktpKodePos" label="Kode Pos">
                        <Input maxLength={10} />
                      </Form.Item>
                    </Col>
                    <Col span={8}>
                      <Form.Item name="ktpRt" label="RT">
                        <Input maxLength={4} />
                      </Form.Item>
                    </Col>
                    <Col span={8}>
                      <Form.Item name="ktpRw" label="RW">
                        <Input maxLength={4} />
                      </Form.Item>
                    </Col>
                  </Row>
                  <Form.Item name="ktpAlamatLengkap" label="Alamat Lengkap">
                    <Input.TextArea rows={3} placeholder="Nama jalan, nomor rumah, dll." />
                  </Form.Item>
                  <Form.Item
                    name="ktpKoordinat"
                    label="Koordinat lokasi KTP"
                    extra="Opsional. Contoh: -6.200000, 106.816666. Kosongkan jika belum ada. Jangan isi 0, 0."
                  >
                    <Input placeholder="-6.200000, 106.816666" />
                  </Form.Item>
                  <PhotoDragger
                    name="fotoLokasiKtp"
                    label="lokasi KTP"
                    maxBytes={LOKASI_MAX_BYTES}
                    existingUrl={existingFotoPreview['lokasi-ktp']?.url}
                    existingLoading={existingFotoPreview['lokasi-ktp']?.loading}
                    existingError={existingFotoPreview['lokasi-ktp']?.error}
                  />
                  <Form.Item name="domisiliBerbedaKtp" valuePropName="checked">
                    <Checkbox>Alamat domisili berbeda dengan alamat KTP</Checkbox>
                  </Form.Item>
                </section>

                <section className={styles.card}>
                  <h3 className={styles.cardTitle}>Validasi & Dokumen</h3>
                  <div className={styles.validCard}>
                    <p className={styles.validTitle}>Validasi & Duplicate Check</p>
                    <ul className={styles.validList}>
                      <li
                        className={`${styles.validItem} ${
                          nikStatus === 'ok'
                            ? ''
                            : nikStatus === 'error'
                              ? styles.validItemErr
                              : styles.validItemMuted
                        }`}
                      >
                        {nikStatus === 'ok' ? (
                          <CheckCircleFilled />
                        ) : nikStatus === 'error' ? (
                          <CloseCircleOutlined />
                        ) : (
                          <CheckCircleFilled style={{ opacity: 0.35 }} />
                        )}
                        <span>
                          {nikStatus === 'idle'
                            ? 'Masukkan NIK untuk cek duplikat'
                            : nikStatus === 'checking'
                              ? 'Memeriksa NIK…'
                              : nikMessage}
                        </span>
                      </li>
                      <li
                        className={`${styles.validItem} ${
                          String(watchedNama ?? '').trim().length > 2
                            ? ''
                            : styles.validItemMuted
                        }`}
                      >
                        <CheckCircleFilled
                          style={{
                            opacity: String(watchedNama ?? '').trim().length > 2 ? 1 : 0.35,
                          }}
                        />
                        <span>Nama lengkap terisi</span>
                      </li>
                      <li
                        className={`${styles.validItem} ${
                          String(watchedHp ?? '').trim().length >= 10
                            ? ''
                            : styles.validItemMuted
                        }`}
                      >
                        <CheckCircleFilled
                          style={{
                            opacity: String(watchedHp ?? '').trim().length >= 10 ? 1 : 0.35,
                          }}
                        />
                        <span>Nomor handphone terisi</span>
                      </li>
                    </ul>
                  </div>

                  <Tabs
                    size="small"
                    items={[
                      {
                        key: 'nasabah',
                        label: 'Foto Nasabah',
                        children: (
                          <>
                            <PhotoDragger
                              name="fotoNasabah"
                              label="Nasabah"
                              existingUrl={existingFotoPreview.nasabah?.url}
                              existingLoading={existingFotoPreview.nasabah?.loading}
                              existingError={existingFotoPreview.nasabah?.error}
                            />
                            <div className={styles.uploadHint}>
                              <strong>Ketentuan foto</strong>
                              <ul>
                                <li>Format JPG / PNG</li>
                                <li>Maksimal 2MB</li>
                                <li>Wajah terlihat jelas</li>
                              </ul>
                            </div>
                          </>
                        ),
                      },
                      {
                        key: 'ktp',
                        label: 'KTP',
                        children: (
                          <>
                            <PhotoDragger
                              name="fotoKtp"
                              label="KTP"
                              existingUrl={existingFotoPreview.ktp?.url}
                              existingLoading={existingFotoPreview.ktp?.loading}
                              existingError={existingFotoPreview.ktp?.error}
                            />
                            <div className={styles.uploadHint}>
                              <strong>Ketentuan foto</strong>
                              <ul>
                                <li>Format JPG / PNG</li>
                                <li>Maksimal 2MB</li>
                                <li>Seluruh KTP terbaca</li>
                              </ul>
                            </div>
                          </>
                        ),
                      },
                      {
                        key: 'npwp',
                        label: 'NPWP',
                        children: (
                          <>
                            <PhotoDragger
                              name="fotoNpwp"
                              label="NPWP"
                              existingUrl={existingFotoPreview.npwp?.url}
                              existingLoading={existingFotoPreview.npwp?.loading}
                              existingError={existingFotoPreview.npwp?.error}
                            />
                            <div className={styles.uploadHint}>
                              <strong>Ketentuan foto</strong>
                              <ul>
                                <li>Format JPG / PNG</li>
                                <li>Maksimal 2MB</li>
                                <li>Opsional jika belum punya NPWP</li>
                              </ul>
                            </div>
                          </>
                        ),
                      },
                    ]}
                  />
                </section>
              </div>
            </div>

            <div style={{ display: step === 1 ? 'block' : 'none' }}>
              <div className={styles.panel}>
                <h3 className={styles.cardTitle}>Alamat Domisili & Kepemilikan</h3>
                <Text type="secondary">
                  Alamat KTP sudah diisi di langkah Identitas. Lengkapi domisili bila berbeda.
                </Text>
                <Divider />
                {domisiliBerbeda ? (
                  <Row gutter={16}>
                    <Col span={6}>
                      <WilayahSelect
                        name="domProvinsiId"
                        label="Provinsi Domisili"
                        options={provinsi}
                        loading={provinsiLoading}
                        placeholder="Cari / pilih provinsi"
                        onChange={(id) => {
                          form.setFieldsValue({
                            domKabkotaId: undefined,
                            domKecamatanId: undefined,
                            domKelurahanId: undefined,
                            domKodePos: undefined,
                          })
                          setDomKec([])
                          setDomKel([])
                          void loadChildren(id, setDomKab, setDomKabLoading)
                        }}
                      />
                    </Col>
                    <Col span={6}>
                      <WilayahSelect
                        name="domKabkotaId"
                        label="Kab/Kota Domisili"
                        options={domKab}
                        disabled={domProvinsiId == null}
                        loading={domKabLoading}
                        waitParentHint="Pilih provinsi terlebih dahulu"
                        placeholder="Cari / pilih kab/kota"
                        onChange={(id) => {
                          form.setFieldsValue({
                            domKecamatanId: undefined,
                            domKelurahanId: undefined,
                            domKodePos: undefined,
                          })
                          setDomKel([])
                          void loadChildren(id, setDomKec, setDomKecLoading)
                        }}
                      />
                    </Col>
                    <Col span={6}>
                      <WilayahSelect
                        name="domKecamatanId"
                        label="Kecamatan Domisili"
                        options={domKec}
                        disabled={domKabkotaId == null}
                        loading={domKecLoading}
                        waitParentHint="Pilih kab/kota terlebih dahulu"
                        placeholder="Cari / pilih kecamatan"
                        onChange={(id) => {
                          form.setFieldsValue({
                            domKelurahanId: undefined,
                            domKodePos: undefined,
                          })
                          void loadChildren(id, setDomKel, setDomKelLoading)
                        }}
                      />
                    </Col>
                    <Col span={6}>
                      <WilayahSelect
                        name="domKelurahanId"
                        label="Kelurahan Domisili"
                        options={domKel}
                        disabled={domKecamatanId == null}
                        loading={domKelLoading}
                        waitParentHint="Pilih kecamatan terlebih dahulu"
                        placeholder="Cari / pilih kelurahan"
                        onChange={(id) => applyKelurahanKodePos(id, domKel, 'domKodePos')}
                      />
                    </Col>
                    <Col span={4}>
                      <Form.Item name="domKodePos" label="Kode Pos">
                        <Input maxLength={10} />
                      </Form.Item>
                    </Col>
                    <Col span={4}>
                      <Form.Item name="domRt" label="RT">
                        <Input maxLength={4} />
                      </Form.Item>
                    </Col>
                    <Col span={4}>
                      <Form.Item name="domRw" label="RW">
                        <Input maxLength={4} />
                      </Form.Item>
                    </Col>
                    <Col span={12}>
                      <Form.Item name="domAlamatLengkap" label="Alamat Domisili Lengkap">
                        <Input.TextArea rows={2} />
                      </Form.Item>
                    </Col>
                    <Col span={12}>
                      <Form.Item
                        name="domKoordinat"
                        label="Koordinat domisili"
                        extra="Opsional. Contoh: -6.200000, 106.816666"
                      >
                        <Input placeholder="-6.200000, 106.816666" />
                      </Form.Item>
                      <PhotoDragger
                        name="fotoLokasiDom"
                        label="lokasi domisili"
                        maxBytes={LOKASI_MAX_BYTES}
                        existingUrl={existingFotoPreview['lokasi-dom']?.url}
                        existingLoading={existingFotoPreview['lokasi-dom']?.loading}
                        existingError={existingFotoPreview['lokasi-dom']?.error}
                      />
                    </Col>
                  </Row>
                ) : (
                  <Text type="secondary">
                    Domisili sama dengan KTP (disalin otomatis saat simpan).
                  </Text>
                )}
                <Row gutter={16} style={{ marginTop: 16 }}>
                  <Col span={8}>
                    <Form.Item name="statusKepemilikanRumah" label="Status Kepemilikan Rumah">
                      <Select allowClear options={STATUS_RUMAH} />
                    </Form.Item>
                  </Col>
                  <Col span={4}>
                    <Form.Item name="lamaTinggalTahun" label="Lama Tinggal (tahun)">
                      <InputNumber min={0} style={{ width: '100%' }} />
                    </Form.Item>
                  </Col>
                  <Col span={4}>
                    <Form.Item name="lamaTinggalBulan" label="Lama Tinggal (bulan)">
                      <InputNumber min={0} max={11} style={{ width: '100%' }} />
                    </Form.Item>
                  </Col>
                </Row>
              </div>
            </div>

            <div style={{ display: step === 2 ? 'block' : 'none' }}>
              <div className={styles.panel}>
                <h3 className={styles.cardTitle}>Kontak & Keluarga</h3>
                <Row gutter={16}>
                  <Col span={8}>
                    <Form.Item name="nomorHandphone" label="Nomor Handphone">
                      <Input maxLength={32} />
                    </Form.Item>
                  </Col>
                  <Col span={8}>
                    <Form.Item name="teleponRumah" label="Telepon Rumah">
                      <Input maxLength={32} />
                    </Form.Item>
                  </Col>
                  <Col span={8}>
                    <Form.Item name="email" label="Email Utama">
                      <Input maxLength={255} />
                    </Form.Item>
                  </Col>
                </Row>
                <Divider>Kontak Darurat (maks. 2)</Divider>
                <Form.List name="kontakDarurat">
                  {(fields, { add, remove }) => (
                    <>
                      {fields.map((field) => (
                        <Row gutter={16} key={field.key}>
                          <Col span={8}>
                            <Form.Item {...field} name={[field.name, 'nama']} label="Nama">
                              <Input />
                            </Form.Item>
                          </Col>
                          <Col span={6}>
                            <Form.Item {...field} name={[field.name, 'hubungan']} label="Hubungan">
                              <Input />
                            </Form.Item>
                          </Col>
                          <Col span={6}>
                            <Form.Item {...field} name={[field.name, 'nomorHp']} label="No. HP">
                              <Input />
                            </Form.Item>
                          </Col>
                          <Col span={4} style={{ paddingTop: 30 }}>
                            {fields.length > 1 && (
                              <Button danger type="link" onClick={() => remove(field.name)}>
                                Hapus
                              </Button>
                            )}
                          </Col>
                        </Row>
                      ))}
                      {fields.length < 2 && (
                        <Button type="dashed" onClick={() => add()} block>
                          Tambah Kontak Darurat
                        </Button>
                      )}
                    </>
                  )}
                </Form.List>
              </div>
            </div>

            <div style={{ display: step === 3 ? 'block' : 'none' }}>
              <div className={styles.panel}>
                <h3 className={styles.cardTitle}>Pekerjaan & Penghasilan</h3>
                <Row gutter={16}>
                  <Col span={8}>
                    <Form.Item name="statusPekerjaan" label="Status Pekerjaan">
                      <Select allowClear options={STATUS_KERJA} />
                    </Form.Item>
                  </Col>
                  <Col span={8}>
                    <Form.Item name="namaPerusahaan" label="Nama Perusahaan / Instansi">
                      <Input maxLength={255} />
                    </Form.Item>
                  </Col>
                  <Col span={8}>
                    <Form.Item name="bidangUsaha" label="Bidang Usaha">
                      <Input maxLength={128} />
                    </Form.Item>
                  </Col>
                  <Col span={8}>
                    <Form.Item name="jabatan" label="Jabatan">
                      <Select allowClear options={JABATAN} />
                    </Form.Item>
                  </Col>
                  <Col span={8}>
                    <Form.Item name="tanggalMasukKerja" label="Tanggal Masuk Kerja">
                      <DatePicker style={{ width: '100%' }} format="DD/MM/YYYY" />
                    </Form.Item>
                  </Col>
                  <Col span={8}>
                    <Form.Item name="statusKepegawaian" label="Status Kepegawaian">
                      <Select allowClear options={STATUS_PEGAWAI} />
                    </Form.Item>
                  </Col>
                  <Col span={8}>
                    <Form.Item name="teleponKantor" label="Telepon Kantor">
                      <Input maxLength={32} />
                    </Form.Item>
                  </Col>
                  <Col span={8}>
                    <Form.Item name="npwpPerusahaan" label="NPWP Perusahaan">
                      <Input maxLength={20} />
                    </Form.Item>
                  </Col>
                  <Col span={24}>
                    <Form.Item name="alamatKantor" label="Alamat Kantor (ringkas)">
                      <Input.TextArea rows={2} />
                    </Form.Item>
                  </Col>
                  <Col span={12}>
                    <Form.Item
                      name="kantorKoordinat"
                      label="Koordinat kantor"
                      extra="Opsional. Contoh: -6.200000, 106.816666"
                    >
                      <Input placeholder="-6.200000, 106.816666" />
                    </Form.Item>
                  </Col>
                  <Col span={12}>
                    <PhotoDragger
                      name="fotoLokasiKantor"
                      label="lokasi kantor"
                      maxBytes={LOKASI_MAX_BYTES}
                      existingUrl={existingFotoPreview['lokasi-kantor']?.url}
                      existingLoading={existingFotoPreview['lokasi-kantor']?.loading}
                      existingError={existingFotoPreview['lokasi-kantor']?.error}
                    />
                  </Col>
                </Row>
                <Divider>Penghasilan & Pengeluaran</Divider>
                <Row gutter={16}>
                  <Col span={6}>
                    <Form.Item name="penghasilanPokok" label="Penghasilan Pokok / bln">
                      <InputNumber min={0} style={{ width: '100%' }} />
                    </Form.Item>
                  </Col>
                  <Col span={6}>
                    <Form.Item name="tunjanganTetap" label="Tunjangan Tetap">
                      <InputNumber min={0} style={{ width: '100%' }} />
                    </Form.Item>
                  </Col>
                  <Col span={6}>
                    <Form.Item name="tunjanganTidakTetap" label="Tunjangan Tidak Tetap">
                      <InputNumber min={0} style={{ width: '100%' }} />
                    </Form.Item>
                  </Col>
                  <Col span={6}>
                    <Form.Item name="penghasilanLainnya" label="Penghasilan Lainnya">
                      <InputNumber min={0} style={{ width: '100%' }} />
                    </Form.Item>
                  </Col>
                  <Col span={6}>
                    <Form.Item label="Total Penghasilan">
                      <InputNumber value={totalPenghasilan} disabled style={{ width: '100%' }} />
                    </Form.Item>
                  </Col>
                  <Col span={6}>
                    <Form.Item name="biayaRumahTangga" label="Biaya Rumah Tangga">
                      <InputNumber min={0} style={{ width: '100%' }} />
                    </Form.Item>
                  </Col>
                  <Col span={6}>
                    <Form.Item name="cicilanKreditLain" label="Cicilan Kredit Lain">
                      <InputNumber min={0} style={{ width: '100%' }} />
                    </Form.Item>
                  </Col>
                  <Col span={6}>
                    <Form.Item name="biayaPendidikan" label="Biaya Pendidikan">
                      <InputNumber min={0} style={{ width: '100%' }} />
                    </Form.Item>
                  </Col>
                  <Col span={6}>
                    <Form.Item name="biayaLainnya" label="Biaya Lainnya">
                      <InputNumber min={0} style={{ width: '100%' }} />
                    </Form.Item>
                  </Col>
                  <Col span={6}>
                    <Form.Item label="Total Pengeluaran">
                      <InputNumber value={totalPengeluaran} disabled style={{ width: '100%' }} />
                    </Form.Item>
                  </Col>
                  <Col span={6}>
                    <Form.Item label="Sisa Penghasilan">
                      <InputNumber
                        value={totalPenghasilan - totalPengeluaran}
                        disabled
                        style={{ width: '100%' }}
                      />
                    </Form.Item>
                  </Col>
                </Row>
              </div>
            </div>

            <div className={styles.stickyBar}>
              <Button icon={<CloseCircleOutlined />} onClick={backToList} disabled={false}>
                Batal
              </Button>
              <Space>
                {!pengkinianMenunggu && editingStatus !== 'COMPLETE' && (
                  <Button
                    htmlType="button"
                    icon={<SaveOutlined />}
                    loading={saving}
                    onClick={onSimpanDraft}
                    disabled={nikStatus === 'error' || nikStatus === 'checking'}
                  >
                    Simpan Draft
                  </Button>
                )}
                {step > 0 && (
                  <Button htmlType="button" onClick={() => setStep((s) => s - 1)} disabled={false}>
                    Sebelumnya
                  </Button>
                )}
                {!pengkinianMenunggu && (
                  <Button
                    htmlType="button"
                    type="primary"
                    loading={saving}
                    onClick={onSimpanLanjutkan}
                    disabled={nikStatus === 'error' || nikStatus === 'checking'}
                  >
                    {editingStatus === 'COMPLETE'
                      ? step < 3
                        ? 'Lanjutkan'
                        : 'Simpan'
                      : step < 3
                        ? 'Simpan & Lanjutkan'
                        : 'Simpan Final'}
                  </Button>
                )}
              </Space>
            </div>
          </Form>

          <Modal
            title="Otorisasi pengkinian data"
            open={otorOpen}
            onCancel={() => setOtorOpen(false)}
            footer={null}
            destroyOnClose
            maskClosable={false}
          >
            <Typography.Paragraph type="secondary">
              Perubahan nasabah COMPLETE tidak langsung disimpan. Pilih petugas otorisasi, lalu minta
              otorisasi atau setujui langsung di meja.
            </Typography.Paragraph>
            <Form form={otorForm} layout="vertical">
              <Form.Item
                name="assigneeUserId"
                label="Petugas otorisasi"
                rules={[{ required: true, message: 'Pilih petugas otorisasi' }]}
              >
                <Select
                  options={kandidat.map((k) => ({
                    value: k.userId,
                    label: `${k.fullName} (${k.username})`,
                  }))}
                  placeholder="User ber-HAK Pengkinian Data"
                />
              </Form.Item>
              <Button
                htmlType="button"
                loading={saving}
                onClick={() => void submitPengkinian('REMOTE')}
                block
              >
                Minta Otorisasi
              </Button>
              <Typography.Title level={5} style={{ marginTop: 16 }}>
                Otorisasi langsung
              </Typography.Title>
              <Form.Item
                name="password"
                label="Password login petugas"
                rules={[{ required: true, message: 'Password petugas wajib diisi' }]}
              >
                <Input.Password />
              </Form.Item>
              <Button
                htmlType="button"
                type="primary"
                loading={saving}
                onClick={() => void submitPengkinian('MEJA')}
                block
              >
                Setuju Langsung
              </Button>
            </Form>
          </Modal>
        </div>
      </SettingPageLayout>
    )
  }

  return (
    <SettingPageLayout
      // Parent menu: dulu "Proses Pinjam" → "Admin Kredit"
      crumbs={[{ label: 'Dashboard', to: '/' }, { label: 'Admin Kredit' }, { label: 'Nasabah' }]}
      title="Data Nasabah"
      description="Kelola data debitur perorangan untuk proses pinjam. Draft bisa dilanjutkan kapan saja."
      icon={<TeamOutlined />}
      actions={
        <Button type="primary" icon={<UserAddOutlined />} onClick={openCreate}>
          Tambah Nasabah
        </Button>
      }
    >
      <div className={styles.listToolbar}>
        <Input.Search
          allowClear
          placeholder="Cari CIF, NIK, nama, atau HP…"
          style={{ maxWidth: 360 }}
          value={listQ}
          onChange={(e) => setListQ(e.target.value)}
        />
      </div>
      <div className={styles.listPanel}>
        <Table
          rowKey="id"
          loading={loading}
          columns={columns}
          dataSource={filteredRows}
          pagination={{ pageSize: 10, showSizeChanger: true }}
        />
      </div>
    </SettingPageLayout>
  )
}
