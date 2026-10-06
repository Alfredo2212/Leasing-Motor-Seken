import { useCallback, useEffect, useMemo, useState } from 'react'
import { App, Form, Typography } from 'antd'
import { useAuth } from '../../auth/AuthContext'
import { getMasterPembukuanBdd, type MasterPembukuanBdd } from '../../api/masterPembukuan'
import {
  listBddLeafOptions,
  listBddPair1DebetOptions,
  previewBdd,
  type AmorFlatPreviewResponse,
  type CoaNode,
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

/**
 * Transaksi BDD — form tunggal, amortisasi flat.
 * Preview via backend dry-run; create/otorisasi Phase 4 (TODO).
 */
export function TransaksiBddPage() {
  const { message } = App.useApp()
  const { user } = useAuth()
  const limitBdd = user?.limits?.limitBdd ?? null

  const [master, setMaster] = useState<MasterPembukuanBdd | null>(null)
  const [pair1DebetOptions, setPair1DebetOptions] = useState<CoaNode[]>([])
  const [leafOptions, setLeafOptions] = useState<CoaNode[]>([])
  const [optionsLoading, setOptionsLoading] = useState(false)
  const [coaGateError, setCoaGateError] = useState<string | null>(null)

  const [form] = Form.useForm<AmorFlatFormValues>()
  const [previewOpen, setPreviewOpen] = useState(false)
  const [previewLoading, setPreviewLoading] = useState(false)
  const [previewData, setPreviewData] = useState<AmorFlatPreviewResponse | null>(null)
  const [previewKeterangan, setPreviewKeterangan] = useState<string | null>(null)

  const masterIncomplete = !master?.lengkap || coaGateError === 'COA Belum diatur'

  const masterAlertMessage = masterIncomplete
    ? 'COA Belum diatur — atur induk BDD di Master Pembukuan → BDD sebelum transaksi.'
    : 'COA BDD siap — Pair 1 Debet terbatas pada leaf di bawah induk Master.'

  const coaLabels = useMemo(() => {
    const map = new Map<number, string>()
    for (const n of [...pair1DebetOptions, ...leafOptions]) {
      map.set(n.id, `${n.kode} — ${n.nama}`)
    }
    return map
  }, [pair1DebetOptions, leafOptions])

  const loadAll = useCallback(async () => {
    setOptionsLoading(true)
    setCoaGateError(null)
    try {
      const masterData = await getMasterPembukuanBdd()
      setMaster(masterData)
      if (!masterData.lengkap) {
        setPair1DebetOptions([])
        setLeafOptions([])
        return
      }
      const [pair1, leaves] = await Promise.all([
        listBddPair1DebetOptions(),
        listBddLeafOptions(),
      ])
      setPair1DebetOptions(pair1)
      setLeafOptions(leaves)
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Gagal memuat data BDD'
      if (msg === 'COA Belum diatur') {
        setCoaGateError(msg)
        setPair1DebetOptions([])
        setLeafOptions([])
      } else {
        message.error(msg)
      }
    } finally {
      setOptionsLoading(false)
    }
  }, [message])

  useEffect(() => {
    void loadAll()
  }, [loadAll])

  const onPreview = async () => {
    try {
      const values = await form.validateFields()
      setPreviewLoading(true)
      setPreviewOpen(true)
      setPreviewData(null)
      const res = await previewBdd({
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
    // TODO(Phase 4): wire create + otorisasi (OTOR_TRANSAKSI / LimitJenis BDD).
    // Endpoint POST create belum tersedia — jangan tampilkan sukses palsu.
    message.warning(
      'Simpan BDD belum tersedia (Phase 4 — otorisasi + jurnal Pair 1). Gunakan Preview Jadwal untuk memeriksa jadwal.',
    )
  }

  return (
    <div>
      <Title level={3} style={{ marginTop: 0 }}>
        Transaksi BDD
      </Title>
      <Paragraph type="secondary">
        Catat Biaya Dibayar Dimuka dengan amortisasi flat. Limit BDD Anda:{' '}
        {limitBdd == null ? 'kosong (semua wajib otor)' : formatRp(limitBdd)}
      </Paragraph>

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
        title="Preview Jadwal BDD"
        loading={previewLoading}
        data={previewData}
        coaLabels={coaLabels}
        keterangan={previewKeterangan}
        onClose={() => setPreviewOpen(false)}
      />
    </div>
  )
}
