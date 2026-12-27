import { useCallback, useEffect, useMemo, useState } from 'react'
import { fetchLaporanFilterScope } from '../../api/laporanScope'
import { useAuth } from '../../auth/AuthContext'
import { formatRp } from '../../utils/formatMoney'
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
import { listKandidat, type OtorisasiKandidat } from '../../api/otorisasi'
import { OtorisasiRequestForm } from '../../components/otorisasi/OtorisasiRequestForm'
import {
  OtorisasiRequestModal,
  type OtorisasiRequestSubmitValues,
} from '../../components/otorisasi/OtorisasiRequestModal'
import { type KreditListItem } from '../../api/kredit'
import { RekeningKreditSearchInput } from '../../components/form/RekeningKreditSearchInput'
import {
  coaLabel,
  convertPersediaan,
  lookupPersediaanConvertTitipan,
  createPersediaan,
  getPersediaan,
  getPersediaanInduk,
  listPersediaan,
  listPersediaanDebetOptions,
  listPersediaanKreditOptions,
  persediaanFotoUrl,
  postPersediaanMutasi,
  updatePersediaan,
  type CoaOption,
  type CreatePersediaanPayload,
  type PersediaanConvertTitipan,
  type PersediaanDetail,
  type PersediaanInduk,
  type PersediaanJenis,
  type PersediaanListItem,
} from '../../api/persediaan'
import { PrintValidasiModal } from '../../printValidasi/PrintValidasiModal'
import { usePrintValidasi } from '../../printValidasi/usePrintValidasi'
import type { PrintValidasiHeader } from '../../printValidasi/types'

const { Title, Paragraph, Text } = Typography

type FormValues = {
  harga?: number | null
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
  kuantitas?: number | null
  coaLawanId?: number
}

function needsOtor(limit: number | null | undefined, nominal: number): boolean {
  if (limit == null) return true
  return nominal > limit
}

function persediaanCoaBadge(
  detail: { coaDebetId: number; coaDebetLabel: string | null },
  options: CoaOption[],
): string {
  const opt = options.find((o) => o.id === detail.coaDebetId)
  if (opt) return `${opt.nama} ${opt.kode}`
  const label = detail.coaDebetLabel?.trim()
  if (!label) return 'COA Persediaan'
  const parts = label.split(' — ')
  if (parts.length >= 2) {
    return `${parts.slice(1).join(' — ')} ${parts[0]}`
  }
  return label
}

