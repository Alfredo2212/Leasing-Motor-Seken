import { useCallback, useEffect, useMemo, useState } from 'react'
import {
  App,
  Button,
  Form,
  Select,
  Space,
  Table,
  Tabs,
  Tag,
  Typography,
} from 'antd'
import type { ColumnsType } from 'antd/es/table'
import {
  listLaporanPersediaan,
  type LaporanPersediaanListItem,
} from '../../api/laporanPersediaan'
import type { PersediaanJenis } from '../../api/persediaan'
import { useLaporanColumnPrefs } from '../../hooks/useLaporanColumnPrefs'
import { formatRp } from '../../utils/formatMoney'
import { exportLaporanPersediaanExcel } from '../../utils/laporanPersediaanExport'

const { Title, Paragraph, Text } = Typography

const STATUS_DEFAULT = 'AKTIF'
const STATUS_SEMUA = 'SEMUA'

const STATUS_OPTIONS = [
  { value: 'AKTIF', label: 'Aktif' },
  { value: 'DIPINDAHKAN_AGUNAN', label: 'Dipindahkan Agunan' },
  { value: STATUS_SEMUA, label: 'Semua' },
]

type FilterValues = {
  status?: string
}

function formatDateId(iso: string | null | undefined) {
  if (!iso) return '—'
  const [y, m, d] = iso.split('-')
  if (!y || !m || !d) return iso
  return `${d}/${m}/${y}`
}

function userDisplay(row: LaporanPersediaanListItem) {
  const nama = row.userNama?.trim()
  const username = row.userUsername?.trim()
  if (nama && username) return `${nama} (${username})`
  return nama || username || (row.userTransaksiId != null ? `#${row.userTransaksiId}` : '—')
}

function statusTag(status: string) {
  if (status === 'AKTIF') return <Tag color="success">AKTIF</Tag>
  if (status === 'DIPINDAHKAN_AGUNAN') return <Tag color="default">DIPINDAHKAN_AGUNAN</Tag>
  return <Tag>{status}</Tag>
}

function statusFilterLabel(status: string | undefined) {
  if (status === 'AKTIF') return 'Aktif'
  if (status === 'DIPINDAHKAN_AGUNAN') return 'Dipindahkan Agunan'
  return 'Semua'
}

function statusToApiParam(status: string | undefined): string {
  const v = (status ?? STATUS_DEFAULT).trim()
  if (!v || v === STATUS_SEMUA) return STATUS_SEMUA
  return v
}

export function LaporanPersediaanPage() {
  const { message } = App.useApp()
  const [jenis, setJenis] = useState<PersediaanJenis>('KENDARAAN')
  const [items, setItems] = useState<LaporanPersediaanListItem[]>([])
  const [tanggalSistem, setTanggalSistem] = useState<string>('')
  const [loading, setLoading] = useState(false)
  const [form] = Form.useForm<FilterValues>()
  const { exportColumns } = useLaporanColumnPrefs('PERSEDIAAN')

  const load = useCallback(async () => {
    const values = form.getFieldsValue()
    setLoading(true)
    try {
      const res = await listLaporanPersediaan({
        jenis,
        status: statusToApiParam(values.status),
      })
      setItems(res.items)
      setTanggalSistem(res.tanggalSistem)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat Laporan Persediaan')
      setItems([])
    } finally {
      setLoading(false)
    }
  }, [form, jenis, message])

  useEffect(() => {
    form.setFieldsValue({ status: STATUS_DEFAULT })
  }, [form])

  useEffect(() => {
    void load()
  }, [load])

  const statusLabel = statusFilterLabel(form.getFieldValue('status'))

  const columns: ColumnsType<LaporanPersediaanListItem> = useMemo(
    () => [
      {
        title: 'No',
        width: 48,
        render: (_v, _r, i) => i + 1,
      },
      { title: 'ID', dataIndex: 'id', width: 70 },
      {
        title: 'Tanggal',
        dataIndex: 'tanggalSet',
        width: 110,
        render: (v: string) => formatDateId(v),
      },
      { title: 'Ringkasan', dataIndex: 'ringkasan' },
      {
        title: 'Harga',
        dataIndex: 'harga',
        width: 140,
        align: 'right',
        render: (v: number) => formatRp(v),
      },
      {
        title: 'Status',
        dataIndex: 'status',
        width: 160,
        render: (v: string) => statusTag(v),
      },
      {
        title: 'COA Debet',
        dataIndex: 'coaDebetLabel',
        width: 180,
        ellipsis: true,
        render: (v: string | null, r) => v || (r.coaDebetId != null ? `#${r.coaDebetId}` : '—'),
      },
      {
        title: 'COA Kredit',
        dataIndex: 'coaKreditLabel',
        width: 180,
        ellipsis: true,
        render: (v: string | null, r) => v || (r.coaKreditId != null ? `#${r.coaKreditId}` : '—'),
      },
      { title: 'Cabang', dataIndex: 'kodeCabang', width: 80 },
      {
        title: 'User',
        width: 160,
        ellipsis: true,
        render: (_v, r) => userDisplay(r),
      },
      { title: 'Foto', dataIndex: 'jumlahFoto', width: 60 },
    ],
    [],
  )

  return (
    <div style={{ padding: 16 }}>
      <Title level={4} style={{ marginTop: 0 }}>
        Laporan Persediaan
      </Title>
      <Paragraph type="secondary">
        Daftar stok Persediaan. Default filter status Aktif. Item yang sudah dijadikan Agunan
        berstatus DIPINDAHKAN_AGUNAN — pilih filter atau Semua untuk menampilkannya. Kunci Master
        Laporan TERBATAS: PERSEDIAAN (scope cabang penuh di Section 15).
      </Paragraph>

      <Tabs
        activeKey={jenis}
        onChange={(k) => setJenis(k as PersediaanJenis)}
        items={[
          { key: 'KENDARAAN', label: 'Kendaraan' },
          { key: 'LAINNYA', label: 'Lainnya' },
        ]}
        style={{ marginBottom: 8 }}
      />

      <Form
        form={form}
        layout="inline"
        initialValues={{ status: STATUS_DEFAULT }}
        style={{ marginBottom: 16 }}
        onFinish={() => void load()}
      >
        <Form.Item name="status" label="Status">
          <Select style={{ width: 200 }} options={STATUS_OPTIONS} />
        </Form.Item>
        <Form.Item>
          <Space>
            <Button type="primary" htmlType="submit" loading={loading}>
              Tampilkan
            </Button>
            <Button
              disabled={items.length === 0}
              onClick={() =>
                exportLaporanPersediaanExcel({
                  items,
                  jenis,
                  statusLabel,
                  tanggalSistem,
                  columns: exportColumns,
                })
              }
            >
              Export Excel
            </Button>
          </Space>
        </Form.Item>
      </Form>

      <Text type="secondary" style={{ display: 'block', marginBottom: 8 }}>
        Tanggal sistem: {formatDateId(tanggalSistem) || '—'} · {items.length} baris · filter{' '}
        {statusLabel}
      </Text>

      <Table
        rowKey="id"
        size="small"
        loading={loading}
        columns={columns}
        dataSource={items}
        pagination={{ pageSize: 20, showSizeChanger: true }}
        scroll={{ x: 1100 }}
      />
    </div>
  )
}
