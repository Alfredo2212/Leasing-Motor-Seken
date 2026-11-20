import { useEffect, useMemo, useState } from 'react'
import { App, Alert, Button, DatePicker, Input, Select, Space, Table, Typography } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import dayjs from 'dayjs'
import { useNavigate, useSearchParams } from 'react-router-dom'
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
import { CabangFilterSelect } from '../../components/CabangFilterSelect'
import { useCabangFilter } from '../../hooks/useCabangFilter'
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
  const [searchParams] = useSearchParams()
  const cabangFilter = useCabangFilter()
  const [items, setItems] = useState<LaporanCollectorListItem[]>([])
  const [loading, setLoading] = useState(false)
  const [q, setQ] = useState('')
  const [range, setRange] = useState<[dayjs.Dayjs, dayjs.Dayjs] | null>(null)
  const [submitterId, setSubmitterId] = useState<number | undefined>()
  const [submitters, setSubmitters] = useState<CollectorSubmitterOption[]>([])

  const query = (): LaporanCollectorQuery | null => {
    if (!cabangFilter.cabang) return null
    return {
      cabang: cabangFilter.cabang,
      q: q.trim() || undefined,
      from: range?.[0]?.format('YYYY-MM-DD'),
      to: range?.[1]?.format('YYYY-MM-DD'),
      submitterId,
    }
  }

  const load = async () => {
    const qParams = query()
    if (!qParams || cabangFilter.empty) {
      setItems([])
      return
    }
    setLoading(true)
    try {
      setItems(await listLaporanCollector(qParams))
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
    if (!edgeLicensed || cabangFilter.loading) return
    if (cabangFilter.empty) {
      setItems([])
      return
    }
    void load()
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [edgeLicensed, cabangFilter.loading, cabangFilter.empty, cabangFilter.cabang, q, range, submitterId])

  const columns: ColumnsType<LaporanCollectorListItem> = useMemo(() => {
    const base: ColumnsType<LaporanCollectorListItem> = []
    if (cabangFilter.showKolomCabang) {
      base.push({
        title: 'Cabang',
        dataIndex: 'listCabang',
        width: 100,
        render: (v: string | null | undefined) => v?.trim() || '—',
      })
    }
    base.push(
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
    )
    return base
  }, [cabangFilter.showKolomCabang])

  const onReset = () => {
    cabangFilter.resetCabang()
    setQ('')
    setRange(null)
    setSubmitterId(undefined)
    setItems([])
  }

  const crumbs = [
    { label: 'Dashboard', to: '/' },
    { label: 'Pelaporan', to: '/pelaporan' },
    { label: 'Laporan Collector' },
  ]

  const filterBar = (
    <Space direction="vertical" size="middle" style={{ width: '100%' }}>
      {cabangFilter.empty ? (
        <Alert type="warning" showIcon message={cabangFilter.emptyMessage} />
      ) : null}
      <Space wrap>
        <CabangFilterSelect
          value={cabangFilter.cabang}
          options={cabangFilter.options}
          loading={cabangFilter.loading}
          onChange={(kode) => cabangFilter.setCabang(kode)}
        />
        <Input.Search
          allowClear
          placeholder="Cari nama atau CIF"
          style={{ width: 260 }}
          value={q}
          onChange={(e) => setQ(e.target.value)}
          onSearch={(value) => setQ(value)}
        />
        <DatePicker.RangePicker
          value={range}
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
          value={submitterId}
          options={submitters.map((user) => ({ value: user.id, label: user.name }))}
          onChange={(value) => setSubmitterId(value)}
        />
        <Button
          type="primary"
          loading={loading}
          disabled={cabangFilter.empty}
          onClick={() => void load()}
        >
          Terapkan
        </Button>
        <Button disabled={cabangFilter.empty} onClick={onReset}>
          Reset
        </Button>
        <Button
          disabled={cabangFilter.empty || !query()}
          onClick={() => {
            const qParams = query()
            if (qParams) void exportLaporanCollectorExcel(qParams)
          }}
        >
          Excel
        </Button>
        <Button
          disabled={cabangFilter.empty || !query()}
          onClick={() => {
            const qParams = query()
            if (qParams) void exportLaporanCollectorPdf(qParams)
          }}
        >
          PDF
        </Button>
      </Space>
      <Table
        rowKey="cif"
        loading={loading}
        columns={columns}
        dataSource={items}
        pagination={{ pageSize: 20 }}
        onRow={(row) => ({
          onDoubleClick: () => {
            const ret = searchParams.toString()
            const suffix = ret ? `?${ret}` : ''
            navigate(`/pelaporan/collector/${encodeURIComponent(row.cif)}${suffix}`)
          },
        })}
      />
    </Space>
  )

  if (!edgeLicensed) {
    return (
      <SettingPageLayout
        crumbs={crumbs}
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
      crumbs={crumbs}
      title="Laporan Collector"
      description="Satu baris per CIF yang sudah punya feedback. Data tidak bisa diubah setelah ditarik."
      icon={<SolutionOutlined />}
    >
      {filterBar}
    </SettingPageLayout>
  )
}