import { useState } from 'react'
import {
  Alert,
  App,
  Button,
  Form,
  Input,
  InputNumber,
  Table,
  Typography,
} from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { useAuth } from '../auth/AuthContext'
import type { KreditListItem } from '../api/kredit'
import { listKandidat, type OtorisasiKandidat } from '../api/otorisasi'
import {
  createPemindahbukuan,
  listPemindahbukuanByLoan,
  lookupRekeningPemindahbukuan,
  type TransaksiRekeningLookup,
  type TransaksiTransfer,
} from '../api/transaksi'
import { RekeningKreditSearchInput } from '../components/form/RekeningKreditSearchInput'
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

type FormValues = {
  nomorRekeningSumber: string
  nomorRekeningTujuan: string
  nominal: number
  keterangan: string
}

function needsOtor(limit: number | null | undefined, nominal: number): boolean {
  if (limit == null) return true
  return nominal > limit
}

function rekeningAlert(lookup: TransaksiRekeningLookup, label: string) {
  return (
    <Alert
      type="info"
      showIcon
      style={{ marginBottom: 16 }}
      message={
        <div>
          <div>
            <Text strong>{label}</Text>
          </div>
          <div>
            Nasabah: {lookup.debtorCif ?? '-'} — {lookup.debtorNama ?? '-'}
          </div>
          <div>
            Kontrak: {lookup.nomorKontrak ?? '-'} / {lookup.noReferensiInternal} [{lookup.status}]
          </div>
          <div>
            <Text strong>Saldo titipan: {formatRp(lookup.saldoTitipan)}</Text>
          </div>
          <div>Tanggal sistem: {lookup.tanggalSistem} (auto, read-only)</div>
        </div>
      }
    />
  )
}

