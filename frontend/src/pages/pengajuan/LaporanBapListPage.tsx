import { useEffect, useState } from 'react'
import { App, Button, DatePicker, Input, Select, Space, Switch, Table, Typography } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import dayjs from 'dayjs'
import { useNavigate } from 'react-router-dom'
import * as XLSX from 'xlsx'
import {
  exportBap,
  listBap,
  listBapSubmitters,
  type BapListItem,
  type BapQuery,
  type UserOption,
} from '../../api/bap'

function formatWib(iso: string | null | undefined): string {
  if (!iso) return '—'
  return new Intl.DateTimeFormat('id-ID', {
    timeZone: 'Asia/Jakarta',
    dateStyle: 'medium',
    timeStyle: 'short',
  }).format(new Date(iso))
}

export function LaporanBapListPage() {
  const { message } = App.useApp()
  const navigate = useNavigate()
  const [items, setItems] = useState<BapListItem[]>([])
  const [total, setTotal] = useState(0)
  const [page, setPage] = useState(1)
  const [size, setSize] = useState(20)
  const [loading, setLoading] = useState(false)
  const [q, setQ] = useState('')
  const [range, setRange] = useState<[dayjs.Dayjs, dayjs.Dayjs] | null>(null)
  const [submitterId, setSubmitterId] = useState<number | undefined>()
  const [tampilkanNonaktif, setTampilkanNonaktif] = useState(false)
  const [cetak, setCetak] = useState<string | undefined>()
  const [submitters, setSubmitters] = useState<UserOption[]>([])

  const query = (nextPage = page, nextSize = size): BapQuery => ({
    q: q.trim() || undefined,
    from: range?.[0]?.format('YYYY-MM-DD'),
    to: range?.[1]?.format('YYYY-MM-DD'),
    submitterId,
    tampilkanNonaktif,
    cetak,
    page: nextPage - 1,
    size: nextSize,
  })

  const load = async (nextPage = page, nextSize = size) => {
    setLoading(true)
    try {
      const data = await listBap(query(nextPage, nextSize))
      setItems(data.items)
      setTotal(data.total)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat Laporan BAP')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void listBapSubmitters()
      .then(setSubmitters)
      .catch(() => undefined)
  }, [])

  useEffect(() => {
    void load(page, size)
  }, [q, range, submitterId, tampilkanNonaktif, cetak, page, size])

  const columns: ColumnsType<BapListItem> = [
    {
      title: 'Nomor BAP',
      dataIndex: 'nomorBap',
      render: (value: string | null) => value || 'Belum dicetak',
    },
    { title: 'Nama Debitur', dataIndex: 'namaDebitur' },
    {
      title: 'Waktu submit',
      dataIndex: 'submittedAt',
      render: (value: string) => formatWib(value),
    },
    { title: 'Submitter', dataIndex: 'submitterName' },
    { title: 'No. Polisi', dataIndex: 'nomorPolisi', render: (value: string | null) => value || '—' },
    { title: 'Merk/Type', dataIndex: 'merkType', render: (value: string | null) => value || '—' },
    {
      title: 'Aksi',
      render: (_, row) => (
        <Button type="link" onClick={() => navigate(`/pengajuan/bap/${row.id}`)}>
          Detail
        </Button>
      ),
    },
  ]

  const onExport = async () => {
    try {
      const rows = await exportBap({ ...query(1, size), page: undefined, size: undefined })
      const sheet = XLSX.utils.json_to_sheet(
        rows.map((row) => ({
          'Nomor BAP': row.nomorBap || 'Belum dicetak',
          'Nama Debitur': row.namaDebitur,
          'Waktu submit': formatWib(row.submittedAt),
          Submitter: row.submitterName,
          'No. Polisi': row.nomorPolisi ?? '',
          'Merk/Type': row.merkType ?? '',
          Status: row.aktif ? 'Aktif' : 'Nonaktif',
        })),
      )
      const book = XLSX.utils.book_new()
      XLSX.utils.book_append_sheet(book, sheet, 'Laporan BAP')
      XLSX.writeFile(book, 'laporan-bap.xlsx')
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal mengekspor Excel')
    }
  }

  return (
    <Space direction="vertical" size="middle" style={{ width: '100%' }}>
      <Space wrap>
        <Input.Search
          allowClear
          placeholder="Cari nama, nomor BAP, atau nopol"
          style={{ width: 280 }}
          onSearch={(value) => {
            setPage(1)
            setQ(value)
          }}
        />
        <DatePicker.RangePicker
          onChange={(values) => {
            setPage(1)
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
          options={submitters.map((user) => ({ value: user.id, label: user.fullName }))}
          onChange={(value) => {
            setPage(1)
            setSubmitterId(value)
          }}
        />
        <Select
          allowClear
          placeholder="Nomor cetak"
          style={{ width: 160 }}
          options={[
            { value: 'belum', label: 'Belum dicetak' },
            { value: 'sudah', label: 'Sudah dicetak' },
          ]}
          onChange={(value) => {
            setPage(1)
            setCetak(value)
          }}
        />
        <Space>
          <Switch
            checked={tampilkanNonaktif}
            onChange={(checked) => {
              setPage(1)
              setTampilkanNonaktif(checked)
            }}
          />
          <span>Tampilkan nonaktif</span>
        </Space>
        <Button onClick={() => void onExport()}>Excel</Button>
        <Button type="primary" onClick={() => navigate('/pengajuan/bap/baru')}>
          Buat BAP
        </Button>
      </Space>
      <Typography.Paragraph type="secondary" style={{ marginBottom: 0 }}>
        Nonaktif disembunyikan sampai filter diaktifkan. Nomor BAP muncul setelah cetak PDF pertama.
      </Typography.Paragraph>
      <Table
        rowKey="id"
        loading={loading}
        columns={columns}
        dataSource={items}
        onRow={(row) => ({
          onDoubleClick: () => navigate(`/pengajuan/bap/${row.id}`),
        })}
        pagination={{
          current: page,
          pageSize: size,
          total,
          showSizeChanger: true,
          pageSizeOptions: [10, 20, 50, 100],
          showTotal: (count, range) => `${range[0]}–${range[1]} dari ${count} data`,
          onChange: (nextPage, nextSize) => {
            setPage(nextPage)
            setSize(nextSize)
          },
        }}
      />
    </Space>
  )
}
