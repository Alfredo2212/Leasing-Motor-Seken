import { useEffect, useState } from 'react'
import {
  Alert,
  App,
  Button,
  DatePicker,
  Form,
  InputNumber,
  Select,
  Space,
  Table,
  Typography,
} from 'antd'
import type { ColumnsType } from 'antd/es/table'
import dayjs, { type Dayjs } from 'dayjs'
import { listJto, type JtoAsOfMode, type JtoListItem } from '../api/collection'

const { Title, Paragraph, Text } = Typography
const { RangePicker } = DatePicker

type FilterValues = {
  asOf?: Dayjs | null
  tglRange?: [Dayjs, Dayjs] | null
  minHariTunggak?: number | null
  kol?: number | null
}

function formatDateId(iso: string | null | undefined) {
  if (!iso) return '-'
  const [y, m, d] = iso.split('-')
  if (!y || !m || !d) return iso
  return `${d}/${m}/${y}`
}

function formatRp(n: number | null | undefined) {
  if (n == null) return '-'
  return n.toLocaleString('id-ID')
}

function modeAlert(
  mode: JtoAsOfMode | null,
  tanggalSistem: string | null,
  asOf: string | null,
  rowCount: number,
  loading: boolean,
): { type: 'info' | 'warning'; message: string } {
  if (loading && !mode) {
    return { type: 'info', message: 'Memuat…' }
  }
  const t = formatDateId(asOf)
  const s = formatDateId(tanggalSistem)
  if (mode === 'PROJECTION') {
    return {
      type: 'warning',
      message: `Proyeksi — asumsi tidak ada pembayaran hingga tanggal ${t} — ${rowCount} baris`,
    }
  }
  if (mode === 'SNAPSHOT') {
    return {
      type: 'info',
      message: `Posisi historis EOD per tanggal ${t} — ${rowCount} baris (tanggal sistem: ${s})`,
    }
  }
  return {
    type: 'info',
    message: `Tanggal laporan: ${t} (live) — tanggal sistem: ${s} — ${rowCount} baris`,
  }
}

