import { useCallback, useEffect, useMemo, useState } from 'react'
import { App, Form, Tabs, Typography } from 'antd'
import { useAuth } from '../../auth/AuthContext'
import {
  getMasterPembukuanInventaris,
  type MasterPembukuanInventaris,
} from '../../api/masterPembukuan'
import {
  listInventarisLeafOptions,
  listInventarisPair1DebetOptions,
  previewInventaris,
  type AmorFlatPreviewResponse,
  type CoaNode,
  type InventarisJenis,
} from '../../api/pembukuanAmor'
import {
  AmorFlatTransaksiForm,
  type AmorFlatFormValues,
} from '../../components/pembukuan/AmorFlatTransaksiForm'
import { AmorFlatPreviewModal } from '../../components/pembukuan/AmorFlatPreviewModal'

const { Title, Paragraph } = Typography

function formatRp(n: number | null | undefined) {
  if (n == null) return '-'
  return `Rp ${n.toLocaleString('id-ID')}`
}

function jenisLabel(jenis: InventarisJenis) {
  return jenis === 'BERWUJUD' ? 'Berwujud' : 'Tidak Berwujud'
}

/**
 * Transaksi Inventaris — tabs Berwujud / Tidak Berwujud.
 * Preview via backend dry-run; create/otorisasi Phase 4 (TODO).
 */
export function TransaksiInventarisPage() {
  const { message } = App.useApp()
  const { user } = useAuth()
  const limitInventaris = user?.limits?.limitInventaris ?? null

  const [jenis, setJenis] = useState<InventarisJenis>('BERWUJUD')
  const [master, setMaster] = useState<MasterPembukuanInventaris | null>(null)
  const [pair1DebetOptions, setPair1DebetOptions] = useState<CoaNode[]>([])
  const [leafOptions, setLeafOptions] = useState<CoaNode[]>([])
  const [optionsLoading, setOptionsLoading] = useState(false)
  const [coaGateError, setCoaGateError] = useState<string | null>(null)

  const [form] = Form.useForm<AmorFlatFormValues>()
  const [previewOpen, setPreviewOpen] = useState(false)
  const [previewLoading, setPreviewLoading] = useState(false)
  const [previewData, setPreviewData] = useState<AmorFlatPreviewResponse | null>(null)
  const [previewKeterangan, setPreviewKeterangan] = useState<string | null>(null)

  const masterLengkap =
    jenis === 'BERWUJUD'
      ? Boolean(master?.berwujudLengkap)
      : Boolean(master?.tidakBerwujudLengkap)

  const masterIncomplete = !masterLengkap || coaGateError === 'COA Belum diatur'

  const masterAlertMessage = masterIncomplete
    ? `COA Belum diatur — atur induk ${jenisLabel(jenis)} di Master Pembukuan → Inventaris sebelum transaksi.`
    : `COA ${jenisLabel(jenis)} siap — Pair 1 Debet terbatas pada leaf di bawah induk Master.`

  const coaLabels = useMemo(() => {
    const map = new Map<number, string>()
    for (const n of [...pair1DebetOptions, ...leafOptions]) {
      map.set(n.id, `${n.kode} — ${n.nama}`)
    }
    return map
  }, [pair1DebetOptions, leafOptions])

  const loadForJenis = useCallback(
    async (activeJenis: InventarisJenis) => {
      setOptionsLoading(true)
      setCoaGateError(null)
      try {
        const masterData = await getMasterPembukuanInventaris()
        setMaster(masterData)
        const lengkap =
          activeJenis === 'BERWUJUD'
            ? masterData.berwujudLengkap
            : masterData.tidakBerwujudLengkap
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
    form.resetFields()
    form.setFieldsValue({ amorMulai: 'AKHIR_BULAN_INI' })
    void loadForJenis(jenis)
  }, [jenis, form, loadForJenis])

  const onPreview = async () => {
    try {
      const values = await form.validateFields()
      setPreviewLoading(true)
      setPreviewOpen(true)
      setPreviewData(null)
      const res = await previewInventaris({
        jenis,
        keterangan: values.keterangan.trim(),
        nominal: values.nominal,
        jangkaWaktuBulan: values.jangkaWaktuBulan,
        amorMulai: values.amorMulai,
        coaPair1DebetId: values.coaPair1DebetId,
        coaPair1KreditId: values.coaPair1KreditId,
        coaPair2DebetId: values.coaPair2DebetId,
      })
      setPreviewData(res)
      setPreviewKeterangan(values.keterangan.trim())
    } catch (err) {
      if (err instanceof Error && 'errorFields' in err) {
        // validasi form
        return
      }
      setPreviewOpen(false)
      message.error(err instanceof Error ? err.message : 'Gagal memuat preview')
    } finally {
      setPreviewLoading(false)
    }
  }

  const onSubmit = async () => {
    try {
      await form.validateFields()
    } catch {
      return
    }
    // TODO(Phase 4): wire create + otorisasi (OTOR_TRANSAKSI / LimitJenis INVENTARIS).
    // Endpoint POST create belum tersedia — jangan tampilkan sukses palsu.
    message.warning(
      'Simpan Inventaris belum tersedia (Phase 4 — otorisasi + jurnal Pair 1). Gunakan Preview Jadwal untuk memeriksa jadwal.',
    )
  }

  return (
    <div>
      <Title level={3} style={{ marginTop: 0 }}>
        Transaksi Inventaris
      </Title>
      <Paragraph type="secondary">
        Catat inventaris berwujud / tidak berwujud dengan amortisasi flat. Limit Inventaris Anda:{' '}
        {limitInventaris == null ? 'kosong (semua wajib otor)' : formatRp(limitInventaris)}
      </Paragraph>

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
        submitDisabledReason="TODO Phase 4: API simpan + otorisasi belum tersedia — Preview tetap berfungsi."
        onPreview={() => void onPreview()}
        onSubmit={() => void onSubmit()}
      />

      <AmorFlatPreviewModal
        open={previewOpen}
        title={`Preview Jadwal Inventaris — ${jenisLabel(jenis)}`}
        loading={previewLoading}
        data={previewData}
        coaLabels={coaLabels}
        keterangan={previewKeterangan}
        onClose={() => setPreviewOpen(false)}
      />
    </div>
  )
}