export function TransaksiPemindahbukuanPage() {
  const { message } = App.useApp()
  const { user } = useAuth()
  const printValidasi = usePrintValidasi()
  const [lookupSumber, setLookupSumber] = useState<TransaksiRekeningLookup | null>(null)
  const [lookupTujuan, setLookupTujuan] = useState<TransaksiRekeningLookup | null>(null)
  const [histori, setHistori] = useState<TransaksiTransfer[]>([])
  const [lookingSumber, setLookingSumber] = useState(false)
  const [lookingTujuan, setLookingTujuan] = useState(false)
  const [saving, setSaving] = useState(false)
  const [otorOpen, setOtorOpen] = useState(false)
  const [kandidat, setKandidat] = useState<OtorisasiKandidat[]>([])
  const [pendingValues, setPendingValues] = useState<FormValues | null>(null)
  const [form] = Form.useForm<FormValues>()

  const limitPemindahbukuan = user?.limits?.limitPemindahbukuan ?? null

  const refreshHistori = async (loanContractId: number) => {
    setHistori(await listPemindahbukuanByLoan(loanContractId))
  }

  const doLookupSumber = async (norekOverride?: string) => {
    const norek =
      (norekOverride ?? (form.getFieldValue('nomorRekeningSumber') as string | undefined))?.trim()
    if (!norek) {
      message.warning('Nomor rekening sumber wajib diisi')
      return
    }
    printValidasi.discard()
    setLookingSumber(true)
    try {
      const res = await lookupRekeningPemindahbukuan(norek)
      setLookupSumber(res)
      form.setFieldsValue({ nomorRekeningSumber: res.nomorRekeningKredit })
      await refreshHistori(res.loanContractId)
    } catch (err) {
      setLookupSumber(null)
      setHistori([])
      message.error(err instanceof Error ? err.message : 'Gagal lookup sumber')
    } finally {
      setLookingSumber(false)
    }
  }

  const doLookupTujuan = async (norekOverride?: string) => {
    const norek =
      (norekOverride ?? (form.getFieldValue('nomorRekeningTujuan') as string | undefined))?.trim()
    if (!norek) {
      message.warning('Nomor rekening tujuan wajib diisi')
      return
    }
    printValidasi.discard()
    setLookingTujuan(true)
    try {
      const res = await lookupRekeningPemindahbukuan(norek)
      setLookupTujuan(res)
      form.setFieldsValue({ nomorRekeningTujuan: res.nomorRekeningKredit })
    } catch (err) {
      setLookupTujuan(null)
      message.error(err instanceof Error ? err.message : 'Gagal lookup tujuan')
    } finally {
      setLookingTujuan(false)
    }
  }

  const onSumberPicked = async (item: KreditListItem) => {
    const norek = item.nomorRekeningKredit?.trim()
    if (!norek) {
      message.warning('Rekening tidak memiliki nomor rekening kredit')
      return
    }
    form.setFieldsValue({ nomorRekeningSumber: norek })
    await doLookupSumber(norek)
  }

  const onSumberCleared = () => {
    printValidasi.discard()
    setLookupSumber(null)
    setHistori([])
  }

  const onTujuanPicked = async (item: KreditListItem) => {
    const norek = item.nomorRekeningKredit?.trim()
    if (!norek) {
      message.warning('Rekening tidak memiliki nomor rekening kredit')
      return
    }
    form.setFieldsValue({ nomorRekeningTujuan: norek })
    await doLookupTujuan(norek)
  }

  const onTujuanCleared = () => {
    printValidasi.discard()
    setLookupTujuan(null)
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

  const refreshAfterPost = async () => {
    if (!lookupSumber || !lookupTujuan) return
    const [s, t] = await Promise.all([
      lookupRekeningPemindahbukuan(lookupSumber.nomorRekeningKredit),
      lookupRekeningPemindahbukuan(lookupTujuan.nomorRekeningKredit),
    ])
    setLookupSumber(s)
    setLookupTujuan(t)
    await refreshHistori(s.loanContractId)
    form.setFieldsValue({ nominal: undefined, keterangan: undefined })
  }

  const openOtorWindow = async (values: FormValues) => {
    try {
      const list = await listKandidat('OTOR_TRANSAKSI', values.nominal, 'PEMINDAHBUKUAN')
      setKandidat(list)
      setPendingValues(values)
      setOtorOpen(true)
      if (list.length === 0) {
        message.warning('Tidak ada tukang otor dengan limit mencukupi.')
      } else {
        message.info('Nominal melebihi limit transaksi. Pilih tukang otor.')
      }
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat kandidat otor')
    }
  }

  const onSubmit = async () => {
    const values = await form.validateFields()
    if (!lookupSumber || !lookupTujuan) {
      message.warning('Lookup rekening sumber dan tujuan dulu')
      return
    }
    if (lookupSumber.loanContractId === lookupTujuan.loanContractId) {
      message.error('Rekening sumber dan tujuan harus berbeda')
      return
    }
    if (values.nominal > lookupSumber.saldoTitipan) {
      message.error(
        `Saldo titipan sumber tidak mencukupi. Saldo: ${formatRp(lookupSumber.saldoTitipan)}, nominal: ${formatRp(values.nominal)}.`,
      )
      return
    }
    printValidasi.discard()
    if (needsOtor(limitPemindahbukuan, values.nominal)) {
      await openOtorWindow(values)
      return
    }
    setSaving(true)
    try {
      const res = await createPemindahbukuan({
        nomorRekeningSumber: lookupSumber.nomorRekeningKredit,
        nomorRekeningTujuan: lookupTujuan.nomorRekeningKredit,
        nominal: values.nominal,
        keterangan: values.keterangan.trim(),
      })
      message.success(res.message)
      offerPrintIfPosted(res.status, res.printValidasi)
      await refreshAfterPost()
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal pemindahbukuan')
    } finally {
      setSaving(false)
    }
  }

  const submitWithOtor = async (
    jalur: 'REMOTE' | 'MEJA',
    v: OtorisasiRequestSubmitValues,
  ) => {
    if (!lookupSumber || !lookupTujuan || !pendingValues) return
    printValidasi.discard()
    try {
      setSaving(true)
      const res = await createPemindahbukuan({
        nomorRekeningSumber: lookupSumber.nomorRekeningKredit,
        nomorRekeningTujuan: lookupTujuan.nomorRekeningKredit,
        nominal: pendingValues.nominal,
        keterangan: pendingValues.keterangan.trim(),
        assigneeUserId: v.assigneeUserId,
        jalur,
        password: v.password,
      })
      message.success(res.message)
      setOtorOpen(false)
      setPendingValues(null)
      offerPrintIfPosted(res.status, res.printValidasi)
      if (res.status === 'POSTED') {
        await refreshAfterPost()
      } else {
        form.setFieldsValue({ nominal: undefined, keterangan: undefined })
      }
    } catch (err) {
      if (err instanceof Error) message.error(err.message)
    } finally {
      setSaving(false)
    }
  }

  const columns: ColumnsType<TransaksiTransfer> = [
    { title: 'Tanggal', dataIndex: 'tanggalTransfer', width: 120 },
    { title: 'Dari', dataIndex: 'nomorRekeningSumber', width: 120 },
    { title: 'Ke', dataIndex: 'nomorRekeningTujuan', width: 120 },
    {
      title: 'Nominal',
      dataIndex: 'nominal',
      width: 150,
      align: 'right',
      className: journalDenseStyles.amountCell,
      onCell: () => ({ className: journalDenseStyles.amountCell }),
      render: (v: number) => formatRp(v),
    },
    { title: 'Status', dataIndex: 'status', width: 100 },
    { title: 'Keterangan', dataIndex: 'keterangan' },
  ]

  return (
    <div>
      <Title level={3} style={{ marginTop: 0 }}>
        Transaksi Pemindahbukuan
      </Title>
      <Paragraph type="secondary">
        Pindahkan saldo titipan antar rekening kredit aktif (COA Titipan Nasabah). Limit
        Pemindahbukuan Anda:{' '}
        {limitPemindahbukuan == null ? 'kosong (semua wajib otor)' : formatRp(limitPemindahbukuan)}
      </Paragraph>

      <Form form={form} layout="vertical" style={{ maxWidth: 560 }}>
        <Form.Item
          name="nomorRekeningSumber"
          label="Nomor rekening sumber"
          extra="Cari no. rekening / nama / CIF (min. 4 karakter)."
          rules={[{ required: true, message: 'Nomor rekening sumber wajib diisi' }]}
        >
          <RekeningKreditSearchInput
            loading={lookingSumber}
            activeOnly
            onPicked={(item) => void onSumberPicked(item)}
            onCleared={onSumberCleared}
          />
        </Form.Item>
        {lookupSumber && rekeningAlert(lookupSumber, 'Rekening sumber')}

        <Form.Item
          name="nomorRekeningTujuan"
          label="Nomor rekening tujuan"
          extra="Cari no. rekening / nama / CIF (min. 4 karakter)."
          rules={[{ required: true, message: 'Nomor rekening tujuan wajib diisi' }]}
        >
          <RekeningKreditSearchInput
            loading={lookingTujuan}
            activeOnly
            onPicked={(item) => void onTujuanPicked(item)}
            onCleared={onTujuanCleared}
          />
        </Form.Item>
        {lookupTujuan && rekeningAlert(lookupTujuan, 'Rekening tujuan')}

        <Form.Item
          name="nominal"
          label="Nominal"
          rules={[{ required: true, message: 'Nominal wajib diisi' }]}
        >
          <InputNumber style={{ width: '100%' }} min={0.01} step={1000} />
        </Form.Item>

        <Form.Item
          name="keterangan"
          label="Keterangan"
          rules={[{ required: true, message: 'Keterangan wajib diisi' }]}
        >
          <Input.TextArea rows={2} maxLength={1000} />
        </Form.Item>

        <Button type="primary" loading={saving} onClick={() => void onSubmit()}>
          Pindahkan
        </Button>
        {printValidasi.canPrint && !printValidasi.modalOpen && (
          <Button style={{ marginLeft: 8 }} onClick={printValidasi.reopen}>
            Cetak validasi
          </Button>
        )}
      </Form>

      {lookupSumber && (
        <>
          <Title level={5} style={{ marginTop: 32 }}>
            Histori pemindahbukuan (rekening sumber)
          </Title>
          <Table
            rowKey="id"
            size="small"
            pagination={{ pageSize: 8 }}
            columns={columns}
            dataSource={histori}
            scroll={{ x: 760 }}
          />
        </>
      )}

      <OtorisasiRequestModal
        title="Window otor — Pemindahbukuan overlimit"
        open={otorOpen}
        onCancel={() => setOtorOpen(false)}
        kandidat={kandidat}
        loading={saving}
        assigneePlaceholder="User ber-hak otorisasi transaksi + limit pemindahbukuan ≥ nominal"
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
