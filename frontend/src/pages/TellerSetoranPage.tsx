import { useState } from 'react'
import {
  Alert,
  Button,
  Form,
  Input,
  InputNumber,
  Select,
  Table,
  Typography,
  message,
} from 'antd'
import type { ColumnsType } from 'antd/es/table'
import {
  createSetoran,
  listSetoranByLoan,
  lookupRekeningTeller,
  type TellerDeposit,
  type TellerRekeningLookup,
} from '../api/teller'

const { Title, Paragraph, Text } = Typography

type FormValues = {
  nomorRekeningKredit: string
  nominal: number
  metode: 'TUNAI' | 'TRANSFER'
  keterangan: string
}

function formatRp(n: number | null | undefined) {
  if (n == null) return '-'
  return `Rp ${n.toLocaleString('id-ID')}`
}

export function TellerSetoranPage() {
  const [lookup, setLookup] = useState<TellerRekeningLookup | null>(null)
  const [histori, setHistori] = useState<TellerDeposit[]>([])
  const [looking, setLooking] = useState(false)
  const [saving, setSaving] = useState(false)
  const [form] = Form.useForm<FormValues>()

  const doLookup = async () => {
    const norek = (form.getFieldValue('nomorRekeningKredit') as string | undefined)?.trim()
    if (!norek) {
      message.warning('Nomor rekening kredit wajib diisi')
      return
    }
    setLooking(true)
    try {
      const res = await lookupRekeningTeller(norek)
      setLookup(res)
      setHistori(await listSetoranByLoan(res.loanContractId))
      form.setFieldsValue({ nomorRekeningKredit: res.nomorRekeningKredit })
    } catch (err) {
      setLookup(null)
      setHistori([])
      message.error(err instanceof Error ? err.message : 'Gagal lookup')
    } finally {
      setLooking(false)
    }
  }

  const onSubmit = async () => {
    const values = await form.validateFields()
    if (!lookup) {
      message.warning('Lookup rekening dulu sebelum setor')
      return
    }
    setSaving(true)
    try {
      const res = await createSetoran({
        nomorRekeningKredit: lookup.nomorRekeningKredit,
        nominal: values.nominal,
        metode: values.metode,
        keterangan: values.keterangan.trim(),
      })
      message.success(res.message)
      const refreshed = await lookupRekeningTeller(lookup.nomorRekeningKredit)
      setLookup(refreshed)
      setHistori(await listSetoranByLoan(refreshed.loanContractId))
      form.setFieldsValue({ nominal: undefined, keterangan: undefined })
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal setoran')
    } finally {
      setSaving(false)
    }
  }

  const columns: ColumnsType<TellerDeposit> = [
    { title: 'Tanggal', dataIndex: 'tanggalSetor', width: 120 },
    { title: 'Metode', dataIndex: 'metode', width: 100 },
    {
      title: 'Nominal',
      dataIndex: 'nominal',
      width: 140,
      render: (v: number) => formatRp(v),
    },
    { title: 'Status', dataIndex: 'status', width: 100 },
    { title: 'Keterangan', dataIndex: 'keterangan' },
  ]

  return (
    <div>
      <Title level={3} style={{ marginTop: 0 }}>
        Teller — Setoran
      </Title>
      <Paragraph type="secondary">
        Skeleton Section 4A.1: lookup rekening ACTIVE → TUNAI/TRANSFER → saldo titipan. Overlimit =
        Section 4A.2. Gate COA = Master Teller.
      </Paragraph>

      <Form form={form} layout="vertical" style={{ maxWidth: 520 }}>
        <Form.Item
          name="nomorRekeningKredit"
          label="Nomor rekening kredit"
          rules={[{ required: true, message: 'Nomor rekening kredit wajib diisi' }]}
        >
          <Input
            placeholder="Contoh: 0100001"
            onPressEnter={() => void doLookup()}
            addonAfter={
              <Button type="link" loading={looking} onClick={() => void doLookup()} style={{ padding: 0 }}>
                Cari
              </Button>
            }
          />
        </Form.Item>

        {lookup && (
          <Alert
            type="info"
            showIcon
            style={{ marginBottom: 16 }}
            message={
              <div>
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
        )}

        <Form.Item
          name="nominal"
          label="Nominal"
          rules={[{ required: true, message: 'Nominal wajib diisi' }]}
        >
          <InputNumber style={{ width: '100%' }} min={0.01} step={1000} />
        </Form.Item>

        <Form.Item
          name="metode"
          label="Metode pembayaran"
          rules={[{ required: true, message: 'Metode pembayaran wajib dipilih' }]}
        >
          <Select
            options={[
              { value: 'TUNAI', label: 'TUNAI' },
              { value: 'TRANSFER', label: 'TRANSFER' },
            ]}
            placeholder="Pilih metode"
          />
        </Form.Item>

        <Form.Item
          name="keterangan"
          label="Keterangan"
          rules={[{ required: true, message: 'Keterangan wajib diisi' }]}
        >
          <Input.TextArea rows={2} maxLength={1000} />
        </Form.Item>

        <Button type="primary" loading={saving} onClick={() => void onSubmit()}>
          Setor
        </Button>
      </Form>

      {lookup && (
        <>
          <Title level={5} style={{ marginTop: 32 }}>
            Histori setoran
          </Title>
          <Table
            rowKey="id"
            size="small"
            pagination={{ pageSize: 8 }}
            columns={columns}
            dataSource={histori}
          />
        </>
      )}
    </div>
  )
}
