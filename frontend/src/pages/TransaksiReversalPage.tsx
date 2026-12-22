import { useState } from 'react'
import {
  Alert,
  App,
  Button,
  Descriptions,
  Form,
  Input,
  Space,
  Table,
  Typography,
} from 'antd'
import { useAuth } from '../auth/AuthContext'
import { listKandidat, type OtorisasiKandidat } from '../api/otorisasi'
import {
  createReversal,
  lookupReversal,
  type TransaksiReversalLookup,
} from '../api/transaksi'
import {
  OtorisasiRequestModal,
  type OtorisasiRequestSubmitValues,
} from '../components/otorisasi/OtorisasiRequestModal'
import journalDenseStyles from '../components/table/journalDenseTable.module.css'
import { formatRp } from '../utils/formatMoney'

const { Title, Paragraph } = Typography

function needsOtor(limitReversal: number | null | undefined, nominal: number): boolean {
  if (limitReversal == null) return true
  return nominal > limitReversal
}

function sideLabel(side: string) {
  if (side === 'D') return 'Debet'
  if (side === 'C') return 'Kredit'
  return side
}

export function TransaksiReversalPage() {
  const { message } = App.useApp()
  const { user } = useAuth()
  const [kode, setKode] = useState('')
  const [detail, setDetail] = useState<TransaksiReversalLookup | null>(null)
  const [alasan, setAlasan] = useState('')
  const [loading, setLoading] = useState(false)
  const [saving, setSaving] = useState(false)
  const [otorOpen, setOtorOpen] = useState(false)
  const [kandidat, setKandidat] = useState<OtorisasiKandidat[]>([])

  const limitReversal = user?.limits?.limitReversal ?? null
  const multiLines = detail?.lines && detail.lines.length > 0 ? detail.lines : null

  const tampakIdentifierInventarisAtauBdd = (raw: string) => {
    const t = raw.trim()
    return /^INV/i.test(t) || t.startsWith('#')
  }

  const onKodeChange = (raw: string) => {
    if (tampakIdentifierInventarisAtauBdd(raw)) {
      message.warning(
        'Halaman ini hanya menerima kode transaksi 16 digit. Identifier Inventaris/BDD memakai jenis + identifier dan belum tersedia di lookup kode.',
      )
    }
    setKode(raw.replace(/\D/g, '').slice(0, 16))
  }

  const onLookup = async () => {
    const k = kode.trim()
    if (!k) {
      message.warning('Masukkan kode transaksi.')
      return
    }
    if (k.length !== 16) {
      message.warning('Masukkan kode transaksi penuh (16 digit).')
      return
    }
    setLoading(true)
    setDetail(null)
    setAlasan('')
    try {
      const res = await lookupReversal(k)
      setDetail(res)
      if (!res.eligible) {
        message.warning(res.ineligibleReason ?? 'Transaksi tidak eligible untuk reversal.')
      }
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal lookup transaksi')
    } finally {
      setLoading(false)
    }
  }

  const openOtorWindow = async (row: TransaksiReversalLookup, alasanText: string) => {
    try {
      const list = await listKandidat('OTOR_REVERSAL', row.nominal)
      setKandidat(list)
      setAlasan(alasanText)
      setOtorOpen(true)
      if (list.length === 0) {
        message.warning('Tidak ada tukang otor dengan limit mencukupi.')
      } else {
        message.info('Nominal melebihi limit reversal. Pilih tukang otor.')
      }
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat kandidat otor')
    }
  }

  const onConfirm = async () => {
    if (!detail) return
    const alasanText = alasan.trim()
    if (!alasanText) {
      message.warning('Alasan reversal wajib diisi.')
      return
    }
    if (!detail.eligible) {
      message.warning(detail.ineligibleReason ?? 'Transaksi tidak eligible.')
      return
    }
    if (needsOtor(limitReversal, detail.nominal)) {
      await openOtorWindow(detail, alasanText)
      return
    }
    setSaving(true)
    try {
      const res = await createReversal({ kode: detail.kodeTransaksi, alasan: alasanText })
      message.success(
        res.reversal?.kodeTransaksi
          ? `${res.message} Kode bukti: ${res.reversal.kodeTransaksi}`
          : res.message,
      )
      setDetail(null)
      setAlasan('')
      setKode('')
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal reversal')
    } finally {
      setSaving(false)
    }
  }

  const submitWithOtor = async (
    jalur: 'REMOTE' | 'MEJA',
    v: OtorisasiRequestSubmitValues,
  ) => {
    if (!detail) return
    try {
      setSaving(true)
      const res = await createReversal({
        kode: detail.kodeTransaksi,
        alasan: alasan.trim(),
        assigneeUserId: v.assigneeUserId,
        jalur,
        password: v.password,
      })
      message.success(
        res.reversal?.kodeTransaksi
          ? `${res.message} Kode bukti: ${res.reversal.kodeTransaksi}`
          : res.message,
      )
      setOtorOpen(false)
      setDetail(null)
      setAlasan('')
      setKode('')
    } catch (err) {
      if (err instanceof Error) message.error(err.message)
    } finally {
      setSaving(false)
    }
  }

  return (
    <div>
      <Title level={3} style={{ marginTop: 0 }}>
        Transaksi — Reversal
      </Title>
      <Paragraph type="secondary">
        Masukkan kode transaksi penuh (16 digit). Hanya transaksi POSTED tanggal sistem hari ini
        milik Anda. Reversal Inventaris/BDD memakai jenis + identifier dan belum tersedia di lookup
        kode halaman ini. Reversal (kode 14) tidak dapat di-reversal lagi. Overlimit → window otor
        OTOR_REVERSAL. Limit reversal Anda:{' '}
        {limitReversal == null ? 'kosong (semua wajib otor)' : formatRp(limitReversal)}
      </Paragraph>

      <Space.Compact style={{ maxWidth: 480, width: '100%', marginBottom: 16 }}>
        <Input
          value={kode}
          onChange={(e) => onKodeChange(e.target.value)}
          placeholder="Kode transaksi (16 digit)"
          maxLength={16}
          onPressEnter={() => void onLookup()}
        />
        <Button type="primary" loading={loading} onClick={() => void onLookup()}>
          Cari
        </Button>
      </Space.Compact>

      {detail ? (
        <>
          {!detail.eligible ? (
            <Alert
              type="warning"
              showIcon
              style={{ marginBottom: 16, maxWidth: 720 }}
              message={detail.ineligibleReason ?? 'Tidak eligible'}
            />
          ) : null}
          <Descriptions
            bordered
            size="small"
            column={1}
            style={{ maxWidth: 720, marginBottom: 16 }}
            title="Detail transaksi sumber"
          >
            <Descriptions.Item label="Kode">{detail.kodeTransaksi}</Descriptions.Item>
            <Descriptions.Item label="Jenis">
              {detail.txnCode} — {detail.txnLabel}
            </Descriptions.Item>
            <Descriptions.Item label="Tanggal">{detail.tanggalTransaksi}</Descriptions.Item>
            <Descriptions.Item label="Status">{detail.status}</Descriptions.Item>
            <Descriptions.Item label="Nominal">{formatRp(detail.nominal)}</Descriptions.Item>
            <Descriptions.Item label="Channel / metode">
              {detail.channelOrMetode ?? '-'}
            </Descriptions.Item>
            <Descriptions.Item label="No. rekening">{detail.nomorRekening ?? '-'}</Descriptions.Item>
            <Descriptions.Item label="Rekening sumber">
              {detail.nomorRekeningSumber ?? '-'}
            </Descriptions.Item>
            <Descriptions.Item label="Rekening tujuan">
              {detail.nomorRekeningTujuan ?? '-'}
            </Descriptions.Item>
            <Descriptions.Item label="Nasabah">
              {detail.debtorCif ?? '-'} — {detail.debtorNama ?? '-'}
            </Descriptions.Item>
            <Descriptions.Item label="Kontrak">{detail.nomorKontrak ?? '-'}</Descriptions.Item>
            {multiLines ? (
              <Descriptions.Item label="Jurnal sumber">
                Multi-line ({multiLines.length} baris) — semua baris akan di-reversal (sisi dibalik)
              </Descriptions.Item>
            ) : (
              <Descriptions.Item label="COA Debit / Kredit">
                {detail.coaDebitId ?? '-'}
                {detail.kodeCabangDebit?.trim()
                  ? ` (cabang ${detail.kodeCabangDebit.trim()})`
                  : ''}
                {' / '}
                {detail.coaCreditId ?? '-'}
                {detail.kodeCabangKredit?.trim()
                  ? ` (cabang ${detail.kodeCabangKredit.trim()})`
                  : ''}
              </Descriptions.Item>
            )}
            <Descriptions.Item label="Keterangan transaksi">{detail.keterangan}</Descriptions.Item>
            <Descriptions.Item label="ID user">{detail.userTransaksiId}</Descriptions.Item>
          </Descriptions>

          {multiLines ? (
            <Table
              size="small"
              pagination={false}
              rowKey={(r) => `${r.lineNo}-${r.side}-${r.coaId}`}
              style={{ maxWidth: 720, marginBottom: 16 }}
              dataSource={multiLines}
              columns={[
                { title: '#', dataIndex: 'lineNo', width: 48 },
                {
                  title: 'Sisi',
                  dataIndex: 'side',
                  width: 80,
                  render: (s: string) => sideLabel(s),
                },
                { title: 'COA ID', dataIndex: 'coaId', width: 90 },
                {
                  title: 'Cabang',
                  dataIndex: 'kodeCabang',
                  width: 80,
                  render: (v: string | null | undefined) => v?.trim() || '—',
                },
                {
                  title: 'Nominal',
                  dataIndex: 'nominal',
                  width: 150,
                  align: 'right',
                  className: journalDenseStyles.amountCell,
                  onCell: () => ({ className: journalDenseStyles.amountCell }),
                  render: (n: number) => formatRp(n),
                },
                { title: 'Keterangan', dataIndex: 'keterangan', ellipsis: true },
              ]}
            />
          ) : null}

          <Form layout="vertical" style={{ maxWidth: 520 }}>
            <Form.Item label="Alasan reversal" required>
              <Input.TextArea
                rows={3}
                maxLength={1000}
                value={alasan}
                onChange={(e) => setAlasan(e.target.value)}
                placeholder={
                  multiLines
                    ? 'Alasan wajib — diterapkan sebagai keterangan user pada setiap baris jurnal reversal'
                    : 'Alasan wajib diisi (menjadi keterangan transaksi di jurnal reversal)'
                }
                disabled={!detail.eligible}
              />
            </Form.Item>
            <Button
              type="primary"
              disabled={!detail.eligible}
              loading={saving}
              onClick={() => void onConfirm()}
            >
              Konfirmasi reversal
            </Button>
          </Form>
        </>
      ) : null}

      <OtorisasiRequestModal
        title="Window otor — Reversal overlimit"
        open={otorOpen}
        onCancel={() => setOtorOpen(false)}
        kandidat={kandidat}
        loading={saving}
        assigneePlaceholder="User ber-HAK OTOR_REVERSAL + limit ≥ nominal"
        onRemote={(v) => void submitWithOtor('REMOTE', v)}
        onMeja={(v) => void submitWithOtor('MEJA', v)}
      >
        <Paragraph type="secondary">
          Nominal: {detail ? formatRp(detail.nominal) : '-'} · Kode:{' '}
          {detail?.kodeTransaksi ?? '-'}
          {multiLines ? ` · ${multiLines.length} baris jurnal` : ''}
        </Paragraph>
      </OtorisasiRequestModal>
    </div>
  )
}
