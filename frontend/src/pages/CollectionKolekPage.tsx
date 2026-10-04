import { useEffect, useState } from 'react'
import {
  Alert,
  App,
  Button,
  Form,
  InputNumber,
  Select,
  Space,
  Table,
  Typography,
} from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { listKolek, type KolekListItem } from '../api/collection'

const { Title, Paragraph, Text } = Typography

type FilterValues = {
  kol?: number | null
  minHariTunggak?: number | null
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

export function CollectionKolekPage({ embedded = false }: { embedded?: boolean }) {
  const { message } = App.useApp()
  const [rows, setRows] = useState<KolekListItem[]>([])
  const [tanggalSistem, setTanggalSistem] = useState<string | null>(null)
  const [loading, setLoading] = useState(false)
  const [form] = Form.useForm<FilterValues>()

  const load = async (values?: FilterValues) => {
    setLoading(true)
    try {
      const v = values ?? form.getFieldsValue()
      const data = await listKolek({
        kol: v.kol != null && !Number.isNaN(v.kol) ? v.kol : undefined,
        minHariTunggak:
          v.minHariTunggak != null && !Number.isNaN(v.minHariTunggak)
            ? v.minHariTunggak
            : undefined,
      })
      setTanggalSistem(data.tanggalSistem)
      setRows(data.items)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat list Kolek')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  const columns: ColumnsType<KolekListItem> = [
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
      title: 'KOL',
      dataIndex: 'kolSaatIni',
      width: 70,
      align: 'center',
      render: (v: number | null) => (v == null ? '-' : v),
    },
    {
      title: 'Hari Tunggak (max)',
      dataIndex: 'maxHariTunggak',
      width: 140,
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
      render: (_: unknown, r: KolekListItem) =>
        formatRp(r.sisaPokok + r.sisaBunga + r.denda),
    },
    {
      title: 'Saldo Berjalan',
      dataIndex: 'saldoBerjalan',
      width: 130,
      align: 'right',
      render: (v: number) => formatRp(v),
    },
  ]

  return (
    <div>
      {!embedded ? (
        <>
          <Title level={3} style={{ marginTop: 0 }}>
            Collection — Kolek
          </Title>
          <Paragraph type="secondary">
            Section 5.1.2: tampilan <Text strong>per kontrak</Text> (blueprint §5.9). KOL ={' '}
            <Text code>kol_saat_ini</Text> (band dari MAX hari tunggak di EOD). Default: kontrak{' '}
            <Text strong>ACTIVE</Text>. Drill-down jadwal menyusul.
          </Paragraph>
        </>
      ) : (
        <Paragraph type="secondary" style={{ marginTop: 0 }}>
          Tampilan <Text strong>per kontrak</Text>. KOL dari <Text code>kol_saat_ini</Text> (band
          hari tunggak EOD). Default: kontrak <Text strong>ACTIVE</Text>.
        </Paragraph>
      )}

      <Alert
        type="info"
        showIcon
        style={{ marginBottom: 16 }}
        message={
          loading && !tanggalSistem
            ? 'Memuat…'
            : `Tanggal sistem: ${formatDateId(tanggalSistem)} — ${rows.length} kontrak`
        }
      />

      <Form
        form={form}
        layout="inline"
        style={{ marginBottom: 16, rowGap: 8 }}
        onFinish={(v) => void load(v)}
      >
        <Form.Item name="kol" label="KOL">
          <Select
            allowClear
            style={{ width: 90 }}
            placeholder="Semua"
            options={[1, 2, 3, 4, 5].map((k) => ({ value: k, label: String(k) }))}
          />
        </Form.Item>
        <Form.Item name="minHariTunggak" label="Min. hari tunggak">
          <InputNumber min={0} style={{ width: 100 }} placeholder="0" />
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
        rowKey="loanContractId"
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
