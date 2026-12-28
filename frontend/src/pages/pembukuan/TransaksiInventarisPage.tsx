import { useCallback, useEffect, useMemo, useState } from 'react'
import { App, Button, Form, Input, Space, Tabs, Typography } from 'antd'
import { useAuth } from '../../auth/AuthContext'
import { listKandidat, type OtorisasiKandidat } from '../../api/otorisasi'
import {
  createInventaris,
  getInventarisByNomor,
  getInventarisInduk,
  listInventarisLeafOptions,
  listInventarisPair1DebetOptions,
  previewInventaris,
  settleInventaris,
  type AmorFlatPreviewResponse,
  type CoaNode,
  type InventarisInduk,
  type InventarisJenis,
  type InventarisPengaturanResponse,
} from '../../api/pembukuanAmor'
import {
  AmorFlatTransaksiForm,
  type AmorFlatFormValues,
} from '../../components/pembukuan/AmorFlatTransaksiForm'
import {
  AmorFlatPreviewModal,
  type AmorScheduleData,
} from '../../components/pembukuan/AmorFlatPreviewModal'
import {
  OtorisasiRequestModal,
  type OtorisasiRequestSubmitValues,
} from '../../components/otorisasi/OtorisasiRequestModal'
import { PrintValidasiModal } from '../../printValidasi/PrintValidasiModal'
import { usePrintValidasi } from '../../printValidasi/usePrintValidasi'
import type { PrintValidasiHeader } from '../../printValidasi/types'
import { formatRp } from '../../utils/formatMoney'

const { Title, Paragraph, Text } = Typography

function jenisLabel(jenis: InventarisJenis) {
  return jenis === 'BERWUJUD' ? 'Berwujud' : 'Tidak Berwujud'
}

function needsOtor(limit: number | null | undefined, nominal: number): boolean {
  if (limit == null) return true
  return nominal > limit
}

function ensureCoaOption(
  options: CoaNode[],
  id: number | null | undefined,
  kode: string | null | undefined,
  nama: string | null | undefined,
): CoaNode[] {
  if (id == null) return options
  if (options.some((o) => o.id === id)) return options
  return [
    ...options,
    {
      id,
      kode: kode?.trim() || String(id),
      nama: nama?.trim() || `COA #${id}`,
      keterangan: null,
      level: 0,
      parentId: null,
      rootLocked: false,
      amortisasi: false,
      coaLabaRugi: false,
      coaLabaRugiTahunLalu: false,
      transaksiSaldoNol: false,
      rak: false,
      rakKodeCabang: null,
      khasanah: false,
      khasanahLocked: false,
      usedFlag: true,
      aktif: true,
    },
  ]
}

function toLiveScheduleData(res: InventarisPengaturanResponse): AmorScheduleData {
  return {
    tanggalSet: res.tanggalSet,
    amorMulai: res.amorMulai,
    modeAmor: res.modeAmor,
    nominal: res.nominal,
    jangkaWaktuBulan: res.jangkaWaktuBulan,
    totalJadwal: res.totalJadwal,
    seimbang: res.seimbang,
    penyisihanAsetAktif: res.penyisihanAsetAktif,
    coaPair1DebetId: res.coaPair1DebetId,
    coaPair1KreditId: res.coaPair1KreditId,
    coaPair2DebetId: res.coaPair2DebetId,
    coaPair2KreditId: res.coaPair2KreditId,
    bulanKe: res.bulanKe,
    sudahDiamor: res.sudahDiamor,
    sisa: res.sisa,
    jadwal: res.jadwal.map((r) => ({
      noBulan: r.noBulan,
      tglJatuhTempo: r.tglJatuhTempo,
      nominal: r.nominal,
      status: r.status,
      postedAt: r.postedAt,
      journalEntryId: r.journalEntryId,
    })),
  }
}

/**
 * Transaksi Inventaris — tabs Berwujud / Tidak Berwujud.
 * Create (nomor kosong) + mode pengaturan by nomor AKTIF + penyelesaian langsung SELESAI.
 */
