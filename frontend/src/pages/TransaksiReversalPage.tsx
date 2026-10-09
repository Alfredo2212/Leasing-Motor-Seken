import { useState } from 'react'
import {
  Alert,
  App,
  Button,
  Descriptions,
  Form,
  Input,
  Modal,
  Space,
  Table,
  Typography,
} from 'antd'
import { useAuth } from '../auth/AuthContext'
import { listKandidat, type OtorisasiKandidat } from '../api/otorisasi'
import { LongLabelSelect } from '../components/form/LongLabelSelect'
import {
  createReversal,
  lookupReversal,
  type TransaksiReversalLookup,
} from '../api/transaksi'
import journalDenseStyles from '../components/table/journalDenseTable.module.css'
import { formatRp } from '../utils/formatMoney'

const { Title, Paragraph } = Typography

type OtorForm = {
  assigneeUserId?: number
  password?: string
}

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
  const [otorForm] = Form.useForm<OtorForm>()

  const limitReversal = user?.limits?.limitReversal ?? null
  const multiLines = detail?.lines && detail.lines.length > 0 ? detail.lines : null

  const onLookup = async () => {
    const k = kode.trim()
    if (!k) {
      message.warning('Masukkan kode transaksi.')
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
      otorForm.resetFields()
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

  const submitWithOtor = async (jalur: 'REMOTE' | 'MEJA') => {
    if (!detail) return
    try {
      const fields =
        jalur === 'MEJA' ? (['assigneeUserId', 'password'] as const) : (['assigneeUserId'] as const)
      const v = await otorForm.validateFields([...fields])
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
        milik Anda. Reversal (kode 14) tidak dapat di-reversal lagi. Overlimit → window otor
        OTOR_REVERSAL. Limit reversal Anda:{' '}
        {limitReversal == null ? 'kosong (semua wajib otor)' : formatRp(limitReversal)}
      </Paragraph>

      <Space.Compact style={{ maxWidth: 480, width: '100%', marginBottom: 16 }}>
        <Input
          value={kode}
          onChange={(e) => setKode(e.target.value.replace(/\D/g, '').slice(0, 16))}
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
                {detail.coaDebitId ?? '-'} / {detail.coaCreditId ?? '-'}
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

      <Modal
        title="Window otor — Reversal overlimit"
        open={otorOpen}
        onCancel={() => setOtorOpen(false)}
        footer={null}
        destroyOnClose
      >
        <Paragraph type="secondary">
          Nominal: {detail ? formatRp(detail.nominal) : '-'} · Kode:{' '}
          {detail?.kodeTransaksi ?? '-'}
          {multiLines ? ` · ${multiLines.length} baris jurnal` : ''}
        </Paragraph>
        <Form form={otorForm} layout="vertical">
          <Form.Item
            name="assigneeUserId"
            label="Tukang otor"
            rules={[{ required: true, message: 'Pilih assignee' }]}
          >
            <LongLabelSelect
              options={kandidat.map((k) => ({
                value: k.userId,
                label: `${k.fullName} (${k.username})`,
              }))}
              placeholder={
                kandidat.length === 0
                  ? 'Tidak ada tukang otor dengan limit mencukupi'
                  : 'User ber-HAK OTOR_REVERSAL + limit ≥ nominal'
              }
              disabled={kandidat.length === 0}
            />
          </Form.Item>
          <Button
            type="default"
            loading={saving}
            disabled={kandidat.length === 0}
            onClick={() => void submitWithOtor('REMOTE')}
            block
          >
            Minta Otorisasi
          </Button>
          <Title level={5} style={{ marginTop: 16 }}>
            Otorisasi langsung
          </Title>
          <Form.Item name="password" label="Password login assignee">
            <Input.Password />
          </Form.Item>
          <Button
            type="primary"
            loading={saving}
            disabled={kandidat.length === 0}
            onClick={() => void submitWithOtor('MEJA')}
            block
          >
            Setuju
          </Button>
        </Form>
      </Modal>
    </div>
  )
}
