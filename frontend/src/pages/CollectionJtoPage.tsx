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
import type { Dayjs } from 'dayjs'
import { listJto, type JtoListItem } from '../api/collection'

const { Title, Paragraph, Text } = Typography
const { RangePicker } = DatePicker

type FilterValues = {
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

export function CollectionJtoPage({ embedded = false }: { embedded?: boolean }) {
  const { message } = App.useApp()
  const [rows, setRows] = useState<JtoListItem[]>([])
  const [tanggalSistem, setTanggalSistem] = useState<string | null>(null)
  const [loading, setLoading] = useState(false)
  const [form] = Form.useForm<FilterValues>()

  const load = async (values?: FilterValues) => {
    setLoading(true)
    try {
      const v = values ?? form.getFieldsValue()
      const range = v.tglRange
      const data = await listJto({
        tglFrom: range?.[0]?.format('YYYY-MM-DD'),
        tglTo: range?.[1]?.format('YYYY-MM-DD'),
        minHariTunggak:
          v.minHariTunggak != null && !Number.isNaN(v.minHariTunggak)
            ? v.minHariTunggak
            : undefined,
        kol: v.kol != null && !Number.isNaN(v.kol) ? v.kol : undefined,
      })
      setTanggalSistem(data.tanggalSistem)
      setRows(data.items)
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
      title: 'Sisa Pokok',
      dataIndex: 'sisaPokok',
      width: 120,
      align: 'right',
      render: (v: number) => formatRp(v),
    },
    {
      title: 'Sisa Bunga',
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
            Section 5.1.1: pantau angsuran jatuh tempo dari jadwal live (
            <Text code>installment_schedules</Text>), bukan snapshot EOD. Default: kontrak{' '}
            <Text strong>ACTIVE</Text>, <Text code>tgl_jto ≤ tanggal sistem</Text>, status bukan{' '}
            <Text code>PAID</Text>. Label status waktu tidak ditampilkan.
          </Paragraph>
        </>
      ) : (
        <Paragraph type="secondary" style={{ marginTop: 0 }}>
          Angsuran jatuh tempo dari jadwal live. Default: kontrak <Text strong>ACTIVE</Text>,{' '}
          <Text code>tgl_jto ≤ tanggal sistem</Text>, belum <Text code>PAID</Text>.
        </Paragraph>
      )}

      <Alert
        type="info"
        showIcon
        style={{ marginBottom: 16 }}
        message={
          loading && !tanggalSistem
            ? 'Memuat…'
            : `Tanggal sistem: ${formatDateId(tanggalSistem)} — ${rows.length} baris`
        }
      />

      <Form
        form={form}
        layout="inline"
        style={{ marginBottom: 16, rowGap: 8 }}
        onFinish={(v) => void load(v)}
      >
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
                form.resetFields()
                void load({})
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
