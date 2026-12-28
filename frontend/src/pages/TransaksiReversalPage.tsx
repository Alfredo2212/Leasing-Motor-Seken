import { useState } from 'react'
import {
  Alert,
  App,
  Button,
  Descriptions,
  Form,
  Input,
  Select,
  Space,
  Table,
  Typography,
} from 'antd'
import { useAuth } from '../auth/AuthContext'
import { listKandidat, type OtorisasiKandidat } from '../api/otorisasi'
import {
  createReversal,
  listKandidatReversal,
  lookupReversal,
  lookupReversalJenis,
  type TransaksiReversalKandidat,
  type TransaksiReversalLookup,
} from '../api/transaksi'
import {
  OtorisasiRequestModal,
  type OtorisasiRequestSubmitValues,
} from '../components/otorisasi/OtorisasiRequestModal'
import journalDenseStyles from '../components/table/journalDenseTable.module.css'
import { PrintValidasiModal } from '../printValidasi/PrintValidasiModal'
import { usePrintValidasi } from '../printValidasi/usePrintValidasi'
import type { PrintValidasiHeader } from '../printValidasi/types'
import { formatRp } from '../utils/formatMoney'

const { Title, Paragraph, Text } = Typography

const JENIS_TELLER = 'TELLER'

const JENIS_OPTIONS = [
  { value: JENIS_TELLER, label: 'Teller (kode 16 digit)' },
  { value: 'PELUNASAN_DIPERCEPAT', label: 'Pelunasan dipercepat' },
  { value: 'DROPPING', label: 'Dropping / aktivasi kredit' },
  { value: 'PERSEDIAAN_PENGADAAN', label: 'Persediaan — pengadaan' },
  { value: 'PERSEDIAAN_PENGKINIAN', label: 'Persediaan — pengkinian harga' },
  { value: 'PERSEDIAAN_CONVERT', label: 'Persediaan — convert agunan' },
  { value: 'PERSEDIAAN_MUTASI', label: 'Persediaan — tambah/jual stok' },
  { value: 'INVENTARIS_PENGADAAN', label: 'Inventaris — pengadaan' },
  { value: 'INVENTARIS_PENYELESAIAN', label: 'Inventaris — penyelesaian' },
  { value: 'BDD_PENGADAAN', label: 'BDD — pengadaan' },
]

function needsOtor(limitReversal: number | null | undefined, nominal: number): boolean {
  if (limitReversal == null) return true
  return nominal > limitReversal
}

function sideLabel(side: string) {
  if (side === 'D') return 'Debet'
  if (side === 'C') return 'Kredit'
  return side
}

function identifierPlaceholder(jenis: string): string {
  switch (jenis) {
    case 'PELUNASAN_DIPERCEPAT':
      return 'Nomor rekening kredit atau id pelunasan'
    case 'DROPPING':
      return 'Nomor kontrak atau nomor rekening kredit'
    case 'PERSEDIAAN_PENGADAAN':
    case 'PERSEDIAAN_CONVERT':
      return 'Id persediaan, contoh #123'
    case 'PERSEDIAAN_PENGKINIAN':
    case 'PERSEDIAAN_MUTASI':
      return 'Id persediaan; jika lebih dari satu posting, pilih dari daftar'
    case 'INVENTARIS_PENGADAAN':
    case 'INVENTARIS_PENYELESAIAN':
      return 'Nomor inventaris, contoh INV00021'
    case 'BDD_PENGADAAN':
      return 'Id BDD, contoh #45'
    default:
      return 'Identifier'
  }
}

function pemilikTampil(detail: TransaksiReversalLookup): string {
  const nama = detail.pemilikNama?.trim()
  const user = detail.pemilikUsername?.trim()
  if (nama && user) return `${nama} (${user})`
  if (nama) return nama
  if (user) return user
  return detail.userTransaksiId != null ? `#${detail.userTransaksiId}` : '-'
}