export function TransaksiInventarisPage() {
  const { message, modal } = App.useApp()
  const { user } = useAuth()
  const printValidasi = usePrintValidasi()
  const limitInventaris = user?.limits?.limitInventaris ?? null

  const [jenis, setJenis] = useState<InventarisJenis>('BERWUJUD')
  const [induk, setInduk] = useState<InventarisInduk | null>(null)
  const [pair1DebetOptions, setPair1DebetOptions] = useState<CoaNode[]>([])
  const [leafOptions, setLeafOptions] = useState<CoaNode[]>([])
  const [optionsLoading, setOptionsLoading] = useState(false)
  const [coaGateError, setCoaGateError] = useState<string | null>(null)

  const [form] = Form.useForm<AmorFlatFormValues>()
  const [saving, setSaving] = useState(false)
  const [otorOpen, setOtorOpen] = useState(false)
  const [kandidat, setKandidat] = useState<OtorisasiKandidat[]>([])
  const [pendingValues, setPendingValues] = useState<AmorFlatFormValues | null>(null)

  const [previewOpen, setPreviewOpen] = useState(false)
  const [previewLoading, setPreviewLoading] = useState(false)
  const [previewData, setPreviewData] = useState<AmorFlatPreviewResponse | AmorScheduleData | null>(
    null,
  )
  const [previewKeterangan, setPreviewKeterangan] = useState<string | null>(null)
  const [previewMode, setPreviewMode] = useState<'preview' | 'live'>('preview')

  const [nomorInput, setNomorInput] = useState('')
  const [lookupLoading, setLookupLoading] = useState(false)
  const [pengaturan, setPengaturan] = useState<InventarisPengaturanResponse | null>(null)
  const [penyelesaianLoading, setPenyelesaianLoading] = useState(false)

  const isPengaturan = pengaturan != null

  const masterLengkap =
    jenis === 'BERWUJUD' ? Boolean(induk?.berwujudLengkap) : Boolean(induk?.tidakBerwujudLengkap)

  const masterIncomplete = !masterLengkap || coaGateError === 'COA Belum diatur'

  const masterAlertMessage = masterIncomplete
    ? `COA Belum diatur — atur induk ${jenisLabel(jenis)} di Master Pembukuan → Inventaris sebelum transaksi.`
    : `COA ${jenisLabel(jenis)} siap — Pair 1 Debet di bawah induk Master; Pair 1 Kredit / Pair 2 bebas (kecuali Master Transaksi).`

  const coaLabels = useMemo(() => {
    const map = new Map<number, string>()
    for (const n of [...pair1DebetOptions, ...leafOptions]) {
      map.set(n.id, `${n.kode} — ${n.nama}`)
    }
    return map
  }, [pair1DebetOptions, leafOptions])

  const clearPengaturanMode = useCallback(() => {
    setPengaturan(null)
    form.resetFields()
    form.setFieldsValue({ amorMulai: 'AKHIR_BULAN_INI', keteranganPenyelesaian: undefined })
  }, [form])

  const loadForJenis = useCallback(
    async (activeJenis: InventarisJenis) => {
      setOptionsLoading(true)
      setCoaGateError(null)
      try {
        const indukData = await getInventarisInduk()
        setInduk(indukData)
        const lengkap =
          activeJenis === 'BERWUJUD'
            ? indukData.berwujudLengkap
            : indukData.tidakBerwujudLengkap
        if (!lengkap) {
          setPair1DebetOptions([])
          setLeafOptions([])
          return
        }
        const [pair1, leaves] = await Promise.all([
          listInventarisPair1DebetOptions(activeJenis),
          listInventarisLeafOptions(),
        ])
        setPair1DebetOptions(pair1)
        setLeafOptions(leaves)
      } catch (err) {
        const msg = err instanceof Error ? err.message : 'Gagal memuat opsi COA'
        setPair1DebetOptions([])
        setLeafOptions([])
        if (msg === 'COA Belum diatur') {
          setCoaGateError(msg)
        } else {
          message.error(msg)
        }
      } finally {
        setOptionsLoading(false)
      }
    },
    [message],
  )

  useEffect(() => {
    printValidasi.discard()
    setNomorInput('')
    clearPengaturanMode()
    void loadForJenis(jenis)
    // Ganti tab = aksi baru; kesempatan cetak hangus.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [jenis, clearPengaturanMode, loadForJenis])

  const offerPrintIfPosted = (
    status: string,
    header: PrintValidasiHeader | null | undefined,
    postedStatus: 'AKTIF' | 'SELESAI',
  ) => {
    if (status !== postedStatus) {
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

  const applyPengaturan = (res: InventarisPengaturanResponse) => {
    setPengaturan(res)
    setPair1DebetOptions((prev) =>
      ensureCoaOption(prev, res.coaPair1DebetId, res.coaPair1DebetKode, res.coaPair1DebetNama),
    )
    setLeafOptions((prev) => {
      let next = prev
      next = ensureCoaOption(
        next,
        res.coaPair1KreditId,
        res.coaPair1KreditKode,
        res.coaPair1KreditNama,
      )
      next = ensureCoaOption(next, res.coaPair2DebetId, res.coaPair2DebetKode, res.coaPair2DebetNama)
      next = ensureCoaOption(
        next,
        res.coaPair2KreditId,
        res.coaPair2KreditKode,
        res.coaPair2KreditNama,
      )
      return next
    })
    form.setFieldsValue({
      keterangan: res.keterangan,
      nominal: res.nominal,
      jangkaWaktuBulan: res.jangkaWaktuBulan,
      amorMulai: res.amorMulai,
      coaPair1DebetId: res.coaPair1DebetId,
      coaPair1KreditId: res.coaPair1KreditId,
      coaPair2DebetId: res.coaPair2DebetId,
      coaPair2KreditId: res.coaPair2KreditId,
      keteranganPenyelesaian: undefined,
    })
    setNomorInput(res.nomorInventaris)
  }

  const lookupByNomor = async () => {
    printValidasi.discard()
    const nomor = nomorInput.trim()
    if (!nomor) {
      clearPengaturanMode()
      return
    }
    setLookupLoading(true)
    try {
      const res = await getInventarisByNomor(nomor, jenis)
      applyPengaturan(res)
      message.success(`Inventaris ${res.nomorInventaris} dimuat (mode pengaturan).`)
    } catch (err) {
      setPengaturan(null)
      message.error(err instanceof Error ? err.message : 'Gagal memuat inventaris')
    } finally {
      setLookupLoading(false)
    }
  }

  const onNomorChange = (value: string) => {
    setNomorInput(value)
    if (!value.trim() && pengaturan) {
      printValidasi.discard()
      clearPengaturanMode()
    }
  }

  const buildPayload = (values: AmorFlatFormValues) => ({
    jenis,
    keterangan: values.keterangan.trim(),
    nominal: values.nominal,
    jangkaWaktuBulan: values.jangkaWaktuBulan,
    amorMulai: values.amorMulai,
    coaPair1DebetId: values.coaPair1DebetId,
    coaPair1KreditId: values.coaPair1KreditId,
    coaPair2DebetId: values.coaPair2DebetId,
    coaPair2KreditId: values.coaPair2KreditId,
  })

  const resetFormAfterSuccess = () => {
    setNomorInput('')
    clearPengaturanMode()
  }

  const onPreview = async () => {
    if (pengaturan) {
      setPreviewMode('live')
      setPreviewOpen(true)
      setPreviewLoading(false)
      setPreviewData(toLiveScheduleData(pengaturan))
      setPreviewKeterangan(pengaturan.keterangan)
      return
    }
    try {
      const values = await form.validateFields([
        'keterangan',
        'nominal',
        'jangkaWaktuBulan',
        'amorMulai',
        'coaPair1DebetId',
        'coaPair1KreditId',
        'coaPair2DebetId',
        'coaPair2KreditId',
      ])
      setPreviewLoading(true)
      setPreviewOpen(true)
      setPreviewData(null)
      setPreviewMode('preview')
      const res = await previewInventaris(buildPayload(values))
      setPreviewData(res)
      setPreviewKeterangan(values.keterangan.trim())
    } catch (err) {
      if (err instanceof Error && 'errorFields' in err) {
        return
      }
      setPreviewOpen(false)
      message.error(err instanceof Error ? err.message : 'Gagal memuat preview')
    } finally {
      setPreviewLoading(false)
    }
  }

  const openOtorWindow = async (values: AmorFlatFormValues) => {
    printValidasi.discard()
    try {
      const list = await listKandidat('OTOR_TRANSAKSI', values.nominal, 'INVENTARIS')
      setKandidat(list)
      setPendingValues(values)
      setOtorOpen(true)
      if (list.length === 0) {
        message.warning('Tidak ada tukang otor dengan limit Inventaris mencukupi.')
      } else {
        message.info('Nominal melebihi limit transaksi. Pilih tukang otor.')
      }
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat kandidat otor')
    }
  }

  const onSubmit = async () => {
    if (isPengaturan) {
      message.warning('Mode pengaturan — simpan/otorisasi dinonaktifkan. Gunakan Penyelesaian.')
      return
    }
    try {
      const values = await form.validateFields([
        'keterangan',
        'nominal',
        'jangkaWaktuBulan',
        'amorMulai',
        'coaPair1DebetId',
        'coaPair1KreditId',
        'coaPair2DebetId',
        'coaPair2KreditId',
      ])
      printValidasi.discard()
      if (needsOtor(limitInventaris, values.nominal)) {
        await openOtorWindow(values)
        return
      }
      setSaving(true)
      const res = await createInventaris(buildPayload(values))
      message.success(res.message)
      offerPrintIfPosted(res.status, res.printValidasi, 'AKTIF')
      resetFormAfterSuccess()
    } catch (err) {
      if (err instanceof Error && 'errorFields' in err) return
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan Inventaris')
    } finally {
      setSaving(false)
    }
  }

  const submitWithOtor = async (
    jalur: 'REMOTE' | 'MEJA',
    v: OtorisasiRequestSubmitValues,
  ) => {
    if (!pendingValues || isPengaturan) return
    printValidasi.discard()
    try {
      setSaving(true)
      const res = await createInventaris({
        ...buildPayload(pendingValues),
        assigneeUserId: v.assigneeUserId,
        jalur,
        password: v.password,
      })
      message.success(res.message)
      setOtorOpen(false)
      setPendingValues(null)
      offerPrintIfPosted(res.status, res.printValidasi, 'AKTIF')
      resetFormAfterSuccess()
    } catch (err) {
      if (err instanceof Error) message.error(err.message)
    } finally {
      setSaving(false)
    }
  }

  const onPenyelesaian = async () => {
    if (!pengaturan) return
    printValidasi.discard()
    try {
      await form.validateFields(['keteranganPenyelesaian'])
    } catch {
      return
    }
    const ket = String(form.getFieldValue('keteranganPenyelesaian') ?? '').trim()
    modal.confirm({
      title: 'Konfirmasi penyelesaian inventaris',
      content: (
        <div>
          <Paragraph style={{ marginBottom: 8 }}>
            Nomor <Text strong>{pengaturan.nomorInventaris}</Text> —{' '}
            {jenisLabel(pengaturan.jenis as InventarisJenis)}. Nominal {formatRp(pengaturan.nominal)}.
          </Paragraph>
          <Paragraph type="secondary" style={{ marginBottom: 8 }}>
            Keterangan penyelesaian: {ket}
          </Paragraph>
          <Paragraph type="secondary" style={{ marginBottom: 0 }}>
            Jurnal penyelesaian akan diposting dengan tanggal sistem bisnis. Status menjadi SELESAI
            (tanpa otorisasi). Sisa jadwal PENDING dibatalkan. Tindakan ini tidak dapat diulang.
          </Paragraph>
        </div>
      ),
      okText: 'Ya, selesaikan',
      cancelText: 'Batal',
      okButtonProps: { danger: true },
      onOk: async () => {
        setPenyelesaianLoading(true)
        try {
          const res = await settleInventaris({
            nomorInventaris: pengaturan.nomorInventaris,
            jenis,
            keteranganPenyelesaian: ket,
          })
          message.success(res.message)
          offerPrintIfPosted(res.status, res.printValidasi, 'SELESAI')
          form.resetFields()
          resetFormAfterSuccess()
        } catch (err) {
          message.error(err instanceof Error ? err.message : 'Gagal menyelesaikan inventaris')
          throw err
        } finally {
          setPenyelesaianLoading(false)
        }
      },
    })
  }

  return (
    <div>
      <div
        style={{
          display: 'flex',
          flexWrap: 'wrap',
          alignItems: 'flex-start',
          justifyContent: 'space-between',
          gap: 16,
          marginBottom: 8,
        }}
      >
        <div style={{ flex: '1 1 280px', minWidth: 0 }}>
          <Title level={3} style={{ marginTop: 0, marginBottom: 8 }}>
            Transaksi Inventaris
          </Title>
          <Paragraph type="secondary" style={{ marginBottom: 0 }}>
            Catat inventaris berwujud / tidak berwujud dengan amortisasi flat. Limit Inventaris Anda:{' '}
            {limitInventaris == null ? 'kosong (semua wajib otor)' : formatRp(limitInventaris)}
          </Paragraph>
        </div>
        <div style={{ flex: '0 0 auto', width: 'min(280px, 100%)' }}>
          <Text type="secondary" style={{ display: 'block', marginBottom: 4 }}>
            Nomor inventaris
          </Text>
          <Space.Compact style={{ width: '100%' }}>
            <Input
              allowClear
              value={nomorInput}
              onChange={(e) => onNomorChange(e.target.value)}
              onPressEnter={() => void lookupByNomor()}
              placeholder="INV00001 — kosong = buat baru"
              disabled={lookupLoading}
            />
            <Button loading={lookupLoading} onClick={() => void lookupByNomor()}>
              Cari
            </Button>
          </Space.Compact>
          <Text type="secondary" style={{ fontSize: 12 }}>
            Isi nomor AKTIF untuk mode pengaturan / penyelesaian
          </Text>
        </div>
      </div>

      <Tabs
        activeKey={jenis}
        onChange={(key) => setJenis(key as InventarisJenis)}
        items={[
          { key: 'BERWUJUD', label: 'Berwujud' },
          { key: 'TIDAK_BERWUJUD', label: 'Tidak Berwujud' },
        ]}
        style={{ marginBottom: 8 }}
      />

      <AmorFlatTransaksiForm
        form={form}
        pair1DebetOptions={pair1DebetOptions}
        leafOptions={leafOptions}
        optionsLoading={optionsLoading}
        masterIncomplete={masterIncomplete}
        masterAlertMessage={masterAlertMessage}
        previewLoading={previewLoading}
        submitLoading={saving}
        minNominal={2}
        mode={isPengaturan ? 'pengaturan' : 'create'}
        penyelesaianLoading={penyelesaianLoading}
        onPreview={() => void onPreview()}
        onSubmit={() => void onSubmit()}
        onPenyelesaian={() => void onPenyelesaian()}
      />

      {printValidasi.canPrint && !printValidasi.modalOpen && (
        <Button style={{ marginTop: 8 }} onClick={printValidasi.reopen}>
          Cetak validasi
        </Button>
      )}

      <AmorFlatPreviewModal
        open={previewOpen}
        title={
          previewMode === 'live'
            ? `Jadwal Inventaris ${pengaturan?.nomorInventaris ?? ''} — ${jenisLabel(jenis)}`
            : `Preview Jadwal Inventaris — ${jenisLabel(jenis)}`
        }
        loading={previewLoading}
        data={previewData}
        coaLabels={coaLabels}
        keterangan={previewKeterangan}
        mode={previewMode}
        onClose={() => setPreviewOpen(false)}
      />

      <OtorisasiRequestModal
        title={`Window otor — Inventaris ${jenisLabel(jenis)}`}
        open={otorOpen}
        onCancel={() => setOtorOpen(false)}
        kandidat={kandidat}
        loading={saving}
        disabled={kandidat.length === 0 || isPengaturan}
        assigneePlaceholder="User ber-hak otorisasi transaksi + limit Inventaris ≥ nominal"
        onRemote={(v) => void submitWithOtor('REMOTE', v)}
        onMeja={(v) => void submitWithOtor('MEJA', v)}
      >
        <Paragraph type="secondary">
          Nominal: {pendingValues ? formatRp(pendingValues.nominal) : '-'}
        </Paragraph>
      </OtorisasiRequestModal>

      <PrintValidasiModal
        open={printValidasi.modalOpen}
        header={printValidasi.header}
        onNanti={printValidasi.onNanti}
        onPrinted={printValidasi.onPrinted}
      />
    </div>
  )
}
