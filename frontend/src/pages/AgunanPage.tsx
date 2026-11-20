import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import {
  CarOutlined,
  PlusOutlined,
  SaveOutlined,
} from '@ant-design/icons'
import {
  Alert,
  Button,
  Col,
  DatePicker,
  Form,
  Input,
  InputNumber,
  Modal,
  Row,
  Select,
  Space,
  Table,
  Tag,
  Typography,
  Upload,
  App,
} from 'antd'
import type { ColumnsType } from 'antd/es/table'
import type { UploadFile } from 'antd/es/upload/interface'
import dayjs from 'dayjs'
import {
  checkAgunanGanda,
  createAgunanWithFoto,
  fetchAgunanFotoBlob,
  getAgunan,
  listAgunan,
  updateAgunanWithFoto,
  type Agunan,
  type AgunanFotoItem,
  type AgunanGandaCheck,
  type AgunanListItem,
  type AgunanPayload,
} from '../api/agunan'
import { PeringatanModal } from '../components/peringatan/PeringatanModal'
import { type KreditListItem } from '../api/kredit'
import { listKandidat, type OtorisasiKandidat } from '../api/otorisasi'
import { RekeningKreditSearchInput } from '../components/form/RekeningKreditSearchInput'
import { CabangFilterSelect } from '../components/CabangFilterSelect'
import { useCabangFilter } from '../hooks/useCabangFilter'
import { SettingPageLayout } from './setting/SettingPageLayout'
import styles from './AgunanPage.module.css'