function createPayload(
  detail: TransaksiReversalLookup,
  alasan: string,
  extra?: {
    assigneeUserId?: number
    jalur?: 'REMOTE' | 'MEJA'
    password?: string
  },
) {
  if (detail.jenis && detail.jenis !== JENIS_TELLER) {
    return {
      jenis: detail.jenis,
      identifier: (detail.identifier ?? '').trim(),
      alasan,
      ...extra,
    }
  }
  return {
    kode: detail.kodeTransaksi,
    alasan,
    ...extra,
  }
}

export function TransaksiReversalPage() {
  const { message } = App.useApp()
  const { user } = useAuth()
  const printValidasi = usePrintValidasi()
  const [jenis, setJenis] = useState(JENIS_TELLER)
  const [kode, setKode] = useState('')
  const [identifier, setIdentifier] = useState('')
  const [kandidatLookup, setKandidatLookup] = useState<TransaksiReversalKandidat[]>([])
  const [detail, setDetail] = useState<TransaksiReversalLookup | null>(null)
  const [alasan, setAlasan] = useState('')
  const [loading, setLoading] = useState(false)
  const [saving, setSaving] = useState(false)
  const [otorOpen, setOtorOpen] = useState(false)
  const [kandidat, setKandidat] = useState<OtorisasiKandidat[]>([])

  const limitReversal = user?.limits?.limitReversal ?? null
  const journals = detail?.journals && detail.journals.length > 0 ? detail.journals : null
  const komplemen = detail?.komplemen && detail.komplemen.length > 0 ? detail.komplemen : null
  const turunan = detail?.turunan && detail.turunan.length > 0 ? detail.turunan : null

  const resetHasil = () => {
    setDetail(null)
    setKandidatLookup([])
    setAlasan('')
  }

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

  const resetForm = () => {
    resetHasil()
    setKode('')
    setIdentifier('')
    setJenis(JENIS_TELLER)
  }

  const tampilkanDetail = (res: TransaksiReversalLookup) => {
    setDetail(res)
    setAlasan('')
    if (!res.eligible) {
      message.warning(res.ineligibleReason ?? 'Transaksi tidak eligible untuk reversal.')
    }
  }

  const onLookupTeller = async () => {
    const k = kode.trim()
    if (!k) {
      message.warning('Masukkan kode transaksi.')
      return
    }
    if (k.length !== 16) {
      message.warning('Masukkan kode transaksi penuh (16 digit).')
      return
    }
    printValidasi.discard()
    setLoading(true)
    resetHasil()
    try {
      tampilkanDetail(await lookupReversal(k))
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal lookup transaksi')
    } finally {
      setLoading(false)
    }
  }

  const lookupJenisTerpilih = async (idUnik: string) => {
    const res = await lookupReversalJenis(jenis, idUnik)
    tampilkanDetail(res)
  }

  const onLookupJenis = async () => {
    const id = identifier.trim()
    if (!id) {
      message.warning('Masukkan identifier.')
      return
    }
    printValidasi.discard()
    setLoading(true)
    resetHasil()
    try {
      const list = await listKandidatReversal(jenis, id)
      if (list.length > 1) {
        setKandidatLookup(list)
        message.info('Ditemukan lebih dari satu posting. Pilih salah satu dari daftar.')
        return
      }
      if (list.length === 1) {
        await lookupJenisTerpilih(list[0].identifier)
        return
      }
      await lookupJenisTerpilih(id)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal lookup transaksi')
    } finally {
      setLoading(false)
    }
  }

  const onPilihKandidat = async (row: TransaksiReversalKandidat) => {
    printValidasi.discard()
    setLoading(true)
    setDetail(null)
    setAlasan('')
    try {
      await lookupJenisTerpilih(row.identifier)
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
    printValidasi.discard()
    if (needsOtor(limitReversal, detail.nominal)) {
      await openOtorWindow(detail, alasanText)
      return
    }
    setSaving(true)
    try {
      const res = await createReversal(createPayload(detail, alasanText))
      message.success(
        res.reversal?.kodeTransaksi
          ? `${res.message} Kode bukti: ${res.reversal.kodeTransaksi}`
          : res.message,
      )
      offerPrintIfPosted(res.status, res.printValidasi)
      resetForm()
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
    printValidasi.discard()
    try {
      setSaving(true)
      const res = await createReversal(
        createPayload(detail, alasan.trim(), {
          assigneeUserId: v.assigneeUserId,
          jalur,
          password: v.password,
        }),
      )
      message.success(
        res.reversal?.kodeTransaksi
          ? `${res.message} Kode bukti: ${res.reversal.kodeTransaksi}`
          : res.message,
      )
      setOtorOpen(false)
      offerPrintIfPosted(res.status, res.printValidasi)
      resetForm()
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
        Cari transaksi POSTED tanggal sistem hari ini milik Anda. Teller memakai kode 16 digit.
        Jenis lain memakai jenis + identifier. Jika satu identifier menghasilkan lebih dari satu
        posting, pilih dari daftar. Reversal (kode 14) tidak dapat di-reversal lagi. Overlimit →
        window otor OTOR_REVERSAL. Limit reversal Anda:{' '}
        {limitReversal == null ? 'kosong (semua wajib otor)' : formatRp(limitReversal)}
      </Paragraph>

      <Space wrap style={{ marginBottom: 16, width: '100%' }}>
        <Select
          value={jenis}
          options={JENIS_OPTIONS}
          style={{ minWidth: 280 }}
          onChange={(v) => {
            printValidasi.discard()
            setJenis(v)
            resetHasil()
          }}
        />
        {jenis === JENIS_TELLER ? (
          <Space.Compact style={{ maxWidth: 480, width: '100%' }}>
            <Input
              value={kode}
              onChange={(e) => setKode(e.target.value.replace(/\D/g, '').slice(0, 16))}
              placeholder="Kode transaksi (16 digit)"
              maxLength={16}
              onPressEnter={() => void onLookupTeller()}
            />
            <Button type="primary" loading={loading} onClick={() => void onLookupTeller()}>
              Cari
            </Button>
          </Space.Compact>
        ) : (
          <Space.Compact style={{ maxWidth: 560, width: '100%' }}>
            <Input
              value={identifier}
              onChange={(e) => setIdentifier(e.target.value)}
              placeholder={identifierPlaceholder(jenis)}
              onPressEnter={() => void onLookupJenis()}
            />
            <Button type="primary" loading={loading} onClick={() => void onLookupJenis()}>
              Cari
            </Button>
          </Space.Compact>
        )}
      </Space>

      {kandidatLookup.length > 1 ? (
        <Table
          size="small"
          rowKey={(r) => `${r.jenis}-${r.identifier}-${r.sourceId}`}
          style={{ maxWidth: 860, marginBottom: 16 }}
          pagination={false}
          dataSource={kandidatLookup}
          columns={[
            { title: 'Identifier', dataIndex: 'identifier' },
            { title: 'Keterangan', dataIndex: 'label' },
            { title: 'Tanggal', dataIndex: 'tanggal', width: 120 },
            {
              title: 'Nominal',
              dataIndex: 'nominal',
              align: 'right',
              render: (n: number) => formatRp(n),
            },
            { title: 'Status', dataIndex: 'status', width: 110 },
            {
              title: 'Pilih',
              width: 90,
              render: (_: unknown, row: TransaksiReversalKandidat) => (
                <Button size="small" onClick={() => void onPilihKandidat(row)}>
                  Pilih
                </Button>
              ),
            },
          ]}
        />
      ) : null}

      {detail ? (
        <>
          {!detail.eligible ? (
            <Alert
              type="warning"
              showIcon
              style={{ marginBottom: 16, maxWidth: 860 }}
              message={detail.ineligibleReason ?? 'Tidak eligible'}
            />
          ) : null}
          {turunan ? (
            <Alert
              type="error"
              showIcon
              style={{ marginBottom: 16, maxWidth: 860 }}
              message="Transaksi lanjutan yang memblokir"
              description={
                <ul style={{ margin: 0, paddingLeft: 18 }}>
                  {turunan.map((item) => (
                    <li key={item}>{item}</li>
                  ))}
                </ul>
              }
            />
          ) : null}
          <Descriptions
            bordered
            size="small"
            column={1}
            style={{ maxWidth: 860, marginBottom: 16 }}
            title="Detail transaksi sumber"
          >
            <Descriptions.Item label="Jenis">
              {detail.txnCode ? `${detail.txnCode} — ${detail.txnLabel}` : detail.txnLabel}
            </Descriptions.Item>
            <Descriptions.Item label="Identifier">
              {detail.identifier ?? detail.kodeTransaksi ?? '-'}
            </Descriptions.Item>
            <Descriptions.Item label="Tanggal">{detail.tanggalTransaksi}</Descriptions.Item>
            <Descriptions.Item label="Pemilik">{pemilikTampil(detail)}</Descriptions.Item>
            <Descriptions.Item label="Status">{detail.status}</Descriptions.Item>
            <Descriptions.Item label="Nominal limit">{formatRp(detail.nominal)}</Descriptions.Item>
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
            <Descriptions.Item label="Keterangan transaksi">{detail.keterangan}</Descriptions.Item>
          </Descriptions>

          <Title level={5}>Jurnal sumber</Title>
          {journals ? (
            journals.map((jurnal, idx) => (
              <div key={jurnal.journalEntryId ?? idx} style={{ marginBottom: 16 }}>
                <Paragraph style={{ marginBottom: 8 }}>
                  Jurnal #{jurnal.journalEntryId ?? '-'}
                  {jurnal.eventType ? ` · ${jurnal.eventType}` : ''}
                  {jurnal.keterangan ? ` · ${jurnal.keterangan}` : ''}
                </Paragraph>
                <Table
                  size="small"
                  pagination={false}
                  rowKey={(r) => `${jurnal.journalEntryId}-${r.lineNo}-${r.side}-${r.coaId}`}
                  style={{ maxWidth: 860 }}
                  dataSource={jurnal.lines ?? []}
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
              </div>
            ))
          ) : (
            <Paragraph type="secondary">Jurnal sumber tidak ditemukan.</Paragraph>
          )}

          <Title level={5}>Komplemen yang akan dikembalikan</Title>
          {komplemen ? (
            <Table
              size="small"
              pagination={false}
              rowKey={(r) => `${r.aspek}-${r.sebelum}-${r.sesudah}`}
              style={{ maxWidth: 860, marginBottom: 16 }}
              dataSource={komplemen}
              columns={[
                { title: 'Aspek', dataIndex: 'aspek' },
                { title: 'Sekarang', dataIndex: 'sebelum' },
                { title: 'Setelah reverse', dataIndex: 'sesudah' },
              ]}
            />
          ) : (
            <Paragraph type="secondary">Tidak ada komplemen tambahan.</Paragraph>
          )}

          <Form layout="vertical" style={{ maxWidth: 520 }}>
            <Form.Item label="Alasan reversal" required>
              <Input.TextArea
                rows={3}
                maxLength={1000}
                value={alasan}
                onChange={(e) => setAlasan(e.target.value)}
                placeholder="Alasan wajib diisi (menjadi keterangan user pada jurnal reversal)"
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
            {printValidasi.canPrint && !printValidasi.modalOpen && (
              <Button style={{ marginLeft: 8 }} onClick={printValidasi.reopen}>
                Cetak validasi
              </Button>
            )}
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
          Nominal: {detail ? formatRp(detail.nominal) : '-'} · Identifier:{' '}
          {detail?.identifier ?? detail?.kodeTransaksi ?? '-'}
          {journals ? ` · ${journals.length} jurnal sumber` : ''}
        </Paragraph>
        <Text type="secondary">Alasan: {alasan || '-'}</Text>
      </OtorisasiRequestModal>

      {printValidasi.canPrint && !printValidasi.modalOpen && !detail && (
        <Button style={{ marginTop: 8 }} onClick={printValidasi.reopen}>
          Cetak validasi
        </Button>
      )}

      <PrintValidasiModal
        open={printValidasi.modalOpen}
        header={printValidasi.header}
        onNanti={printValidasi.onNanti}
        onPrinted={printValidasi.onPrinted}
      />
    </div>
  )
}
