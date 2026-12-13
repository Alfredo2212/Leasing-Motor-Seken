import { useCallback, useEffect, useMemo, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import {
  BankOutlined,
  CheckCircleFilled,
  CloseCircleOutlined,
  FileTextOutlined,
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
  App,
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
  type KreditPayload,
  type LoanBiayaStub,
} from '../api/kredit'
import { listProduk, type Produk } from '../api/master'
import {
  listMasterKreditJenisBiaya,
  type MasterKreditJenisBiaya,
} from '../api/coa'
import { CabangFilterSelect } from '../components/CabangFilterSelect'
import { useCabangFilter } from '../hooks/useCabangFilter'
import { SettingPageLayout } from './setting/SettingPageLayout'
import styles from './KreditPage.module.css'

const { Text } = Typography

type BiayaFormRow = {
  jenisBiayaId?: number | null
  nominal?: number | null
}

type FormValues = {
  debtorId?: number
  productId?: number | null
  tujuanPenggunaan?: string
  hargaKendaraan?: number | null
  uangMuka?: number | null
  plafon?: number | null
  tenorBulan?: number | null
  sukuBungaFlat?: number | null
  tanggalPengajuan?: dayjs.Dayjs | null
  targetPencairan?: dayjs.Dayjs | null
  tanggalMulai?: dayjs.Dayjs | null
  keterangan?: string
  biaya?: BiayaFormRow[]
}

const TUJUAN_OPTIONS = [
  { value: 'Pembelian kendaraan', label: 'Pembelian kendaraan' },
  { value: 'Refinancing', label: 'Refinancing' },
  { value: 'Lainnya', label: 'Lainnya' },
]

function roundRp(n: number): number {
  return Math.round(n)
}

function formatRp(n: number | null | undefined): string {
  if (n == null || Number.isNaN(n)) return '—'
  return `Rp ${n.toLocaleString('id-ID')}`
}

function statusTag(status: string) {
  switch (status) {
    case 'DRAFT_INPUT':
      return <Tag color="gold">Draft</Tag>
    case 'MENUNGGU_OTORISASI_DROPPING':
      return <Tag color="blue">Menunggu otorisasi</Tag>
    case 'ACTIVE':
      return <Tag color="green">Aktif</Tag>
    case 'DITOLAK':
      return <Tag color="red">Tolak</Tag>
    case 'PAID_OFF':
      return <Tag color="purple">Lunas</Tag>
    default:
      return <Tag>{status}</Tag>
  }
}

function ValidMark({ ok }: { ok: boolean }) {
  if (!ok) return null
  return <CheckCircleFilled style={{ color: '#16a34a', marginInlineStart: 6 }} />
}

export function KreditPage() {
  const { message } = App.useApp()
  const navigate = useNavigate()
  const cabangFilter = useCabangFilter()
  const userHome = cabangFilter.scope?.homeBranch ?? null
  const canMutateAtHome = userHome != null && cabangFilter.cabang === userHome
  const canMutateRow = useCallback(
    (row: KreditListItem) =>
      userHome != null && (row.listCabang ?? '').trim() === userHome,
    [userHome],
  )
  const [mode, setMode] = useState<'list' | 'create' | 'edit'>('list')
  const [rows, setRows] = useState<KreditListItem[]>([])
  const [loading, setLoading] = useState(false)
  const [saving, setSaving] = useState(false)
  const [listQ, setListQ] = useState('')
  const [editingId, setEditingId] = useState<number | null>(null)
  const [noRef, setNoRef] = useState<string | null>(null)
  const [lastOtor, setLastOtor] = useState<string | null>(null)
  const [detailSnapshot, setDetailSnapshot] = useState<Kredit | null>(null)
  const [produk, setProduk] = useState<Produk[]>([])
  const [jenisBiaya, setJenisBiaya] = useState<MasterKreditJenisBiaya[]>([])
  const [debtorOptions, setDebtorOptions] = useState<DebiturListItem[]>([])
  const [searchingDebtor, setSearchingDebtor] = useState(false)
  const [selectedDebtor, setSelectedDebtor] = useState<DebiturListItem | null>(null)
  const [form] = Form.useForm<FormValues>()
  const [detailOpen, setDetailOpen] = useState(false)
  const [detail, setDetail] = useState<Kredit | null>(null)

  const watchedProductId = Form.useWatch('productId', form)
  const watchedPlafon = Form.useWatch('plafon', form)
  const watchedTenor = Form.useWatch('tenorBulan', form)
  const watchedBunga = Form.useWatch('sukuBungaFlat', form)
  const watchedHarga = Form.useWatch('hargaKendaraan', form)
  const watchedDp = Form.useWatch('uangMuka', form)
  const watchedDebtor = Form.useWatch('debtorId', form)
  const watchedTanggalMulai = Form.useWatch('tanggalMulai', form)

  const selectedProduk = useMemo(
    () => produk.find((p) => p.id === watchedProductId) ?? null,
    [produk, watchedProductId],
  )

  const angsuranPreview = useMemo(() => {
    const p = typeof watchedPlafon === 'number' ? watchedPlafon : null
    const n = typeof watchedTenor === 'number' ? watchedTenor : null
    const r = typeof watchedBunga === 'number' ? watchedBunga : null
    if (p == null || n == null || r == null || n <= 0) return null
    const pokok = roundRp(p / n)
    const bunga = roundRp((p * r) / 100 / 12)
    return { pokok, bunga, total: pokok + bunga }
  }, [watchedPlafon, watchedTenor, watchedBunga])

  const suggestedPlafon = useMemo(() => {
    if (typeof watchedHarga !== 'number') return null
    const dp = typeof watchedDp === 'number' ? watchedDp : 0
    return Math.max(0, watchedHarga - dp)
  }, [watchedHarga, watchedDp])

  const canDrop = watchedDebtor != null && watchedTanggalMulai != null

  const filteredRows = useMemo(() => {
    const q = listQ.trim().toLowerCase()
    if (!q) return rows
    return rows.filter(
      (r) =>
        r.noReferensiInternal.toLowerCase().includes(q) ||
        (r.debtorCif ?? '').toLowerCase().includes(q) ||
        (r.debtorNama ?? '').toLowerCase().includes(q) ||
        (r.productKode ?? '').toLowerCase().includes(q) ||
        (r.nomorKontrak ?? '').toLowerCase().includes(q) ||
        (r.nomorRekeningKredit ?? '').toLowerCase().includes(q) ||
        r.status.toLowerCase().includes(q),
    )
  }, [rows, listQ])

  const load = async () => {
    if (cabangFilter.empty || cabangFilter.cabang == null) {
      setRows([])
      return
    }
    setLoading(true)
    try {
      setRows(await listKredit(cabangFilter.cabang))
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat kredit')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    if (cabangFilter.loading) return
    void load()
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [cabangFilter.loading, cabangFilter.cabang, cabangFilter.empty])

  useEffect(() => {
    void listProduk()
      .then(setProduk)
      .catch(() => {
        /* dropdown kosong jika tanpa akses */
      })
    void listMasterKreditJenisBiaya({ aktifOnly: true })
      .then(setJenisBiaya)
      .catch(() => {
        /* ignore */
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

  const backToList = () => {
    setMode('list')
    setEditingId(null)
    setNoRef(null)
    setLastOtor(null)
    setDetailSnapshot(null)
    setSelectedDebtor(null)
    form.resetFields()
  }

  const resetFilters = () => {
    cabangFilter.resetCabang()
    setListQ('')
  }

  const openCreate = () => {
    if (!canMutateAtHome) {
      message.warning('Draft baru hanya dari cabang home Anda.')
      return
    }
    setEditingId(null)
    setNoRef(null)
    setLastOtor(null)
    setDetailSnapshot(null)
    setSelectedDebtor(null)
    form.resetFields()
    form.setFieldsValue({
      biaya: [{ jenisBiayaId: null, nominal: null }],
      tanggalPengajuan: dayjs(),
    })
    setDebtorOptions([])
    setMode('create')
    void searchDebtor('')
    void listMasterKreditJenisBiaya({ aktifOnly: true })
      .then(setJenisBiaya)
      .catch(() => {
        /* ignore */
      })
  }

  const mergeJenisBiayaFromDetail = (detail: Kredit) => {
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
  }

  const fillFormFromDetail = (detail: Kredit) => {
    const debtor: DebiturListItem = {
      id: detail.debtorId,
      cif: detail.debtorCif ?? '',
      kodeCabang: '',
      nik: detail.debtorNik ?? '',
      namaLengkap: detail.debtorNama ?? '',
      nomorHandphone: null,
      aktif: true,
      status: 'COMPLETE',
      createdAt: detail.createdAt,
    }
    setSelectedDebtor(debtor)
    setDebtorOptions([debtor])
    mergeJenisBiayaFromDetail(detail)
    form.setFieldsValue({
      debtorId: detail.debtorId,
      productId: detail.productId,
      tujuanPenggunaan: detail.tujuanPenggunaan ?? undefined,
      hargaKendaraan: detail.hargaKendaraan,
      uangMuka: detail.uangMuka,
      plafon: detail.plafon,
      tenorBulan: detail.tenorBulan,
      sukuBungaFlat: detail.sukuBungaFlat,
      tanggalPengajuan: detail.tanggalPengajuan ? dayjs(detail.tanggalPengajuan) : null,
      targetPencairan: detail.targetPencairan ? dayjs(detail.targetPencairan) : null,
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
  }

  const openEdit = async (row: KreditListItem) => {
    if (row.status !== 'DRAFT_INPUT') {
      message.warning('Hanya draft yang bisa diedit. Gunakan Detail untuk melihat.')
      return
    }
    setLoading(true)
    try {
      const detail = await getKredit(row.id)
      setEditingId(detail.id)
      setNoRef(detail.noReferensiInternal)
      setLastOtor(detail.lastOtorKeterangan)
      setDetailSnapshot(detail)
      fillFormFromDetail(detail)
      setMode('edit')
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat detail')
    } finally {
      setLoading(false)
    }
  }

  const openDetail = async (row: KreditListItem) => {
    try {
      setDetail(await getKredit(row.id))
      setDetailOpen(true)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat detail')
    }
  }

  const onProductChange = (productId: number | undefined) => {
    if (productId == null) return
    const p = produk.find((x) => x.id === productId)
    if (!p) return
    const patch: Partial<FormValues> = {}
    if (p.sukuBungaFlatDefault != null) {
      patch.sukuBungaFlat = p.sukuBungaFlatDefault
    }
    if (p.biaya?.length) {
      patch.biaya = p.biaya.map((b) => ({
        jenisBiayaId: b.jenisBiayaId,
        nominal: b.nominalDefault,
      }))
    }
    form.setFieldsValue(patch)
  }

  const onDebtorChange = (id: number | undefined) => {
    const found = debtorOptions.find((d) => d.id === id) ?? null
    setSelectedDebtor(found)
  }

  const buildPayload = (values: FormValues): KreditPayload => {
    if (values.debtorId == null) {
      throw new Error('Nasabah wajib dipilih')
    }
    const biaya: LoanBiayaStub[] = (values.biaya ?? [])
      .filter((b) => b.jenisBiayaId != null)
      .map((b) => ({
        jenisBiayaId: Number(b.jenisBiayaId),
        nominal: Number(b.nominal ?? 0),
      }))
    return {
      debtorId: values.debtorId,
      productId: values.productId ?? null,
      tujuanPenggunaan: values.tujuanPenggunaan?.trim() || null,
      hargaKendaraan: values.hargaKendaraan ?? null,
      uangMuka: values.uangMuka ?? null,
      plafon: values.plafon ?? null,
      tenorBulan: values.tenorBulan ?? null,
      sukuBungaFlat: values.sukuBungaFlat ?? null,
      tanggalPengajuan: values.tanggalPengajuan
        ? values.tanggalPengajuan.format('YYYY-MM-DD')
        : null,
      targetPencairan: values.targetPencairan
        ? values.targetPencairan.format('YYYY-MM-DD')
        : null,
      tanggalMulai: values.tanggalMulai ? values.tanggalMulai.format('YYYY-MM-DD') : null,
      keterangan: values.keterangan?.trim() || null,
      biaya,
    }
  }

  const persist = async (opts: { goDropping?: boolean }) => {
    try {
      const debtorId = form.getFieldValue('debtorId') as number | undefined
      if (debtorId == null) {
        message.warning('Nasabah wajib dipilih untuk menyimpan draft.')
        return
      }
      setSaving(true)
      const values = form.getFieldsValue(true) as FormValues
      const payload = buildPayload(values)
      const result =
        editingId == null
          ? await createKredit(payload)
          : await updateKredit(editingId, payload)
      setEditingId(result.data.id)
      setNoRef(result.data.noReferensiInternal)
      setDetailSnapshot(result.data)
      setMode('edit')

      if (opts.goDropping) {
        message.success(result.message)
        navigate('/proses/dropping')
        return
      }
      backToList()
      await load()
      message.success(result.message)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan kredit')
    } finally {
      setSaving(false)
    }
  }

  const onSimpanDraft = () => void persist({})
  const onSimpanKeDropping = () => {
    if (!canDrop) {
      message.warning(
        'Lengkapi nasabah dan tanggal mulai/JT pertama sebelum ke Dropping.',
      )
      return
    }
    void persist({ goDropping: true })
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
    { title: 'No. Ref', dataIndex: 'noReferensiInternal', key: 'ref', width: 140 },
    {
      title: 'Nasabah',
      key: 'nasabah',
      render: (_, r) => `${r.debtorCif ?? '-'} — ${r.debtorNama ?? '-'}`,
    },
    {
      title: 'Produk',
      dataIndex: 'productKode',
      key: 'produk',
      width: 100,
      render: (v) => v ?? '-',
    },
    {
      title: 'Status',
      dataIndex: 'status',
      key: 'status',
      width: 150,
      render: (s: string) => statusTag(s),
    },
    {
      title: 'No. Kontrak',
      dataIndex: 'nomorKontrak',
      key: 'nomorKontrak',
      render: (v: string | null) => v ?? '-',
    },
    {
      title: 'Plafon',
      dataIndex: 'plafon',
      key: 'plafon',
      width: 120,
      render: (v: number | null) => (v == null ? '-' : v.toLocaleString('id-ID')),
    },
    {
      title: 'Tenor',
      dataIndex: 'tenorBulan',
      key: 'tenor',
      width: 80,
      render: (v) => (v == null ? '-' : `${v} bln`),
    },
    {
      title: 'Aksi',
      key: 'aksi',
      width: 260,
      render: (_, row) => (
        <Space size="small" wrap>
          <Button type="link" onClick={() => void openDetail(row)}>
            Detail
          </Button>
          {row.status === 'DRAFT_INPUT' && canMutateRow(row) && (
            <>
              <Button type="link" onClick={() => void openEdit(row)}>
                Lanjutkan
              </Button>
              <Button type="link" onClick={() => navigate('/proses/dropping')}>
                Dropping
              </Button>
              <Button type="link" danger onClick={() => onDelete(row)}>
                Hapus
              </Button>
            </>
          )}
        </Space>
      ),
    },
  ]

  if (mode === 'create' || mode === 'edit') {
    const pageTitle =
      mode === 'edit'
        ? `Edit Draft Kredit — ${noRef ?? ''}`
        : 'Input Data Kredit'

    return (
      <SettingPageLayout
        crumbs={[
          { label: 'Dashboard', to: '/' },
          // Parent menu: dulu "Proses Pinjam" → "Admin Kredit"
          { label: 'Admin Kredit' },
          { label: 'Kredit', to: '/proses/kredit' },
          { label: mode === 'edit' ? 'Edit Draft' : 'Input Data Kredit' },
        ]}
        title={pageTitle}
        description="Catat kontrak kredit kendaraan (bunga flat) yang sudah diputus di luar sistem. Simpan draft, lalu ajukan dropping di menu Dropping."
        icon={<FileTextOutlined />}
        showDate
      >
        <div className={styles.wizardBody}>
          {lastOtor && (
            <Alert
              type="warning"
              showIcon
              style={{ marginBottom: 16 }}
              message={`Keterangan Otorisasi: ${lastOtor}`}
            />
          )}

          <Form form={form} layout="vertical" requiredMark="optional">
            <div className={styles.panel} style={{ marginBottom: 16 }}>
              <h3 className={styles.cardTitle}>Data Nasabah</h3>
              <div className={styles.jenisBadge}>Jenis Nasabah: Perorangan</div>
              <Row gutter={16}>
                <Col xs={24} md={12} lg={10}>
                  <Form.Item
                    name="debtorId"
                    label="Cari Nasabah"
                    rules={[{ required: true, message: 'Nasabah wajib dipilih' }]}
                  >
                    <Select
                      showSearch
                      filterOption={false}
                      loading={searchingDebtor}
                      placeholder="Cari CIF / NIK / nama (aktif & lengkap saja)"
                      onSearch={(q) => void searchDebtor(q)}
                      onChange={(v) => onDebtorChange(v as number | undefined)}
                      options={debtorOptions.map((d) => ({
                        value: d.id,
                        label: `${d.cif} — ${d.namaLengkap} (${d.nik})`,
                      }))}
                      notFoundContent={
                        searchingDebtor ? 'Mencari…' : 'Nasabah tidak ditemukan / masih draft'
                      }
                    />
                  </Form.Item>
                </Col>
                <Col xs={24} md={12} lg={14}>
                  <div className={styles.readonlyBox}>
                    <Row gutter={[12, 8]}>
                      <Col span={8}>
                        <div className={styles.muted}>No. CIF</div>
                        <Text strong>{selectedDebtor?.cif || '—'}</Text>
                      </Col>
                      <Col span={8}>
                        <div className={styles.muted}>Nama Nasabah</div>
                        <Text strong>{selectedDebtor?.namaLengkap || '—'}</Text>
                      </Col>
                      <Col span={8}>
                        <div className={styles.muted}>NIK</div>
                        <Text strong>{selectedDebtor?.nik || '—'}</Text>
                      </Col>
                    </Row>
                  </div>
                </Col>
              </Row>
              {mode === 'edit' && noRef && (
                <Text type="secondary">No. Referensi Internal: {noRef}</Text>
              )}
            </div>

            <div className={styles.grid3}>
              <section className={styles.card}>
                <h3 className={styles.cardTitle}>Detail Pengajuan Kredit</h3>
                <Form.Item name="productId" label="Produk Kredit">
                  <Select
                    allowClear
                    placeholder="Pilih produk"
                    options={produk
                      .filter((p) => p.aktif)
                      .map((p) => ({ value: p.id, label: `${p.kode} — ${p.nama}` }))}
                    onChange={(v) => onProductChange(v as number | undefined)}
                  />
                </Form.Item>
                <Form.Item name="tujuanPenggunaan" label="Tujuan Penggunaan">
                  <Select allowClear options={TUJUAN_OPTIONS} placeholder="Pilih / ketik" />
                </Form.Item>
                <Form.Item
                  name="hargaKendaraan"
                  label="Harga Kendaraan"
                >
                  <InputNumber
                    min={0}
                    style={{ width: '100%' }}
                    formatter={(v) => `${v}`.replace(/\B(?=(\d{3})+(?!\d))/g, '.')}
                    parser={(v) => Number((v ?? '').replace(/\./g, '')) as unknown as 0}
                    addonBefore="Rp"
                  />
                </Form.Item>
                <Form.Item name="uangMuka" label="Uang Muka (DP)">
                  <InputNumber
                    min={0}
                    style={{ width: '100%' }}
                    formatter={(v) => `${v}`.replace(/\B(?=(\d{3})+(?!\d))/g, '.')}
                    parser={(v) => Number((v ?? '').replace(/\./g, '')) as unknown as 0}
                    addonBefore="Rp"
                  />
                </Form.Item>
                {suggestedPlafon != null && (
                  <p className={styles.muted}>
                    Saran plafon (Harga − DP): {formatRp(suggestedPlafon)}
                    {typeof watchedPlafon !== 'number' && (
                      <>
                        {' · '}
                        <Button
                          type="link"
                          size="small"
                          style={{ padding: 0, height: 'auto' }}
                          onClick={() => form.setFieldsValue({ plafon: suggestedPlafon })}
                        >
                          Pakai saran
                        </Button>
                      </>
                    )}
                  </p>
                )}
                <Form.Item
                  name="plafon"
                  label={
                    <span>
                      Plafon Kredit <ValidMark ok={typeof watchedPlafon === 'number' && watchedPlafon > 0} />
                    </span>
                  }
                >
                  <InputNumber
                    min={0}
                    style={{ width: '100%' }}
                    formatter={(v) => `${v}`.replace(/\B(?=(\d{3})+(?!\d))/g, '.')}
                    parser={(v) => Number((v ?? '').replace(/\./g, '')) as unknown as 0}
                    addonBefore="Rp"
                  />
                </Form.Item>
              </section>

              <section className={styles.card}>
                <h3 className={styles.cardTitle}>Tenor & Bunga</h3>
                <Form.Item label="Metode Perhitungan Bunga">
                  <Input value="Flat" disabled />
                </Form.Item>
                <Form.Item
                  name="tenorBulan"
                  label={
                    <span>
                      Jangka Waktu{' '}
                      <ValidMark ok={typeof watchedTenor === 'number' && watchedTenor > 0} />
                    </span>
                  }
                >
                  <InputNumber min={1} style={{ width: '100%' }} addonAfter="Bulan" />
                </Form.Item>
                <Form.Item
                  name="sukuBungaFlat"
                  label={
                    <span>
                      Suku Bunga Flat{' '}
                      <ValidMark ok={typeof watchedBunga === 'number' && watchedBunga >= 0} />
                    </span>
                  }
                  tooltip="% per tahun (p.a.)"
                >
                  <InputNumber min={0} step={0.1} style={{ width: '100%' }} addonAfter="% p.a." />
                </Form.Item>
                <Form.Item label="Angsuran (preview)">
                  <Input
                    disabled
                    value={
                      angsuranPreview
                        ? formatRp(angsuranPreview.total)
                        : 'Isi plafon, tenor, dan bunga'
                    }
                  />
                </Form.Item>
                {angsuranPreview && (
                  <p className={styles.muted}>
                    Pokok {formatRp(angsuranPreview.pokok)} + bunga{' '}
                    {formatRp(angsuranPreview.bunga)} / bulan (flat §13; belum disimpan ke jadwal)
                  </p>
                )}
                <Form.Item name="tanggalPengajuan" label="Tanggal Pengajuan">
                  <DatePicker style={{ width: '100%' }} format="DD/MM/YYYY" />
                </Form.Item>
                <Form.Item name="targetPencairan" label="Target Pencairan">
                  <DatePicker style={{ width: '100%' }} format="DD/MM/YYYY" />
                </Form.Item>
                <Form.Item
                  name="tanggalMulai"
                  label={
                    <span>
                      Tanggal Mulai / JT Pertama{' '}
                      <ValidMark ok={watchedTanggalMulai != null} />
                    </span>
                  }
                  tooltip="Wajib sebelum Ajukan Dropping — acuan generate jadwal"
                >
                  <DatePicker style={{ width: '100%' }} format="DD/MM/YYYY" />
                </Form.Item>
              </section>

              <aside className={styles.card}>
                <h3 className={styles.cardTitle}>Informasi Produk</h3>
                {selectedProduk ? (
                  <ul className={styles.infoList}>
                    <li className={styles.infoRow}>
                      <span className={styles.infoLabel}>Kode</span>
                      <span className={styles.infoValue}>{selectedProduk.kode}</span>
                    </li>
                    <li className={styles.infoRow}>
                      <span className={styles.infoLabel}>Nama</span>
                      <span className={styles.infoValue}>{selectedProduk.nama}</span>
                    </li>
                    <li className={styles.infoRow}>
                      <span className={styles.infoLabel}>Bunga default</span>
                      <span className={styles.infoValue}>
                        {selectedProduk.sukuBungaFlatDefault != null
                          ? `${selectedProduk.sukuBungaFlatDefault} % p.a.`
                          : '—'}
                      </span>
                    </li>
                    <li className={styles.infoRow}>
                      <span className={styles.infoLabel}>Jenis biaya default</span>
                      <span className={styles.infoValue}>
                        {selectedProduk.biaya?.length
                          ? `${selectedProduk.biaya.length} item`
                          : '—'}
                      </span>
                    </li>
                  </ul>
                ) : (
                  <p className={styles.muted}>Pilih produk untuk melihat ringkasan ketentuan.</p>
                )}

                <div className={styles.validCard} style={{ marginTop: 16 }}>
                  <p className={styles.validTitle}>Validasi cepat</p>
                  <ul className={styles.validList}>
                    <li
                      className={`${styles.validItem} ${watchedDebtor ? '' : styles.validItemMuted}`}
                    >
                      {watchedDebtor ? '✓' : '○'} Nasabah terpilih
                    </li>
                    <li
                      className={`${styles.validItem} ${
                        typeof watchedPlafon === 'number' ? '' : styles.validItemMuted
                      }`}
                    >
                      {typeof watchedPlafon === 'number' ? '✓' : '○'} Plafon terisi
                    </li>
                    <li
                      className={`${styles.validItem} ${
                        watchedTanggalMulai ? '' : styles.validItemWarn
                      }`}
                    >
                      {watchedTanggalMulai ? '✓' : '!'} Tanggal mulai / JT pertama
                    </li>
                    {detailSnapshot?.ltvPercent != null && (
                      <li
                        className={`${styles.validItem} ${
                          detailSnapshot.ltvOver90 ? styles.validItemWarn : ''
                        }`}
                      >
                        LTV {detailSnapshot.ltvPercent.toLocaleString('id-ID')}%
                        {detailSnapshot.ltvOver90 ? ' (> 90%)' : ''}
                      </li>
                    )}
                  </ul>
                </div>
              </aside>
            </div>

            <div className={styles.panel} style={{ marginTop: 16 }}>
              <h3 className={styles.cardTitle}>Biaya</h3>
              <p className={styles.muted}>
                Pilih jenis dari Master Kredit + nominal. Mapping Pair 1/2 di Master → Master Kredit.
                Biaya tidak mengubah rumus angsuran flat.
              </p>
              <Form.List name="biaya">
                {(fields, { add, remove }) => (
                  <>
                    {fields.map((field) => (
                      <div key={field.key} className={styles.biayaRow}>
                        <Form.Item
                          {...field}
                          name={[field.name, 'jenisBiayaId']}
                          style={{ marginBottom: 0, flex: '1 1 260px' }}
                        >
                          <Select
                            allowClear
                            placeholder="Jenis biaya"
                            options={jenisBiaya.map((j) => ({
                              value: j.id,
                              label: `${j.nama}${j.mappingLengkap ? '' : ' (COA belum lengkap)'}`,
                            }))}
                          />
                        </Form.Item>
                        <Form.Item
                          {...field}
                          name={[field.name, 'nominal']}
                          style={{ marginBottom: 0, width: 180 }}
                        >
                          <InputNumber min={0} placeholder="Nominal" style={{ width: '100%' }} addonBefore="Rp" />
                        </Form.Item>
                        <Button type="link" danger onClick={() => remove(field.name)}>
                          Hapus
                        </Button>
                      </div>
                    ))}
                    <Button type="dashed" onClick={() => add()} block icon={<PlusOutlined />}>
                      Tambah baris biaya
                    </Button>
                  </>
                )}
              </Form.List>
            </div>

            <div className={styles.panel}>
              <h3 className={styles.cardTitle}>Catatan</h3>
              <Row gutter={16}>
                <Col xs={24} lg={14}>
                  <Form.Item name="keterangan" label="Keterangan / Catatan">
                    <Input.TextArea rows={4} maxLength={500} showCount placeholder="Catatan bebas…" />
                  </Form.Item>
                </Col>
                <Col xs={24} lg={10}>
                  <div className={styles.readonlyBox}>
                    <div>Data nasabah sudah lengkap</div>
                    <div style={{ marginTop: 8 }}>Plafon dan jangka waktu sesuai putusan</div>
                  </div>
                </Col>
              </Row>
            </div>

            <div className={styles.stickyBar}>
              <Button icon={<CloseCircleOutlined />} onClick={backToList}>
                Batal
              </Button>
              <Space wrap>
                <Button
                  htmlType="button"
                  icon={<SaveOutlined />}
                  loading={saving}
                  onClick={onSimpanDraft}
                >
                  Simpan Draft
                </Button>
                <Button
                  htmlType="button"
                  type="primary"
                  loading={saving}
                  disabled={!canDrop}
                  onClick={onSimpanKeDropping}
                  title={
                    canDrop
                      ? 'Simpan lalu buka menu Dropping'
                      : 'Lengkapi nasabah dan tanggal mulai/JT pertama'
                  }
                >
                  Simpan & ke Dropping
                </Button>
              </Space>
            </div>
          </Form>
        </div>
      </SettingPageLayout>
    )
  }

  return (
    <>
      <SettingPageLayout
        // Parent menu: dulu "Proses Pinjam" → "Admin Kredit"
        crumbs={[{ label: 'Dashboard', to: '/' }, { label: 'Admin Kredit' }, { label: 'Kredit' }]}
        title="Data Kredit"
        description="Draft kontrak → Dropping → Setuju (ACTIVE + nomor kontrak / rekening). Nasabah draft tidak muncul di lookup."
        icon={<BankOutlined />}
        actions={
          canMutateAtHome ? (
            <Button type="primary" icon={<PlusOutlined />} onClick={openCreate}>
              Draft Baru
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
              placeholder="Cari no. ref, CIF, nama, produk, kontrak…"
              style={{ maxWidth: 400 }}
              value={listQ}
              onChange={(e) => setListQ(e.target.value)}
            />
            <Button onClick={resetFilters} disabled={cabangFilter.empty}>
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
            scroll={{ x: 960 }}
          />
        </div>
      </SettingPageLayout>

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
              {statusTag(detail.status)}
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
              <Text strong>Produk: </Text>
              <Text>
                {detail.productKode
                  ? `${detail.productKode} — ${detail.productNama ?? ''}`
                  : '—'}
              </Text>
            </div>
            <div>
              <Text strong>Plafon: </Text>
              <Text>{formatRp(detail.plafon)}</Text>
              <Text type="secondary">
                {' '}
                | Tenor {detail.tenorBulan ?? '—'} bln | Bunga {detail.sukuBungaFlat ?? '—'}% p.a.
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
            <Text strong style={{ marginBottom: 0 }}>
              Daftar Agunan
            </Text>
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
    </>
  )
}