export function CollectionJtoPage({ embedded = false }: { embedded?: boolean }) {
  const { message } = App.useApp()
  const [rows, setRows] = useState<JtoListItem[]>([])
  const [tanggalSistem, setTanggalSistem] = useState<string | null>(null)
  const [asOfLoaded, setAsOfLoaded] = useState<string | null>(null)
  const [mode, setMode] = useState<JtoAsOfMode | null>(null)
  const [loading, setLoading] = useState(false)
  const [form] = Form.useForm<FilterValues>()

  const load = async (values?: FilterValues) => {
    setLoading(true)
    try {
      const v = values ?? form.getFieldsValue()
      const range = v.tglRange
      const asOfDay = v.asOf
      const data = await listJto({
        asOf: asOfDay?.isValid() ? asOfDay.format('YYYY-MM-DD') : undefined,
        tglFrom: range?.[0]?.format('YYYY-MM-DD'),
        tglTo: range?.[1]?.format('YYYY-MM-DD'),
        minHariTunggak:
          v.minHariTunggak != null && !Number.isNaN(v.minHariTunggak)
            ? v.minHariTunggak
            : undefined,
        kol: v.kol != null && !Number.isNaN(v.kol) ? v.kol : undefined,
      })
      setTanggalSistem(data.tanggalSistem)
      setAsOfLoaded(data.asOf)
      setMode(data.mode)
      setRows(data.items)
      // Sinkronkan picker ke asOf yang dipakai server (default = tanggal sistem).
      if (!asOfDay?.isValid()) {
        form.setFieldsValue({ asOf: dayjs(data.asOf) })
      }
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat list JTO')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  const alert = modeAlert(mode, tanggalSistem, asOfLoaded, rows.length, loading)

  const columns: ColumnsType<JtoListItem> = [
    {
      title: 'No. Rekening',
      dataIndex: 'nomorRekeningKredit',
      width: 140,
      render: (v: string | null) => v || '-',
    },
    {
      title: 'No. Kontrak',
      dataIndex: 'nomorKontrak',
      width: 140,
      render: (v: string | null) => v || '-',
    },
    {
      title: 'Nama Debitur',
      dataIndex: 'debtorNama',
      ellipsis: true,
    },
    {
      title: 'No. Angs.',
      dataIndex: 'noAngsuran',
      width: 90,
      align: 'right',
    },
    {
      title: 'Tgl JTO',
      dataIndex: 'tglJatuhTempo',
      width: 110,
      render: (v: string) => formatDateId(v),
    },
    {
      title: 'Hari Tunggak',
      dataIndex: 'hariTunggak',
      width: 110,
      align: 'right',
    },
    {
      title: 'Tgk Pokok',
      dataIndex: 'sisaPokok',
      width: 120,
      align: 'right',
      render: (v: number) => formatRp(v),
    },
    {
      title: 'Tgk Bunga',
      dataIndex: 'sisaBunga',
      width: 120,
      align: 'right',
      render: (v: number) => formatRp(v),
    },
    {
      title: 'Denda',
      dataIndex: 'denda',
      width: 110,
      align: 'right',
      render: (v: number) => formatRp(v),
    },
    {
      title: 'Total Tgk',
      key: 'totalTgk',
      width: 120,
      align: 'right',
      render: (_: unknown, r: JtoListItem) =>
        formatRp(r.sisaPokok + r.sisaBunga + r.denda),
    },
    {
      title: 'KOL',
      dataIndex: 'kolSaatIni',
      width: 70,
      align: 'center',
      render: (v: number | null) => (v == null ? '-' : v),
    },
  ]

  return (
    <div>
      {!embedded ? (
        <>
          <Title level={3} style={{ marginTop: 0 }}>
            Collection — JTO
          </Title>
          <Paragraph type="secondary">
            Section 5.1.1: pantau angsuran jatuh tempo. Pilih{' '}
            <Text strong>Tanggal laporan</Text> untuk posisi live, historis EOD, atau proyeksi.
            Default: kontrak <Text strong>ACTIVE</Text>, status bukan <Text code>PAID</Text>.
          </Paragraph>
        </>
      ) : (
        <Paragraph type="secondary" style={{ marginTop: 0 }}>
          Angsuran jatuh tempo per tanggal laporan. Default: kontrak <Text strong>ACTIVE</Text>,
          belum <Text code>PAID</Text>.
        </Paragraph>
      )}

      <Alert type={alert.type} showIcon style={{ marginBottom: 16 }} message={alert.message} />

      <Form
        form={form}
        layout="inline"
        style={{ marginBottom: 16, rowGap: 8 }}
        onFinish={(v) => void load(v)}
      >
        <Form.Item name="asOf" label="Tanggal laporan">
          <DatePicker format="DD/MM/YYYY" allowClear={false} />
        </Form.Item>
        <Form.Item name="tglRange" label="Rentang JTO">
          <RangePicker format="DD/MM/YYYY" allowEmpty={[true, true]} />
        </Form.Item>
        <Form.Item name="minHariTunggak" label="Min. hari tunggak">
          <InputNumber min={0} style={{ width: 100 }} placeholder="0" />
        </Form.Item>
        <Form.Item name="kol" label="KOL">
          <Select
            allowClear
            style={{ width: 90 }}
            placeholder="Semua"
            options={[1, 2, 3, 4, 5].map((k) => ({ value: k, label: String(k) }))}
          />
        </Form.Item>
        <Form.Item>
          <Space>
            <Button type="primary" htmlType="submit" loading={loading}>
              Terapkan filter
            </Button>
            <Button
              onClick={() => {
                const resetAsOf = tanggalSistem ? dayjs(tanggalSistem) : undefined
                form.resetFields()
                if (resetAsOf) {
                  form.setFieldsValue({ asOf: resetAsOf })
                  void load({ asOf: resetAsOf })
                } else {
                  void load({})
                }
              }}
              disabled={loading}
            >
              Reset
            </Button>
          </Space>
        </Form.Item>
      </Form>

      <Table
        rowKey="scheduleId"
        loading={loading}
        columns={columns}
        dataSource={rows}
        size="small"
        scroll={{ x: 1100 }}
        pagination={{ pageSize: 20, showSizeChanger: true }}
      />
    </div>
  )
}
