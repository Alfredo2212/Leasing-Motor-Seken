import { useEffect, useMemo, useRef, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import {
  CarOutlined,
  PlusOutlined,
  SaveOutlined,
} from '@ant-design/icons'
import {
  Button,
  Col,
  DatePicker,
  Form,
  Input,
  InputNumber,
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
  createAgunanWithFoto,
  fetchAgunanFotoBlob,
  getAgunan,
  listAgunan,
  updateAgunanWithFoto,
  type AgunanFotoItem,
  type AgunanListItem,
  type AgunanPayload,
} from '../api/agunan'
import { lookupKredit, type KreditListItem } from '../api/kredit'
import { SettingPageLayout } from './setting/SettingPageLayout'
import styles from './AgunanPage.module.css'

const { Text } = Typography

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

export function AgunanPage() {
  const { message } = App.useApp()
  const [searchParams, setSearchParams] = useSearchParams()
  const [mode, setMode] = useState<'list' | 'create' | 'edit'>('list')
  const [rows, setRows] = useState<AgunanListItem[]>([])
  const [loading, setLoading] = useState(false)
  const [saving, setSaving] = useState(false)
  const [listQ, setListQ] = useState('')
  const [editingId, setEditingId] = useState<number | null>(null)
  const [editingStatus, setEditingStatus] = useState<string | null>(null)
  const [kreditOptions, setKreditOptions] = useState<KreditListItem[]>([])
  const [searchingKredit, setSearchingKredit] = useState(false)
  const [selectedKredit, setSelectedKredit] = useState<KreditListItem | null>(null)
  const [existingFoto, setExistingFoto] = useState<AgunanFotoItem[]>([])
  const [existingFotoUrls, setExistingFotoUrls] = useState<
    Record<number, { url: string | null; loading: boolean; error: string | null }>
  >({})
  const [hapusFotoIds, setHapusFotoIds] = useState<number[]>([])
  const [fotoList, setFotoList] = useState<UploadFile[]>([])
  const [form] = Form.useForm<FormValues>()
  const deepLinkTambahHandled = useRef(false)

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
    setKreditOptions([])
    setSelectedKredit(null)
    setEditingId(null)
    setEditingStatus(null)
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

  const openCreate = () => {
    resetFormState()
    setMode('create')
    void searchKredit('')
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

  const openEdit = async (row: AgunanListItem) => {
    try {
      const d = await getAgunan(row.id)
      setEditingId(d.id)
      setEditingStatus(d.status)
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
      setKreditOptions(kreditHint ? [kreditHint] : [])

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
        bpkbTanggalDikeluarkan: d.bpkbTanggalDikeluarkan
          ? dayjs(d.bpkbTanggalDikeluarkan)
          : null,
        bpkbPemilik: d.bpkbPemilik ?? undefined,
        nilaiTaksasi: d.nilaiTaksasi,
        keterangan: d.keterangan ?? undefined,
      })
      setMode('edit')
      void searchKredit(d.noReferensiInternal ?? '')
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

  const persist = async (asDraft: boolean) => {
    try {
      // Draft longgar: tidak pakai validateFields. Complete: cek kredit terkait.
      const values = form.getFieldsValue(true) as FormValues
      if (!asDraft && (values.loanContractId == null || values.loanContractId === undefined)) {
        message.error('Kredit terkait wajib dipilih untuk Simpan (Complete).')
        return
      }
      setSaving(true)
      const payload = buildPayload(values)
      const files = fotoList
        .map((f) => f.originFileObj)
        .filter((f): f is File => f instanceof File)

      const result =
        mode === 'edit' && editingId != null
          ? await updateAgunanWithFoto(editingId, payload, files, hapusFotoIds, asDraft)
          : await createAgunanWithFoto(payload, files, asDraft)

      backToList()
      await load()
      message.success(result.message)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan agunan')
    } finally {
      setSaving(false)
    }
  }

  const onKreditChange = (id: number | null | undefined) => {
    if (id == null) {
      setSelectedKredit(null)
      return
    }
    const found = kreditOptions.find((k) => k.id === id) ?? null
    setSelectedKredit(found)
  }

  const removeExistingFoto = (fotoId: number) => {
    setHapusFotoIds((prev) => (prev.includes(fotoId) ? prev : [...prev, fotoId]))
    setExistingFoto((prev) => prev.filter((f) => f.id !== fotoId))
  }

  const visibleExistingFoto = existingFoto.filter((f) => !hapusFotoIds.includes(f.id))

  const columns: ColumnsType<AgunanListItem> = [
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
      render: (_, row) => (
        <Button type="link" onClick={() => void openEdit(row)}>
          {row.status === 'DRAFT' ? 'Lanjutkan' : 'Edit'}
        </Button>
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
          <Form form={form} layout="vertical" requiredMark="optional">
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
              <Form.Item name="loanContractId" label="Kredit terkait">
                <Select
                  allowClear
                  showSearch
                  filterOption={false}
                  loading={searchingKredit}
                  placeholder="Cari No. Ref / kontrak / CIF / nama (semua status)"
                  onSearch={(q) => void searchKredit(q)}
                  onChange={(v) => onKreditChange(v)}
                  options={kreditOptions.map((k) => ({
                    value: k.id,
                    label: `${k.noReferensiInternal} — ${k.debtorCif ?? '?'} ${k.debtorNama ?? ''} [${k.status}]`,
                  }))}
                />
              </Form.Item>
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
                        <Button
                          className={styles.fotoRemove}
                          size="small"
                          danger
                          onClick={() => removeExistingFoto(f.id)}
                        >
                          Hapus
                        </Button>
                      </div>
                    )
                  })}
                </div>
              )}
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
              <p className={styles.uploadHint}>Format: JPG/PNG. Maks. 2 MB per file.</p>
            </section>

            <div className={styles.stickyBar}>
              <Button onClick={backToList}>Batal</Button>
              <Space>
                <Button
                  htmlType="button"
                  icon={<SaveOutlined />}
                  loading={saving}
                  onClick={() => void persist(true)}
                >
                  Simpan Draft
                </Button>
                <Button
                  htmlType="button"
                  type="primary"
                  icon={<SaveOutlined />}
                  loading={saving}
                  onClick={() => void persist(false)}
                >
                  Simpan
                </Button>
              </Space>
            </div>
          </Form>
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
        <Button type="primary" icon={<PlusOutlined />} onClick={openCreate}>
          Tambah Agunan
        </Button>
      }
    >
      <div className={styles.listToolbar}>
        <Input.Search
          allowClear
          placeholder="Cari no. ref, kontrak, nasabah, nopol, merk…"
          style={{ maxWidth: 400 }}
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
          locale={{ emptyText: 'Belum ada agunan' }}
        />
      </div>
    </SettingPageLayout>
  )
}
