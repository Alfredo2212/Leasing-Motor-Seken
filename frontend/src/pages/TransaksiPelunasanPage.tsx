import { useState } from 'react'
import { ThunderboltOutlined } from '@ant-design/icons'
import {
  Alert,
  App,
  Button,
  Descriptions,
  Form,
  InputNumber,
  Table,
  Typography,
} from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { type KreditListItem } from '../api/kredit'
import { listKandidat, type OtorisasiKandidat } from '../api/otorisasi'
import { RekeningKreditSearchInput } from '../components/form/RekeningKreditSearchInput'
import {
  OtorisasiRequestModal,
  type OtorisasiRequestSubmitValues,
} from '../components/otorisasi/OtorisasiRequestModal'
import {
  createPelunasan,
  previewPelunasan,
  type TransaksiPelunasanLine,
  type TransaksiPelunasanPreview,
} from '../api/transaksi'
import { SettingPageLayout } from './setting/SettingPageLayout'
import journalDenseStyles from '../components/table/journalDenseTable.module.css'
import { PrintValidasiModal } from '../printValidasi/PrintValidasiModal'
import { usePrintValidasi } from '../printValidasi/usePrintValidasi'
import type { PrintValidasiHeader } from '../printValidasi/types'
import { formatRp } from '../utils/formatMoney'

const { Paragraph, Text } = Typography

/** Samakan dengan EarlyPayoffCalculator.roundRp (HALF_UP ke rupiah). */
function roundRp(n: number) {
  return Math.round(n)
}

function modeBungaLabel(mode: string) {
  switch (mode) {
    case 'BUNGA_SAMPAI_JTO_LEWAT':
      return 'Bunga sampai JTO terakhir yang sudah lewat'
    case 'BUNGA_SAMPAI_AKHIR_KONTRAK':
      return 'Bunga sampai akhir kontrak'
    case 'BUNGA_PROPORSIONAL':
      return 'Bunga proporsional (n/N)'
    default:
      return mode
  }
}

function modePenaltyLabel(mode: string) {
  switch (mode) {
    case 'SISA_POKOK':
      return 'Sisa pokok'
    case 'SISA_POKOK_EFEKTIF':
      return 'Sisa pokok efektif'
    default:
      return mode
  }
}

/**
 * Dasar penalty = pokok only (dari preview/mode), bukan pokok+bunga.
 * Total = pokok + bunga + penalty + denda (sama rumus backend).
 */
function applyLocalTotals(
  base: TransaksiPelunasanPreview,
  bunga: number,
  penaltyPct: number,
  denda: number,
): TransaksiPelunasanPreview {
  const bungaRounded = roundRp(bunga)
  const dendaRounded = roundRp(denda)
  const pct = penaltyPct
  const dasar =
    base.modePenalty === 'SISA_POKOK'
      ? roundRp(base.pokokComponent)
      : roundRp(base.sisaPokokEf)
  const penaltyAmount = roundRp((dasar * pct) / 100)
  const total = roundRp(base.pokokComponent + bungaRounded + penaltyAmount + dendaRounded)
  return {
    ...base,
    bungaComponent: bungaRounded,
    dendaComponent: dendaRounded,
    penaltyPct: pct,
    dasarPenalty: dasar,
    penaltyAmount,
    total,
    saldoCukup: base.saldoTitipan >= total,
  }
}

function clampComponent(
  value: number,
  max: number,
  label: string,
  warn: (msg: string) => void,
): number {
  if (value < 0) {
    warn(`${label} tidak boleh negatif.`)
    return 0
  }
  if (value > max) {
    warn(`${label} tidak boleh melebihi maksimal mode (${formatRp(max)}).`)
    return max
  }
  return value
}