function stokHabis(detail: { kuantitas: number | null; harga: number } | null): boolean {
  if (!detail) return false
  return (detail.kuantitas ?? 0) <= 0 && Number(detail.harga) <= 0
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
  const { user } = useAuth()
  const printValidasi = usePrintValidasi()
  const limitPersediaan = user?.limits?.limitPersediaan ?? null
  const [jenis, setJenis] = useState<PersediaanJenis>('KENDARAAN')
  const [induk, setInduk] = useState<PersediaanInduk | null>(null)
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
  const [otorMode, setOtorMode] = useState<'PENGKINIAN' | 'MUTASI'>('PENGKINIAN')
  const [arah, setArah] = useState<'TAMBAH' | 'JUAL'>('TAMBAH')
  const [convertOpen, setConvertOpen] = useState(false)
  const [kandidat, setKandidat] = useState<OtorisasiKandidat[]>([])
  const [convertLoanId, setConvertLoanId] = useState<number | null>(null)
  const [convertNorek, setConvertNorek] = useState('')
  const [convertTaksasi, setConvertTaksasi] = useState<number | null>(null)
  const [convertTitipan, setConvertTitipan] = useState<PersediaanConvertTitipan | null>(null)
  const [convertTitipanLoading, setConvertTitipanLoading] = useState(false)
  const [form] = Form.useForm<FormValues>()
  const hargaWatch = Form.useWatch('harga', form)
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
    jenis === 'KENDARAAN' ? Boolean(induk?.kendaraanLengkap) : Boolean(induk?.lainnyaLengkap)
  const isEdit = editing != null
  const isLainnyaPost = isEdit && jenis === 'LAINNYA'
  const editLocked = Boolean(editing?.pengkinianMenunggu)
  const habis = isLainnyaPost && stokHabis(editing)

  const reloadMaster = useCallback(async () => {
    setLoadingMaster(true)
    try {
      const data = await getPersediaanInduk()
      setInduk(data)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat status COA Persediaan')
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
    setLoadingCoa(true)
    try {
      const kredit = await listPersediaanKreditOptions()
      setKreditOptions(kredit)
      if (!masterOk) {
        setDebetOptions([])
        return
      }
      const debet = await listPersediaanDebetOptions(jenis)
      setDebetOptions(debet)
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
    printValidasi.discard()
    form.resetFields()
    setFotoList([])
    setHapusFotoIds([])
    setEditing(null)
  }, [jenis, form, printValidasi.discard])

  const offerPrintIfPosted = (
    status: string,
    header: PrintValidasiHeader | null | undefined,
  ) => {
    if (status !== 'POSTED') {
      printValidasi.discard()
      return
    }
    if (!header) {
      printValidasi.discard()
      message.error('Header cetak validasi gagal disusun. Transaksi tetap berhasil.')
      return
    }
    printValidasi.offer(header)
  }

  const loadEdit = async (id: number, row?: PersediaanListItem) => {
    printValidasi.discard()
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
      if (d.jenis === 'LAINNYA') {
        setArah('TAMBAH')
        form.setFieldsValue({
          nama: d.nama ?? undefined,
          keterangan: d.keterangan ?? undefined,
          kuantitas: null,
          harga: null,
          coaLawanId: undefined,
        })
        setFotoList([])
        setHapusFotoIds([])
        if (d.pengkinianMenunggu) {
          message.warning('Posting stok menunggu otorisasi — form dikunci.')
        }
        return
      }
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
    setArah('TAMBAH')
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
    printValidasi.discard()
    try {
      const list = await listKandidat('OTOR_PERSEDIAAN')
      setKandidat(list)
      setOtorMode('PENGKINIAN')
      setOtorOpen(true)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat kandidat otor')
    }
  }

  const openConvertModal = async () => {
    printValidasi.discard()
    if (!editing || editing.jenis !== 'KENDARAAN') return
    if (editLocked) {
      message.warning('Sudah ada pengkinian / convert yang menunggu otorisasi.')
      return
    }
    try {
      const list = await listKandidat('OTOR_PERSEDIAAN')
      setKandidat(list)
      setConvertLoanId(null)
      setConvertNorek('')
      setConvertTaksasi(null)
      setConvertTitipan(null)
      setConvertOpen(true)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat kandidat otor')
    }
  }

  const onKreditPickedConvert = async (item: KreditListItem) => {
    setConvertLoanId(item.id)
    setConvertNorek(item.nomorRekeningKredit?.trim() ?? '')
    setConvertTitipan(null)
    setConvertTitipanLoading(true)
    try {
      setConvertTitipan(await lookupPersediaanConvertTitipan(item.id))
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat rekening titipan')
    } finally {
      setConvertTitipanLoading(false)
    }
  }

  const clearKreditConvert = () => {
    setConvertLoanId(null)
    setConvertNorek('')
    setConvertTitipan(null)
  }

  const onConfirmConvert = async (
    jalur: 'REMOTE' | 'MEJA',
    v: OtorisasiRequestSubmitValues,
  ) => {
    if (!editing) return
    if (convertLoanId == null) {
      message.error('Kontrak kredit wajib dipilih.')
      return
    }
    if (convertTaksasi == null || convertTaksasi <= 0) {
      message.error('Nilai taksasi wajib diisi.')
      return
    }
    if (convertTitipanLoading) {
      message.warning('Rekening titipan masih dimuat.')
      return
    }
    if (convertTitipan == null || convertTitipan.loanContractId !== convertLoanId) {
      message.error('Rekening titipan kontrak ini belum siap.')
      return
    }
    if (Number(convertTitipan.saldoTitipan) < Number(editing.harga)) {
      message.error(
        `Saldo titipan tidak mencukupi. Saldo: ${formatRp(convertTitipan.saldoTitipan)}, nominal: ${formatRp(editing.harga)}.`,
      )
      return
    }
    if (!v.assigneeUserId) {
      message.error('Pilih petugas otorisasi.')
      return
    }
    if (jalur === 'MEJA' && !v.password?.trim()) {
      message.error('Password tukang otor wajib diisi.')
      return
    }
    try {
      printValidasi.discard()
      setSaving(true)
      const res = await convertPersediaan(editing.id, {
        loanContractId: convertLoanId,
        nilaiTaksasi: convertTaksasi,
        pengkinianAssigneeUserId: v.assigneeUserId,
        pengkinianJalur: jalur,
        pengkinianPassword: jalur === 'MEJA' ? v.password : undefined,
      })
      message.success(res.message)
      setConvertOpen(false)
      offerPrintIfPosted(res.status, res.printValidasi)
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
      printValidasi.discard()
      setSaving(true)
      const res = await createPersediaan(payload, files.length ? files : undefined)
      message.success(res.message)
      offerPrintIfPosted(res.status, res.printValidasi)
      clearEdit()
      await reloadList()
    } catch (err) {
      if (err && typeof err === 'object' && 'errorFields' in err) return
      message.error(err instanceof Error ? err.message : 'Gagal mencatat Persediaan')
    } finally {
      setSaving(false)
    }
  }

  const onConfirmPengkinian = async (
    jalur: 'REMOTE' | 'MEJA',
    v: OtorisasiRequestSubmitValues,
  ) => {
    if (!editing) return
    if (!v.assigneeUserId) {
      message.error('Pilih petugas otorisasi.')
      return
    }
    if (jalur === 'MEJA' && !v.password?.trim()) {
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
      printValidasi.discard()
      setSaving(true)
      const res = await updatePersediaan(
        editing.id,
        {
          ...buildFieldPayload(values),
          pengkinianAssigneeUserId: v.assigneeUserId,
          pengkinianJalur: jalur,
          pengkinianPassword: jalur === 'MEJA' ? v.password : undefined,
          hapusFotoIds: hapusFotoIds.length ? hapusFotoIds : undefined,
        },
        files.length ? files : undefined,
      )
      message.success(res.message)
      setOtorOpen(false)
      offerPrintIfPosted(res.status, res.printValidasi)
      clearEdit()
      await reloadList()
    } catch (err) {
      if (err && typeof err === 'object' && 'errorFields' in err) return
      message.error(err instanceof Error ? err.message : 'Gagal mengajukan pengkinian')
    } finally {
      setSaving(false)
    }
  }

  const lawanSelect = useMemo(
    () =>
      kreditSelect.filter((o) => o.value !== editing?.coaDebetId),
    [kreditSelect, editing?.coaDebetId],
  )

  const submitMutasi = async (otor?: {
    assigneeUserId: number
    jalur: 'REMOTE' | 'MEJA'
    password?: string
  }) => {
    if (!editing || editing.jenis !== 'LAINNYA') return
    const values = await form.validateFields(['kuantitas', 'harga', 'coaLawanId'])
    if (!values.kuantitas || values.kuantitas < 1) {
      message.error('Kuantitas wajib diisi (minimal 1).')
      return
    }
    if (!values.harga || values.harga <= 0) {
      message.error('Harga total harus lebih dari 0.')
      return
    }
    if (!values.coaLawanId) {
      message.error('COA lawan wajib dipilih.')
      return
    }
    if (values.coaLawanId === editing.coaDebetId) {
      message.error('COA lawan tidak boleh sama dengan COA Persediaan.')
      return
    }
    if (habis && arah === 'JUAL') {
      message.error('Stok dan harga sudah habis. Hanya penambahan yang dapat dilakukan.')
      return
    }
    printValidasi.discard()
    setSaving(true)
    try {
      const res = await postPersediaanMutasi(editing.id, {
        arah,
        kuantitas: values.kuantitas,
        hargaTotal: values.harga,
        coaLawanId: values.coaLawanId,
        assigneeUserId: otor?.assigneeUserId,
        jalur: otor?.jalur,
        password: otor?.password,
      })
      message.success(res.message)
      setOtorOpen(false)
      offerPrintIfPosted(res.status, res.printValidasi)
      clearEdit()
      await reloadList()
    } finally {
      setSaving(false)
    }
  }

  const onPosting = async () => {
    if (!editing) return
    printValidasi.discard()
    try {
      const values = await form.validateFields(['kuantitas', 'harga', 'coaLawanId'])
      if (!values.harga || values.harga <= 0) {
        message.error('Harga total harus lebih dari 0.')
        return
      }
      if (needsOtor(limitPersediaan, values.harga)) {
        const list = await listKandidat('OTOR_PERSEDIAAN')
        setKandidat(list)
        setOtorMode('MUTASI')
        setOtorOpen(true)
        message.info('Harga total melebihi Limit Persediaan. Pilih petugas otorisasi.')
        return
      }
      await submitMutasi()
    } catch (err) {
      if (err && typeof err === 'object' && 'errorFields' in err) return
      message.error(err instanceof Error ? err.message : 'Gagal memposting stok')
    }
  }

  const onConfirmMutasi = async (
    jalur: 'REMOTE' | 'MEJA',
    v: OtorisasiRequestSubmitValues,
  ) => {
    if (!v.assigneeUserId) {
      message.error('Pilih petugas otorisasi.')
      return
    }
    if (jalur === 'MEJA' && !v.password?.trim()) {
      message.error('Password tukang otor wajib diisi.')
      return
    }
    try {
      await submitMutasi({
        assigneeUserId: v.assigneeUserId,
        jalur,
        password: jalur === 'MEJA' ? v.password : undefined,
      })
    } catch (err) {
      if (err && typeof err === 'object' && 'errorFields' in err) return
      message.error(err instanceof Error ? err.message : 'Gagal memposting stok')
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
    {
      title: 'Kuantitas',
      dataIndex: 'kuantitas',
      width: 110,
      align: 'right',
      render: (v: number | null) => (jenis === 'KENDARAAN' ? 1 : v ?? '—'),
    },
  ]

  const formDisabled =
    (!isEdit && (!masterOk || loadingMaster || loadingCoa)) || editLocked
  const coaBadge =
    isLainnyaPost && editing
      ? persediaanCoaBadge(editing, [...debetOptions, ...kreditOptions])
      : ''

  return (
    <div style={{ padding: 16 }}>
      <Title level={4} style={{ marginTop: 0 }}>
        Persediaan
      </Title>
      <Paragraph type="secondary">
        Create langsung tanpa otorisasi. Kendaraan: pengkinian dan Jadikan Agunan wajib
        OTOR_PERSEDIAAN. Lainnya: double-click untuk tambah atau jual stok. Di dalam Limit
        Persediaan langsung posting; di atas limit menunggu Setuju. Baris tetap AKTIF.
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
        {isLainnyaPost && editing ? (
          <div
            style={{
              display: 'flex',
              justifyContent: 'space-between',
              alignItems: 'center',
              marginBottom: 12,
              gap: 12,
            }}
          >
            <Text strong>ID {editing.id}</Text>
            <Text strong style={{ color: '#237804' }}>
              {coaBadge}
            </Text>
          </div>
        ) : null}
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
                <Input allowClear disabled={isLainnyaPost} />
              </Form.Item>
            </Col>
            <Col xs={24} md={6}>
              <Form.Item
                name="kuantitas"
                label="Kuantitas"
                rules={[{ required: true, message: 'Kuantitas wajib diisi (minimal 1)' }]}
                extra={
                  isLainnyaPost
                    ? 'Jumlah yang ditambah atau dijual.'
                    : 'Pencatatan saja — tidak mengalikan harga.'
                }
              >
                <InputNumber style={{ width: '100%' }} min={1} precision={0} />
              </Form.Item>
            </Col>
          </Row>
        )}

        <Form.Item name="keterangan" label="Keterangan">
          <Input.TextArea rows={2} maxLength={1000} showCount disabled={isLainnyaPost} />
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
          {!isLainnyaPost ? (
            <>
              <Col xs={24} md={8}>
                <Form.Item
                  name="coaDebetId"
                  label="COA Debet"
                  rules={
                    isEdit ? undefined : [{ required: true, message: 'COA Debet wajib dipilih' }]
                  }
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
                  rules={
                    isEdit ? undefined : [{ required: true, message: 'COA Kredit wajib dipilih' }]
                  }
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
            </>
          ) : null}
        </Row>

        {isLainnyaPost ? (
          <>
            <Form.Item label="Arah" required>
              <Radio.Group
                value={arah}
                onChange={(e) => setArah(e.target.value as 'TAMBAH' | 'JUAL')}
              >
                <Radio value="TAMBAH">Tambah stok</Radio>
                <Radio value="JUAL" disabled={habis}>
                  Jual stok
                </Radio>
              </Radio.Group>
            </Form.Item>
            {habis ? (
              <Alert
                type="info"
                showIcon
                style={{ marginBottom: 16 }}
                message="Stok dan harga sudah habis. Hanya penambahan yang dapat dilakukan."
              />
            ) : null}
            <Row gutter={12}>
              <Col xs={24} md={12}>
                {arah === 'TAMBAH' ? (
                  <Form.Item label="COA Debet" extra="COA Persediaan terkunci.">
                    <Input value={coaBadge} disabled />
                  </Form.Item>
                ) : (
                  <Form.Item
                    name="coaLawanId"
                    label="COA Debet"
                    rules={[{ required: true, message: 'COA lawan wajib dipilih' }]}
                    extra="Leaf bebas (bukan Titipan/Kas)."
                  >
                    <Select
                      showSearch
                      optionFilterProp="label"
                      options={lawanSelect}
                      placeholder="Pilih COA lawan"
                      loading={loadingCoa}
                    />
                  </Form.Item>
                )}
              </Col>
              <Col xs={24} md={12}>
                {arah === 'JUAL' ? (
                  <Form.Item label="COA Kredit" extra="COA Persediaan terkunci.">
                    <Input value={coaBadge} disabled />
                  </Form.Item>
                ) : (
                  <Form.Item
                    name="coaLawanId"
                    label="COA Kredit"
                    rules={[{ required: true, message: 'COA lawan wajib dipilih' }]}
                    extra="Leaf bebas (bukan Titipan/Kas)."
                  >
                    <Select
                      showSearch
                      optionFilterProp="label"
                      options={lawanSelect}
                      placeholder="Pilih COA lawan"
                      loading={loadingCoa}
                    />
                  </Form.Item>
                )}
              </Col>
            </Row>
          </>
        ) : null}

        <Space style={{ marginBottom: 24 }} wrap>
          {isEdit ? (
            isLainnyaPost ? (
              <>
                <Button
                  type="primary"
                  loading={saving}
                  disabled={formDisabled}
                  onClick={() => void onPosting()}
                >
                  Posting
                </Button>
                <Button onClick={clearEdit}>Batal</Button>
                <Text type="secondary">
                  Limit Persediaan Anda:{' '}
                  {limitPersediaan == null
                    ? 'kosong (semua wajib otor)'
                    : formatRp(limitPersediaan)}
                </Text>
              </>
            ) : (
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
            )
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

      {printValidasi.canPrint && !printValidasi.modalOpen ? (
        <Button style={{ marginBottom: 16 }} onClick={printValidasi.reopen}>
          Cetak validasi
        </Button>
      ) : null}

      <OtorisasiRequestModal
        title={
          otorMode === 'MUTASI'
            ? 'Window otor — Posting Persediaan'
            : 'Window otor — Pengkinian Persediaan'
        }
        open={otorOpen}
        onCancel={() => setOtorOpen(false)}
        kandidat={kandidat}
        loading={saving}
        assigneePlaceholder="User ber-HAK Otorisasi Persediaan"
        onRemote={(v) =>
          void (otorMode === 'MUTASI'
            ? onConfirmMutasi('REMOTE', v)
            : onConfirmPengkinian('REMOTE', v))
        }
        onMeja={(v) =>
          void (otorMode === 'MUTASI'
            ? onConfirmMutasi('MEJA', v)
            : onConfirmPengkinian('MEJA', v))
        }
      >
        <Paragraph type="secondary">
          {otorMode === 'MUTASI' ? 'Harga total' : 'Harga'}: {formatRp(hargaWatch)}
        </Paragraph>
      </OtorisasiRequestModal>

      <Modal
        title="Jadikan Agunan — Convert Persediaan"
        open={convertOpen}
        onCancel={() => setConvertOpen(false)}
        footer={
          <Button onClick={() => setConvertOpen(false)} disabled={saving}>
            Batal
          </Button>
        }
        destroyOnClose
        width={560}
      >
        <Alert
          type="info"
          showIcon
          style={{ marginBottom: 16 }}
          message="Setelah Setuju, stok keluar (DIPINDAHKAN_AGUNAN) dan Agunan terikat kontrak. Jurnal: Debet rekening titipan kontrak ini, Kredit leaf persediaan, sebesar harga buku. Nilai taksasi hanya masuk data Agunan."
        />
        <Form layout="vertical">
          <Form.Item
            label="Kontrak kredit (ACTIVE)"
            required
            extra="Cari no. rekening / nama / CIF. Debet mengikuti rekening titipan kontrak ini."
          >
            <RekeningKreditSearchInput
              value={convertNorek}
              onChange={setConvertNorek}
              onPicked={onKreditPickedConvert}
              onCleared={clearKreditConvert}
              loading={convertTitipanLoading}
              activeOnly
              placeholder="Cari no. rekening / nama / CIF"
            />
          </Form.Item>
          {convertTitipan ? (
            <Alert
              type={
                editing && Number(convertTitipan.saldoTitipan) < Number(editing.harga)
                  ? 'warning'
                  : 'success'
              }
              showIcon
              style={{ marginBottom: 16 }}
              message={
                editing && Number(convertTitipan.saldoTitipan) < Number(editing.harga)
                  ? `Saldo titipan tidak mencukupi. Saldo: ${formatRp(convertTitipan.saldoTitipan)}, nominal: ${formatRp(editing.harga)}.`
                  : 'Debet terkunci ke rekening titipan kontrak ini.'
              }
              description={
                <div>
                  <div>
                    Rekening: {convertTitipan.nomorRekeningKredit}
                    {convertTitipan.debtorNama ? ` a/n ${convertTitipan.debtorNama}` : ''}
                  </div>
                  <div>
                    COA:{' '}
                    {convertTitipan.coaTitipanLabel?.trim() || 'Titipan Nasabah'}
                    {convertTitipan.kodeCabangNorek?.trim()
                      ? ` · Cabang ${convertTitipan.kodeCabangNorek.trim()}`
                      : ''}
                  </div>
                  <div>Saldo titipan: {formatRp(convertTitipan.saldoTitipan)}</div>
                  <div>Nominal jurnal (harga buku): {formatRp(editing?.harga ?? 0)}</div>
                  <div>
                    Kredit: {editing?.coaDebetLabel?.trim() || 'Leaf persediaan'}
                    {editing?.kodeCabang?.trim() ? ` · Cabang ${editing.kodeCabang.trim()}` : ''}
                  </div>
                </div>
              }
            />
          ) : null}
          <Form.Item
            label="Nilai taksasi"
            required
            extra="Nilai agunan di kredit. Tidak mengubah nominal jurnal."
          >
            <InputNumber
              style={{ width: '100%' }}
              min={1}
              precision={0}
              value={convertTaksasi ?? undefined}
              onChange={(v) => setConvertTaksasi(typeof v === 'number' ? v : null)}
            />
          </Form.Item>
        </Form>
        <OtorisasiRequestForm
          kandidat={kandidat}
          loading={saving}
          assigneePlaceholder="User ber-HAK Otorisasi Persediaan"
          onRemote={(v) => void onConfirmConvert('REMOTE', v)}
          onMeja={(v) => void onConfirmConvert('MEJA', v)}
        />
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
        {jenis === 'KENDARAAN'
          ? 'Double-click baris untuk pengkinian (COA tetap terkunci). Tombol Jadikan Agunan saat edit.'
          : 'Double-click baris untuk posting tambah atau jual. Nama dan keterangan terkunci. Kuantitas 0 tetap tampil.'}
      </Paragraph>

      <PrintValidasiModal
        open={printValidasi.modalOpen}
        header={printValidasi.header}
        onNanti={printValidasi.onNanti}
        onPrinted={printValidasi.onPrinted}
      />
    </div>
  )
}