type FormValues = {
  loanContractId?: number | null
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

type PersistOpts = {
  asDraft: boolean
  otor?: { assigneeUserId: number; jalur: 'REMOTE' | 'MEJA'; password?: string }
}

type PendingPersist = {
  asDraft: boolean
  payload: AgunanPayload
  files: File[]
  hapusFotoIds: number[]
  editingId: number | null
  isEdit: boolean
}

type GandaDialog = {
  open: boolean
  message: string
  facts: { label: string; value: string }[]
  pending: PendingPersist | null
}

const GANDA_TUTUP: GandaDialog = {
  open: false,
  message: '',
  facts: [],
  pending: null,
}

function nilaiFakta(value: string | null | undefined): string {
  const text = value?.trim()
  return text ? text : '—'
}

function pesanAgunanGanda(jumlah: number): string {
  const dasar =
    'Nomor rangka, nomor mesin, dan nomor BPKB ini sudah tercatat pada kredit yang masih aktif.'
  const temuan = jumlah > 1 ? ` Ditemukan ${jumlah} agunan.` : ''
  return `${dasar}${temuan} Apakah Anda yakin untuk melanjutkan?`
}

function faktaAgunanGanda(check: AgunanGandaCheck): { label: string; value: string }[] {
  const shown = check.matches ?? []
  if (shown.length === 0) return []
  const first = shown[0]
  const banyak = check.jumlah > 1
  const facts: { label: string; value: string }[] = [
    { label: 'Nomor rangka', value: nilaiFakta(first.nomorRangka) },
    { label: 'Nomor mesin', value: nilaiFakta(first.nomorMesin) },
    { label: 'Nomor BPKB', value: nilaiFakta(first.bpkbNomor) },
  ]
  shown.forEach((row, index) => {
    const nomor = banyak ? ` ${index + 1}` : ''
    facts.push({
      label: `No. referensi${nomor}`,
      value: nilaiFakta(row.noReferensiInternal),
    })
    const kontrak = row.nomorKontrak?.trim()
    if (kontrak) {
      facts.push({ label: `No. kontrak${nomor}`, value: kontrak })
    }
    facts.push({ label: `Nasabah${nomor}`, value: nilaiFakta(row.namaNasabah) })
  })
  const sisa = check.jumlah - shown.length
  if (sisa > 0) {
    facts.push({
      label: 'Lainnya',
      value: `Masih ada ${sisa} agunan lain pada kredit aktif.`,
    })
  }
  return facts
}

export function AgunanPage() {
  const { message, modal } = App.useApp()
  const cabangFilter = useCabangFilter()
  const userHome = cabangFilter.scope?.homeBranch ?? null
  const canMutateAtHome = userHome != null && cabangFilter.cabang === userHome
  const canMutateRow = useCallback(
    (row: AgunanListItem) =>
      userHome != null && (row.listCabang ?? '').trim() === userHome,
    [userHome],
  )
  const [searchParams, setSearchParams] = useSearchParams()
  const [mode, setMode] = useState<'list' | 'create' | 'edit'>('list')
  const [rows, setRows] = useState<AgunanListItem[]>([])
  const [loading, setLoading] = useState(false)
  const [saving, setSaving] = useState(false)
  const [listQ, setListQ] = useState('')
  const [editingId, setEditingId] = useState<number | null>(null)
  const [editingStatus, setEditingStatus] = useState<string | null>(null)
  const [kreditSearchQ, setKreditSearchQ] = useState('')
  const [selectedKredit, setSelectedKredit] = useState<KreditListItem | null>(null)
  const [existingFoto, setExistingFoto] = useState<AgunanFotoItem[]>([])
  const [existingFotoUrls, setExistingFotoUrls] = useState<
    Record<number, { url: string | null; loading: boolean; error: string | null }>
  >({})
  const [hapusFotoIds, setHapusFotoIds] = useState<number[]>([])
  const [fotoList, setFotoList] = useState<UploadFile[]>([])
  const [pengkinianMenunggu, setPengkinianMenunggu] = useState(false)
  const [ganda, setGanda] = useState<GandaDialog>(GANDA_TUTUP)
  const [gandaConfirming, setGandaConfirming] = useState(false)
  const [otorOpen, setOtorOpen] = useState(false)
  const [kandidat, setKandidat] = useState<OtorisasiKandidat[]>([])
  const [form] = Form.useForm<FormValues>()
  const [otorForm] = Form.useForm<{ assigneeUserId?: number; password?: string }>()
  const deepLinkTambahHandled = useRef(false)

  const load = async () => {
    if (cabangFilter.empty || cabangFilter.cabang == null) {
      setRows([])
      return
    }
    setLoading(true)
    try {
      setRows(await listAgunan({ cabang: cabangFilter.cabang }))
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat agunan')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    if (cabangFilter.loading) return
    void load()
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [cabangFilter.loading, cabangFilter.cabang, cabangFilter.empty])

  const filteredRows = useMemo(() => {
    const q = listQ.trim().toLowerCase()
    if (!q) return rows
    return rows.filter((r) => {
      const blob = [
        r.id,
        r.noReferensiInternal,
        r.nomorKontrak,
        r.debtorCif,
        r.debtorNama,
        r.jenisKendaraan,
        r.merk,
        r.tipe,
        r.nomorPolisi,
        r.status,
      ]
        .filter(Boolean)
        .join(' ')
        .toLowerCase()
      return blob.includes(q)
    })
  }, [rows, listQ])

  const resetFormState = () => {
    form.resetFields()
    setFotoList([])
    setExistingFoto([])
    setExistingFotoUrls((prev) => {
      for (const state of Object.values(prev)) {
        if (state.url) URL.revokeObjectURL(state.url)
      }
      return {}
    })
    setHapusFotoIds([])
    setKreditSearchQ('')
    setSelectedKredit(null)
    setEditingId(null)
    setEditingStatus(null)
    setPengkinianMenunggu(false)
    setOtorOpen(false)
    setGanda(GANDA_TUTUP)
    setGandaConfirming(false)
  }

  useEffect(() => {
    if (editingId == null || existingFoto.length === 0) {
      setExistingFotoUrls((prev) => {
        for (const state of Object.values(prev)) {
          if (state.url) URL.revokeObjectURL(state.url)
        }
        return {}
      })
      return
    }

    let cancelled = false
    const createdUrls: string[] = []
    const fotoList = existingFoto
    setExistingFotoUrls(
      Object.fromEntries(
        fotoList.map((f) => [f.id, { url: null, loading: true, error: null }]),
      ),
    )

    void (async () => {
      await Promise.all(
        fotoList.map(async (f) => {
          try {
            const blob = await fetchAgunanFotoBlob(editingId, f.id)
            if (cancelled) return
            const url = URL.createObjectURL(blob)
            if (cancelled) {
              URL.revokeObjectURL(url)
              return
            }
            createdUrls.push(url)
            setExistingFotoUrls((prev) => ({
              ...prev,
              [f.id]: { url, error: null, loading: false },
            }))
          } catch (err) {
            if (cancelled) return
            setExistingFotoUrls((prev) => ({
              ...prev,
              [f.id]: {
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
  }, [editingId, existingFoto])

  const resetListFilters = () => {
    cabangFilter.resetCabang()
    setListQ('')
  }

  const openCreate = () => {
    if (!canMutateAtHome) {
      message.warning('Tambah agunan hanya dari cabang home Anda.')
      return
    }
    resetFormState()
    setMode('create')
  }

  useEffect(() => {
    if (deepLinkTambahHandled.current) return
    if (searchParams.get('action') !== 'tambah') return
    deepLinkTambahHandled.current = true
    openCreate()
    setSearchParams(
      (prev) => {
        const next = new URLSearchParams(prev)
        next.delete('action')
        return next
      },
      { replace: true },
    )
    message.info(
      'Tambah agunan untuk kredit ACTIVE yang belum punya agunan COMPLETE.',
    )
    // eslint-disable-next-line react-hooks/exhaustive-deps -- one-shot deep link from notification CTA
  }, [searchParams])

  const backToList = () => {
    resetFormState()
    setMode('list')
  }

  const hydrate = (d: Agunan) => {
    setEditingId(d.id)
    setEditingStatus(d.status)
    setPengkinianMenunggu(Boolean(d.pengkinianMenunggu))
    setExistingFoto(d.foto ?? [])
    setHapusFotoIds([])
    setFotoList([])

    const kreditHint: KreditListItem | null =
      d.loanContractId != null
        ? {
            id: d.loanContractId,
            noReferensiInternal: d.noReferensiInternal ?? '',
            debtorId: 0,
            debtorCif: d.debtorCif,
            debtorNama: d.debtorNama,
            productId: null,
            productKode: null,
            status: d.loanStatus ?? '',
            plafon: null,
            tenorBulan: null,
            nomorKontrak: d.nomorKontrak,
            nomorRekeningKredit: d.nomorRekeningKredit,
            createdAt: '',
          }
        : null
    setSelectedKredit(kreditHint)
    setKreditSearchQ(kreditHint?.nomorRekeningKredit?.trim() ?? '')

    form.setFieldsValue({
      loanContractId: d.loanContractId ?? undefined,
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
      bpkbTanggalDikeluarkan: d.bpkbTanggalDikeluarkan ? dayjs(d.bpkbTanggalDikeluarkan) : null,
      bpkbPemilik: d.bpkbPemilik ?? undefined,
      nilaiTaksasi: d.nilaiTaksasi,
      keterangan: d.keterangan ?? undefined,
    })
  }

  const openEdit = async (row: AgunanListItem) => {
    try {
      hydrate(await getAgunan(row.id))
      setMode('edit')
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat detail')
    }
  }

  const buildPayload = (values: FormValues): AgunanPayload => ({
    loanContractId: values.loanContractId ?? null,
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
    nilaiTaksasi: values.nilaiTaksasi ?? null,
    keterangan: values.keterangan?.trim() || null,
  })

  const commitAgunan = async (pending: PendingPersist) => {
    const result =
      pending.isEdit && pending.editingId != null
        ? await updateAgunanWithFoto(
            pending.editingId,
            pending.payload,
            pending.files,
            pending.hapusFotoIds,
            pending.asDraft,
          )
        : await createAgunanWithFoto(pending.payload, pending.files, pending.asDraft)

    setOtorOpen(false)
    if (result.message === 'Tidak ada perubahan data.') {
      setGanda(GANDA_TUTUP)
      message.info(result.message)
      return
    }
    if (result.data.pengkinianMenunggu) {
      setGanda(GANDA_TUTUP)
      hydrate(result.data)
      message.success(result.message)
      return
    }

    backToList()
    await load()
    message.success(result.message)
  }

  const persist = async (opts: PersistOpts) => {
    if (pengkinianMenunggu) {
      message.warning('Perubahan agunan ini masih menunggu otorisasi.')
      return
    }
    if (ganda.open || gandaConfirming) return
    try {
      // Draft longgar: tidak pakai validateFields. Complete: cek kredit terkait.
      const values = form.getFieldsValue(true) as FormValues
      if (!opts.asDraft && (values.loanContractId == null || values.loanContractId === undefined)) {
        message.error('Kredit terkait wajib dipilih untuk Simpan (Complete).')
        return
      }
      const payload: AgunanPayload = {
        ...buildPayload(values),
        ...(opts.otor
          ? {
              pengkinianAssigneeUserId: opts.otor.assigneeUserId,
              pengkinianJalur: opts.otor.jalur,
              pengkinianPassword: opts.otor.password ?? null,
            }
          : {}),
      }
      const files = fotoList.flatMap((item) => {
        const file = item.originFileObj
        return file instanceof File ? [file] : []
      })
      const pending: PendingPersist = {
        asDraft: opts.asDraft,
        payload,
        files,
        hapusFotoIds: [...hapusFotoIds],
        editingId,
        isEdit: mode === 'edit',
      }

      setSaving(true)
      const check = await checkAgunanGanda({
        nomorRangka: payload.nomorRangka,
        nomorMesin: payload.nomorMesin,
        bpkbNomor: payload.bpkbNomor,
        excludeId: pending.isEdit ? pending.editingId : null,
      })
      if (check.conflict) {
        setGanda({
          open: true,
          message: pesanAgunanGanda(check.jumlah),
          facts: faktaAgunanGanda(check),
          pending,
        })
        return
      }
      await commitAgunan(pending)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan agunan')
    } finally {
      setSaving(false)
    }
  }

  const batalGanda = () => {
    if (gandaConfirming) return
    setGanda(GANDA_TUTUP)
  }

  const lanjutkanGanda = async () => {
    const pending = ganda.pending
    if (!pending || gandaConfirming) return
    setGandaConfirming(true)
    setSaving(true)
    try {
      await commitAgunan(pending)
      setGanda(GANDA_TUTUP)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan agunan')
    } finally {
      setGandaConfirming(false)
      setSaving(false)
    }
  }

  const openOtorPengkinian = async () => {
    if (pengkinianMenunggu) {
      message.warning('Perubahan agunan ini masih menunggu otorisasi.')
      return
    }
    const loanId = form.getFieldValue('loanContractId') as number | undefined
    if (loanId == null) {
      message.error('Kredit terkait wajib dipilih untuk Simpan (Complete).')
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
      const fields =
        jalur === 'MEJA' ? (['assigneeUserId', 'password'] as const) : (['assigneeUserId'] as const)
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

  const onKreditPicked = (item: KreditListItem) => {
    form.setFieldsValue({ loanContractId: item.id })
    setSelectedKredit(item)
    setKreditSearchQ(item.nomorRekeningKredit?.trim() ?? '')
  }

  const clearKredit = () => {
    form.setFieldsValue({ loanContractId: undefined })
    setSelectedKredit(null)
    setKreditSearchQ('')
  }

  const removeExistingFoto = (fotoId: number) => {
    setHapusFotoIds((prev) => (prev.includes(fotoId) ? prev : [...prev, fotoId]))
    setExistingFoto((prev) => prev.filter((f) => f.id !== fotoId))
  }

  const visibleExistingFoto = existingFoto.filter((f) => !hapusFotoIds.includes(f.id))

  const columns: ColumnsType<AgunanListItem> = [
    ...(cabangFilter.showKolomCabang
      ? [
          {
            title: 'Cabang',
            dataIndex: 'listCabang',
            key: 'cabang',
            width: 72,
            render: (v: string | null) => v ?? '—',
          } as const,
        ]
      : []),
    { title: 'ID', dataIndex: 'id', key: 'id', width: 70 },
    {
      title: 'Status',
      dataIndex: 'status',
      key: 'status',
      width: 110,
      render: (v: string) =>
        v === 'DRAFT' ? <Tag color="gold">Draft</Tag> : <Tag color="green">Complete</Tag>,
    },
    {
      title: 'Kredit',
      key: 'kredit',
      render: (_, r) =>
        r.loanContractId == null
          ? '—'
          : `${r.noReferensiInternal ?? '-'} / ${r.nomorKontrak ?? '-'}`,
    },
    {
      title: 'Nasabah',
      key: 'nasabah',
      render: (_, r) =>
        r.debtorCif || r.debtorNama
          ? `${r.debtorCif ?? '-'} — ${r.debtorNama ?? '-'}`
          : '—',
    },
    {
      title: 'Kendaraan',
      key: 'kendaraan',
      render: (_, r) =>
        [r.jenisKendaraan, r.merk, r.tipe].filter(Boolean).join(' ') || '—',
    },
    {
      title: 'No. Polisi',
      dataIndex: 'nomorPolisi',
      key: 'nopol',
      render: (v) => v ?? '—',
    },
    {
      title: 'Taksasi',
      dataIndex: 'nilaiTaksasi',
      key: 'taksasi',
      render: (v: number | null) => (v == null ? '—' : v.toLocaleString('id-ID')),
    },
    { title: 'Foto', dataIndex: 'jumlahFoto', key: 'foto', width: 70 },
    {
      title: 'Aksi',
      key: 'aksi',
      width: 120,
      render: (_, row) =>
        canMutateRow(row) ? (
          <Button type="link" onClick={() => void openEdit(row)}>
            {row.status === 'DRAFT' ? 'Lanjutkan' : 'Edit'}
          </Button>
        ) : (
          '—'
        ),
    },
  ]

  if (mode === 'create' || mode === 'edit') {
    const pageTitle =
      mode === 'edit'
        ? editingStatus === 'DRAFT'
          ? `Lanjutkan Draft Agunan — #${editingId ?? ''}`
          : `Edit Agunan — #${editingId ?? ''}`
        : 'Input Data Agunan Kendaraan'

    return (
      <SettingPageLayout
        crumbs={[
          { label: 'Dashboard', to: '/' },
          // Parent menu: dulu "Proses Pinjam" → "Admin Kredit"
          { label: 'Admin Kredit' },
          { label: 'Agunan', to: '/proses/agunan' },
          { label: mode === 'edit' ? 'Edit' : 'Input Data Agunan' },
        ]}
        title={pageTitle}
        description="Lengkapi informasi kendaraan sebagai jaminan pembiayaan. Data dipakai untuk analisa dan perhitungan PPKA (nilai taksasi)."
        icon={<CarOutlined />}
        showDate
        actions={
          <Button onClick={backToList}>Lihat Daftar Agunan</Button>
        }
      >
        <div className={styles.formBody}>
          {pengkinianMenunggu ? (
            <Alert
              type="warning"
              showIcon
              style={{ marginBottom: 16 }}
              message="Perubahan agunan menunggu otorisasi."
              description="Data yang tampil adalah data tersimpan. Form dikunci sampai permintaan disetujui, ditolak, direvisi, atau dicabut."
            />
          ) : null}
          <Form form={form} layout="vertical" requiredMark="optional" disabled={pengkinianMenunggu}>
            <section className={styles.card}>
              <h3 className={styles.cardTitle}>Informasi Kontrak</h3>
              <p className={styles.hint}>
                Draft boleh tanpa kredit. Simpan (Complete) wajib pilih satu kredit terkait.
              </p>
              {selectedKredit && (
                <div className={styles.kreditContext}>
                  <div>
                    <div className={styles.kreditLabel}>No. Referensi</div>
                    <div className={styles.kreditValue}>
                      {selectedKredit.noReferensiInternal || '—'}
                    </div>
                  </div>
                  <div>
                    <div className={styles.kreditLabel}>No. Kontrak</div>
                    <div className={styles.kreditValue}>
                      {selectedKredit.nomorKontrak || '—'}
                    </div>
                  </div>
                  <div>
                    <div className={styles.kreditLabel}>Nasabah</div>
                    <div className={styles.kreditValue}>
                      {[selectedKredit.debtorCif, selectedKredit.debtorNama]
                        .filter(Boolean)
                        .join(' — ') || '—'}
                    </div>
                  </div>
                  <div>
                    <div className={styles.kreditLabel}>Status Kredit</div>
                    <div className={styles.kreditValue}>{selectedKredit.status || '—'}</div>
                  </div>
                </div>
              )}
              <Form.Item name="loanContractId" hidden>
                <Input />
              </Form.Item>
              <Form.Item
                label="Kredit terkait"
                extra="Cari no. rekening / nama / CIF (semua status). Draft boleh tanpa kredit."
              >
                <RekeningKreditSearchInput
                  value={kreditSearchQ}
                  onChange={setKreditSearchQ}
                  onPicked={onKreditPicked}
                  onCleared={clearKredit}
                  activeOnly={false}
                  placeholder="Cari no. rekening / nama / CIF"
                />
              </Form.Item>
              {selectedKredit && !pengkinianMenunggu && (
                <Button
                  type="link"
                  onClick={clearKredit}
                  style={{ padding: 0, marginTop: -8, marginBottom: 16 }}
                >
                  Hapus pilihan kredit
                </Button>
              )}
            </section>

            <section className={styles.card}>
              <h3 className={styles.cardTitle}>Data Kendaraan</h3>
              <div className={styles.grid2}>
                <Form.Item name="jenisKendaraan" label="Jenis Kendaraan">
                  <Input placeholder="Contoh: Sepeda Motor" />
                </Form.Item>
                <Form.Item name="merk" label="Merk">
                  <Input placeholder="Contoh: Honda" />
                </Form.Item>
                <Form.Item name="tipe" label="Type">
                  <Input placeholder="Contoh: Beat CBS" />
                </Form.Item>
                <Form.Item name="tahunPembuatan" label="Tahun Pembuatan">
                  <InputNumber min={1980} max={2100} style={{ width: '100%' }} />
                </Form.Item>
                <Form.Item name="nomorPolisi" label="Nomor Polisi">
                  <Input placeholder="Contoh: B 1234 KLM" />
                </Form.Item>
                <Form.Item name="warna" label="Warna">
                  <Input />
                </Form.Item>
                <Form.Item name="nomorMesin" label="Nomor Mesin">
                  <Input />
                </Form.Item>
                <Form.Item name="nomorRangka" label="Nomor Rangka">
                  <Input />
                </Form.Item>
              </div>
            </section>

            <section className={styles.card}>
              <h3 className={styles.cardTitle}>STNK</h3>
              <Row gutter={16}>
                <Col xs={24} md={8}>
                  <Form.Item name="stnkNomor" label="Nomor STNK">
                    <Input />
                  </Form.Item>
                </Col>
                <Col xs={24} md={8}>
                  <Form.Item name="stnkBerlakuMulai" label="Tanggal Berlaku (mulai)">
                    <DatePicker format="YYYY-MM-DD" style={{ width: '100%' }} />
                  </Form.Item>
                </Col>
                <Col xs={24} md={8}>
                  <Form.Item name="stnkBerlakuSampai" label="s/d (Tanggal berakhir)">
                    <DatePicker format="YYYY-MM-DD" style={{ width: '100%' }} />
                  </Form.Item>
                </Col>
              </Row>
            </section>

            <section className={styles.card}>
              <h3 className={styles.cardTitle}>BPKB</h3>
              <div className={styles.grid2}>
                <Form.Item name="bpkbAtasNama" label="Atas Nama">
                  <Input />
                </Form.Item>
                <Form.Item name="bpkbNomor" label="Nomor BPKB">
                  <Input />
                </Form.Item>
                <Form.Item name="bpkbTanggalDikeluarkan" label="Tanggal Dikeluarkan">
                  <DatePicker format="YYYY-MM-DD" style={{ width: '100%' }} />
                </Form.Item>
                <Form.Item name="bpkbPemilik" label="Pemilik">
                  <Input />
                </Form.Item>
              </div>
            </section>

            <section className={styles.card}>
              <h3 className={styles.cardTitle}>Nilai Taksasi & Keterangan</h3>
              <Row gutter={16}>
                <Col xs={24} md={8}>
                  <Form.Item name="nilaiTaksasi" label="Nilai Taksasi">
                    <InputNumber
                      min={0}
                      style={{ width: '100%' }}
                      formatter={(v) =>
                        `${v ?? ''}`.replace(/\B(?=(\d{3})+(?!\d))/g, '.')
                      }
                      parser={(v) => Number((v ?? '').replace(/\./g, '')) as unknown as 0}
                      placeholder="Rp"
                    />
                  </Form.Item>
                </Col>
                <Col xs={24} md={16}>
                  <Form.Item name="keterangan" label="Keterangan">
                    <Input.TextArea rows={3} maxLength={500} showCount placeholder="Catatan bebas" />
                  </Form.Item>
                </Col>
              </Row>
            </section>

            <section className={styles.card}>
              <h3 className={styles.cardTitle}>Foto Agunan</h3>
              <p className={styles.hint}>
                Upload gambar biasa (JPG/PNG, maks. 2MB per file). Tanpa GPS. Slot bebas.
              </p>
              {visibleExistingFoto.length > 0 && (
                <div className={styles.fotoGrid}>
                  {visibleExistingFoto.map((f) => {
                    const state = existingFotoUrls[f.id]
                    return (
                      <div key={f.id} className={styles.fotoCard}>
                        {state?.url ? (
                          <img
                            src={state.url}
                            alt={f.originalFilename ?? `foto-${f.id}`}
                          />
                        ) : (
                          <div className={styles.fotoPlaceholder}>
                            {state?.loading
                              ? 'Memuat…'
                              : state?.error ?? 'Foto tidak tersedia'}
                          </div>
                        )}
                        <div className={styles.fotoName}>
                          {f.originalFilename ?? `Foto ${f.urutan + 1}`}
                        </div>
                        {!pengkinianMenunggu && (
                          <Button
                            className={styles.fotoRemove}
                            size="small"
                            danger
                            onClick={() => removeExistingFoto(f.id)}
                          >
                            Hapus
                          </Button>
                        )}
                      </div>
                    )
                  })}
                </div>
              )}
              {!pengkinianMenunggu && (
                <Upload
                  listType="picture-card"
                  multiple
                  accept=".jpg,.jpeg,.png"
                  fileList={fotoList}
                  beforeUpload={() => false}
                  onChange={({ fileList }) => setFotoList(fileList)}
                >
                  {fotoList.length >= 12 ? null : (
                    <div>
                      <PlusOutlined />
                      <div style={{ marginTop: 8 }}>Upload</div>
                    </div>
                  )}
                </Upload>
              )}
              <p className={styles.uploadHint}>Format: JPG/PNG. Maks. 2 MB per file.</p>
            </section>

            <div className={styles.stickyBar}>
              <Button onClick={backToList} disabled={false}>
                Batal
              </Button>
              <Space>
                {!pengkinianMenunggu && editingStatus !== 'COMPLETE' && (
                  <Button
                    htmlType="button"
                    icon={<SaveOutlined />}
                    loading={saving}
                    disabled={ganda.open}
                    onClick={() => void persist({ asDraft: true })}
                  >
                    Simpan Draft
                  </Button>
                )}
                {!pengkinianMenunggu && (
                  <Button
                    htmlType="button"
                    type="primary"
                    icon={<SaveOutlined />}
                    loading={saving}
                    disabled={ganda.open}
                    onClick={() =>
                      mode === 'edit' && editingStatus === 'COMPLETE'
                        ? void openOtorPengkinian()
                        : void persist({ asDraft: false })
                    }
                  >
                    Simpan
                  </Button>
                )}
              </Space>
            </div>
          </Form>

          <PeringatanModal
            open={ganda.open}
            title="Agunan yang sama masih aktif"
            message={ganda.message}
            facts={ganda.facts}
            confirmLoading={gandaConfirming}
            onConfirm={() => void lanjutkanGanda()}
            onCancel={batalGanda}
          />

          <Modal
            title="Otorisasi pengkinian data"
            open={otorOpen}
            onCancel={() => setOtorOpen(false)}
            footer={null}
            destroyOnClose
            maskClosable={false}
          >
            <Typography.Paragraph type="secondary">
              Perubahan agunan COMPLETE tidak langsung disimpan. Pilih petugas otorisasi, lalu minta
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
                disabled={ganda.open}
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
                disabled={ganda.open}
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
      crumbs={[{ label: 'Dashboard', to: '/' }, { label: 'Admin Kredit' }, { label: 'Agunan' }]}
      title="Data Agunan"
      description="Kelola agunan kendaraan per kredit. Draft bisa dilanjutkan kapan saja. Complete wajib terikat satu kredit."
      icon={<CarOutlined />}
      actions={
        canMutateAtHome ? (
          <Button type="primary" icon={<PlusOutlined />} onClick={openCreate}>
            Tambah Agunan
          </Button>
        ) : null
      }
    >
      {cabangFilter.empty ? (
        <Alert
          type="warning"
          showIcon
          style={{ marginBottom: 16 }}
          message={cabangFilter.emptyMessage}
        />
      ) : null}
      <div className={styles.listToolbar}>
        <Space wrap>
          <CabangFilterSelect
            value={cabangFilter.cabang}
            options={cabangFilter.options}
            loading={cabangFilter.loading}
            disabled={cabangFilter.empty}
            onChange={cabangFilter.setCabang}
          />
          <Input.Search
            allowClear
            placeholder="Cari no. ref, kontrak, nasabah, nopol, merk…"
            style={{ maxWidth: 400 }}
            value={listQ}
            onChange={(e) => setListQ(e.target.value)}
          />
          <Button onClick={resetListFilters} disabled={cabangFilter.empty}>
            Reset
          </Button>
        </Space>
      </div>
      <div className={styles.listPanel}>
        <Table
          rowKey="id"
          loading={loading}
          columns={columns}
          dataSource={filteredRows}
          pagination={{ pageSize: 10, showSizeChanger: true }}
          locale={{ emptyText: 'Belum ada agunan' }}
        />
      </div>
    </SettingPageLayout>
  )
}
