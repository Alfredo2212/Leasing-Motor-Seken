import { useEffect, useState } from 'react'
import { App, Button, DatePicker, Input, Select, Space, Table, Typography } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import dayjs from 'dayjs'
import { useNavigate } from 'react-router-dom'
import {
  exportLaporanCollectorExcel,
  exportLaporanCollectorPdf,
  listCollectorSubmitters,
  listLaporanCollector,
  type CollectorSubmitterOption,
  type LaporanCollectorListItem,
  type LaporanCollectorQuery,
} from '../../api/laporanCollector'
import { useBranding } from '../../branding/BrandingContext'
import { SettingPageLayout } from '../setting/SettingPageLayout'
import { SolutionOutlined } from '@ant-design/icons'

function formatWib(iso: string | null | undefined): string {
  if (!iso) return '—'
  return new Intl.DateTimeFormat('id-ID', {
    timeZone: 'Asia/Jakarta',
    dateStyle: 'medium',
    timeStyle: 'short',
  }).format(new Date(iso))
}

function jenisLabel(jenis: string): string {
  if (jenis === 'TELEPON') return 'Telepon'
  if (jenis === 'KUNJUNGAN') return 'Kunjungan'
  if (jenis === 'SP') return 'SP'
  return jenis
}

export function LaporanCollectorListPage() {
  const { message } = App.useApp()
  const { edgeLicensed } = useBranding()
  const navigate = useNavigate()
  const [items, setItems] = useState<LaporanCollectorListItem[]>([])
  const [loading, setLoading] = useState(false)
  const [q, setQ] = useState('')
  const [range, setRange] = useState<[dayjs.Dayjs, dayjs.Dayjs] | null>(null)
  const [submitterId, setSubmitterId] = useState<number | undefined>()
  const [submitters, setSubmitters] = useState<CollectorSubmitterOption[]>([])

  const query = (): LaporanCollectorQuery => ({
    q: q.trim() || undefined,
    from: range?.[0]?.format('YYYY-MM-DD'),
    to: range?.[1]?.format('YYYY-MM-DD'),
    submitterId,
  })

  const load = async () => {
    setLoading(true)
    try {
      setItems(await listLaporanCollector(query()))
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat Laporan Collector')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void listCollectorSubmitters()
      .then(setSubmitters)
      .catch(() => undefined)
  }, [])

  useEffect(() => {
    if (edgeLicensed) void load()
  }, [edgeLicensed, q, range, submitterId])

  const columns: ColumnsType<LaporanCollectorListItem> = [
    { title: 'Nama nasabah', dataIndex: 'nama' },
    { title: 'CIF', dataIndex: 'cif', width: 120 },
    { title: 'Telepon (n)', dataIndex: 'telepon', width: 110 },
    { title: 'Kunjungan (n)', dataIndex: 'kunjungan', width: 120 },
    { title: 'SP (n)', dataIndex: 'sp', width: 80 },
    {
      title: 'Feedback terakhir',
      render: (_, row) => `${jenisLabel(row.lastJenis)} — ${row.lastKeterangan}`,
      ellipsis: true,
    },
    {
      title: 'Tgl terakhir',
      dataIndex: 'lastSubmittedAt',
      width: 180,
      render: (value: string) => formatWib(value),
    },
    { title: 'Submitter terakhir', dataIndex: 'lastSubmitter', width: 180 },
  ]

  if (!edgeLicensed) {
    return (
      <SettingPageLayout
        crumbs={[{ label: 'Dashboard', to: '/' }, { label: 'Pelaporan', to: '/pelaporan' }, { label: 'Laporan Collector' }]}
        title="Laporan Collector"
        description="Rekapan feedback Collector dari Edge"
        icon={<SolutionOutlined />}
      >
        <Typography.Paragraph>
          Lisensi EDGE belum aktif. Aktifkan di Pengaturan → Lisensi.
        </Typography.Paragraph>
      </SettingPageLayout>
    )
  }

  return (
    <SettingPageLayout
      crumbs={[{ label: 'Dashboard', to: '/' }, { label: 'Pelaporan', to: '/pelaporan' }, { label: 'Laporan Collector' }]}
      title="Laporan Collector"
      description="Satu baris per CIF yang sudah punya feedback. Data tidak bisa diubah setelah ditarik."
      icon={<SolutionOutlined />}
    >
      <Space direction="vertical" size="middle" style={{ width: '100%' }}>
        <Space wrap>
          <Input.Search
            allowClear
            placeholder="Cari nama atau CIF"
            style={{ width: 260 }}
            onSearch={(value) => setQ(value)}
          />
          <DatePicker.RangePicker
            onChange={(values) => {
              if (values && values[0] && values[1]) {
                setRange([values[0], values[1]])
              } else {
                setRange(null)
              }
            }}
          />
          <Select
            allowClear
            placeholder="Submitter"
            style={{ width: 200 }}
            options={submitters.map((user) => ({ value: user.id, label: user.name }))}
            onChange={(value) => setSubmitterId(value)}
          />
          <Button onClick={() => void exportLaporanCollectorExcel(query())}>Excel</Button>
          <Button onClick={() => void exportLaporanCollectorPdf(query())}>PDF</Button>
        </Space>
        <Table
          rowKey="cif"
          loading={loading}
          columns={columns}
          dataSource={items}
          pagination={{ pageSize: 20 }}
          onRow={(row) => ({
            onDoubleClick: () => navigate(`/pelaporan/collector/${encodeURIComponent(row.cif)}`),
          })}
        />
      </Space>
    </SettingPageLayout>
  )
}