export function TransaksiPelunasanPage() {
  const { message } = App.useApp()
  const printValidasi = usePrintValidasi()
  const [norek, setNorek] = useState('')
  const [preview, setPreview] = useState<TransaksiPelunasanPreview | null>(null)
  const [penaltyPct, setPenaltyPct] = useState<number | null>(null)
  const [bungaComponent, setBungaComponent] = useState<number | null>(null)
  const [dendaComponent, setDendaComponent] = useState<number | null>(null)
  const [looking, setLooking] = useState(false)
  const [saving, setSaving] = useState(false)
  const [otorOpen, setOtorOpen] = useState(false)
  const [kandidat, setKandidat] = useState<OtorisasiKandidat[]>([])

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

  const doPreview = async (pct?: number | null, norekOverride?: string) => {
    const key = (norekOverride ?? norek).trim()
    if (!key) {
      message.warning('Nomor rekening kredit wajib diisi')
      return
    }
    printValidasi.discard()
    setLooking(true)
    try {
      const res = await previewPelunasan(key, pct ?? undefined)
      setPreview(res)
      setNorek(res.nomorRekeningKredit)
      setPenaltyPct(res.penaltyPct)
      setBungaComponent(res.bungaComponent)
      setDendaComponent(res.dendaComponent)
    } catch (err) {
      setPreview(null)
      setBungaComponent(null)
      setDendaComponent(null)
      message.error(err instanceof Error ? err.message : 'Gagal hitung pelunasan')
    } finally {
      setLooking(false)
    }
  }

  const onRekeningPicked = async (item: KreditListItem) => {
    const picked = item.nomorRekeningKredit?.trim()
    if (!picked) {
      message.warning('Rekening tidak memiliki nomor rekening kredit')
      return
    }
    setNorek(picked)
    await doPreview(undefined, picked)
  }

  const onRekeningCleared = () => {
    printValidasi.discard()
    setPreview(null)
    setPenaltyPct(null)
    setBungaComponent(null)
    setDendaComponent(null)
  }

  const onPenaltyChange = (value: number | null) => {
    setPenaltyPct(value)
    if (preview == null || value == null || bungaComponent == null || dendaComponent == null) return
    setPreview(applyLocalTotals(preview, bungaComponent, value, dendaComponent))
  }

  const onBungaChange = (value: number | null) => {
    if (preview == null || value == null || penaltyPct == null || dendaComponent == null) {
      setBungaComponent(value)
      return
    }
    const clamped = clampComponent(
      value,
      preview.maxBungaComponent,
      'Bunga',
      (msg) => message.warning(msg),
    )
    setBungaComponent(clamped)
    setPreview(applyLocalTotals(preview, clamped, penaltyPct, dendaComponent))
  }

  const onDendaChange = (value: number | null) => {
    if (preview == null || value == null || penaltyPct == null || bungaComponent == null) {
      setDendaComponent(value)
      return
    }
    const clamped = clampComponent(
      value,
      preview.maxDendaComponent,
      'Σ Denda',
      (msg) => message.warning(msg),
    )
    setDendaComponent(clamped)
    setPreview(applyLocalTotals(preview, bungaComponent, penaltyPct, clamped))
  }

  const openOtorWindow = async () => {
    if (!preview) return
    if (!preview.saldoCukup) {
      message.error('Saldo titipan tidak mencukupi untuk pelunasan.')
      return
    }
    printValidasi.discard()
    try {
      const list = await listKandidat('OTOR_PELUNASAN_DIPERCEPAT')
      setKandidat(list)
      setOtorOpen(true)
      if (list.length === 0) {
        message.warning('Tidak ada tukang otor dengan HAK OTOR_PELUNASAN_DIPERCEPAT.')
      } else {
        message.info('Pelunasan selalu wajib otor. Pilih tukang otor.')
      }
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat kandidat otor')
    }
  }

  const submitWithOtor = async (
    jalur: 'REMOTE' | 'MEJA',
    v: OtorisasiRequestSubmitValues,
  ) => {
    if (!preview || penaltyPct == null || bungaComponent == null || dendaComponent == null) return
    printValidasi.discard()
    try {
      setSaving(true)
      const res = await createPelunasan({
        nomorRekeningKredit: preview.nomorRekeningKredit,
        penaltyPct,
        bungaComponent,
        dendaComponent,
        assigneeUserId: v.assigneeUserId,
        jalur,
        password: v.password,
      })
      message.success(res.message)
      setOtorOpen(false)
      offerPrintIfPosted(res.status, res.printValidasi)
      if (res.status === 'POSTED') {
        setPreview(null)
        setPenaltyPct(null)
        setBungaComponent(null)
        setDendaComponent(null)
      } else {
        await doPreview(penaltyPct)
      }
    } catch (err) {
      if (err instanceof Error) message.error(err.message)
    } finally {
      setSaving(false)
    }
  }

  const columns: ColumnsType<TransaksiPelunasanLine> = [
    { title: 'No', dataIndex: 'noAngsuran', width: 50 },
    { title: 'JTO', dataIndex: 'tglJatuhTempo', width: 110 },
    { title: 'Status', dataIndex: 'status', width: 100 },
    {
      title: 'Pokok',
      dataIndex: 'pokokHitung',
      width: 150,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: number) => formatRp(v),
    },
    {
      title: 'Bunga hitung',
      dataIndex: 'bungaHitung',
      width: 150,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: number) => formatRp(v),
    },
    {
      title: 'Denda',
      dataIndex: 'dendaHitung',
      width: 150,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: number) => formatRp(v),
    },
    { title: 'Catatan bunga', dataIndex: 'catatanBunga', ellipsis: true },
  ]

  const rpFormatter = (v: number | string | undefined) =>
    v == null || v === '' ? '' : `${v}`.replace(/\B(?=(\d{3})+(?!\d))/g, '.')
  const rpParser = (v: string | undefined) => {
    const raw = (v ?? '').replace(/\./g, '')
    if (!raw) return 0
    return Number(raw)
  }

  return (
    <SettingPageLayout
      crumbs={[
        { label: 'Dashboard', to: '/' },
        { label: 'Admin Kredit', to: '/proses' },
        { label: 'Pelunasan Dipercepat' },
      ]}
      title="Pelunasan Dipercepat"
      description="Lookup rekening ACTIVE → hitung mode Master + penalty/bunga/denda (boleh override) → selalu otor OTOR_PELUNASAN_DIPERCEPAT. Setuju → potong titipan + PAID_OFF."
      icon={<ThunderboltOutlined />}
    >
      <Form layout="vertical" style={{ maxWidth: 520 }}>
        <Form.Item
          label="Nomor rekening kredit"
          extra="Cari no. rekening / nama / CIF (min. 4 karakter)."
          required
        >
          <RekeningKreditSearchInput
            value={norek}
            onChange={setNorek}
            loading={looking}
            activeOnly
            onPicked={(item) => void onRekeningPicked(item)}
            onCleared={onRekeningCleared}
          />
        </Form.Item>
      </Form>

      {preview && (
        <>
          <Alert
            type={preview.saldoCukup ? 'info' : 'warning'}
            showIcon
            style={{ marginBottom: 16 }}
            message={
              <div>
                <div>
                  Nasabah: {preview.debtorCif ?? '-'} — {preview.debtorNama ?? '-'}
                </div>
                <div>
                  Kontrak: {preview.nomorKontrak ?? '-'} / {preview.noReferensiInternal} [
                  {preview.loanStatus}]
                </div>
                <div>
                  <Text strong>Saldo titipan: {formatRp(preview.saldoTitipan)}</Text>
                </div>
                <div>Tanggal sistem: {preview.tanggalSistem}</div>
                {!preview.saldoCukup ? (
                  <div>
                    <Text type="danger">
                      Saldo titipan tidak mencukupi (total {formatRp(preview.total)}).
                    </Text>
                  </div>
                ) : null}
              </div>
            }
          />

          <Descriptions
            size="small"
            bordered
            column={2}
            style={{ marginBottom: 16, maxWidth: 720 }}
            items={[
              { label: 'Mode bunga', children: modeBungaLabel(preview.modeBunga) },
              { label: 'Mode penalty', children: modePenaltyLabel(preview.modePenalty) },
              { label: 'Sisa pokok', children: formatRp(preview.pokokComponent) },
              { label: 'Sisa Pokok Ef.', children: formatRp(preview.sisaPokokEf) },
              {
                label: 'Penalty %',
                children: (
                  <InputNumber
                    min={0}
                    step={0.1}
                    value={penaltyPct ?? undefined}
                    onChange={(v) => onPenaltyChange(v)}
                    style={{ width: 120 }}
                  />
                ),
              },
              { label: 'Dasar penalty', children: formatRp(preview.dasarPenalty) },
              {
                label: 'Bunga',
                children: (
                  <InputNumber
                    min={0}
                    max={preview.maxBungaComponent}
                    step={1000}
                    value={bungaComponent ?? undefined}
                    onChange={(v) => onBungaChange(v)}
                    style={{ width: 160 }}
                    formatter={rpFormatter}
                    parser={rpParser}
                  />
                ),
              },
              { label: 'Penalty', children: formatRp(preview.penaltyAmount) },
              {
                label: 'Σ Denda',
                children: (
                  <InputNumber
                    min={0}
                    max={preview.maxDendaComponent}
                    step={1000}
                    value={dendaComponent ?? undefined}
                    onChange={(v) => onDendaChange(v)}
                    style={{ width: 160 }}
                    formatter={rpFormatter}
                    parser={rpParser}
                  />
                ),
              },
              {
                label: 'Total pelunasan',
                children: <Text strong>{formatRp(preview.total)}</Text>,
              },
              {
                label: 'Cutoff JTO',
                children: preview.cutoffJto ?? '-',
              },
              {
                label: 'n / N',
                children:
                  preview.n != null && preview.N != null
                    ? `${preview.n} / ${preview.N}`
                    : '-',
              },
            ]}
          />

          <Table
            rowKey="scheduleId"
            size="small"
            pagination={false}
            columns={columns}
            dataSource={preview.jadwal}
            style={{ marginBottom: 16 }}
            scroll={{ x: 880 }}
          />

          <Button
            type="primary"
            loading={saving}
            disabled={!preview.saldoCukup || preview.total <= 0}
            onClick={() => void openOtorWindow()}
          >
            Lunaskan
          </Button>
        </>
      )}

      {printValidasi.canPrint && !printValidasi.modalOpen && (
        <Button style={{ marginTop: 8 }} onClick={printValidasi.reopen}>
          Cetak validasi
        </Button>
      )}

      <OtorisasiRequestModal
        title="Otorisasi pelunasan dipercepat"
        open={otorOpen}
        onCancel={() => setOtorOpen(false)}
        kandidat={kandidat}
        loading={saving}
        assigneePlaceholder="Pilih tukang otor"
        emptyPlaceholder="Tidak ada tukang otor dengan HAK OTOR_PELUNASAN_DIPERCEPAT."
        formatOptionLabel={(k) =>
          `${k.fullName} (${k.username})${k.online ? '' : ' — offline'}`
        }
        onRemote={(v) => void submitWithOtor('REMOTE', v)}
        onMeja={(v) => void submitWithOtor('MEJA', v)}
      >
        <Paragraph type="secondary">
          Selalu wajib otor (tanpa limit). Pilih tukang otor, lalu Minta Otorisasi atau otor di meja.
        </Paragraph>
      </OtorisasiRequestModal>

      <PrintValidasiModal
        open={printValidasi.modalOpen}
        header={printValidasi.header}
        onNanti={printValidasi.onNanti}
        onPrinted={printValidasi.onPrinted}
      />
    </SettingPageLayout>
  )
}
