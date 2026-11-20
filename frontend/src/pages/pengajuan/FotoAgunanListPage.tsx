import { useEffect, useState } from 'react'
import { App, Button, DatePicker, Input, Select, Space, Switch, Table, Tag } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import dayjs from 'dayjs'
import { useNavigate } from 'react-router-dom'
import { listBapSubmitters, listFotoAgunan, type FotoListItem, type UserOption } from '../../api/bap'

function formatWib(iso: string): string {
  return new Intl.DateTimeFormat('id-ID', {
    timeZone: 'Asia/Jakarta',
    dateStyle: 'medium',
    timeStyle: 'short',
  }).format(new Date(iso))
}

export function FotoAgunanListPage() {
  const { message } = App.useApp()
  const navigate = useNavigate()
  const [items, setItems] = useState<FotoListItem[]>([])
  const [total, setTotal] = useState(0)
  const [page, setPage] = useState(1)
  const [size, setSize] = useState(20)
  const [loading, setLoading] = useState(false)
  const [q, setQ] = useState('')
  const [range, setRange] = useState<[dayjs.Dayjs, dayjs.Dayjs] | null>(null)
  const [submitterId, setSubmitterId] = useState<number | undefined>()
  const [tampilkanNonaktif, setTampilkanNonaktif] = useState(false)
  const [klasifikasi, setKlasifikasi] = useState<string | undefined>()
  const [submitters, setSubmitters] = useState<UserOption[]>([])

  const load = async (nextPage = page, nextSize = size) => {
    setLoading(true)
    try {
      const data = await listFotoAgunan({
        q: q.trim() || undefined,
        from: range?.[0]?.format('YYYY-MM-DD'),
        to: range?.[1]?.format('YYYY-MM-DD'),
        submitterId,
        tampilkanNonaktif,
        klasifikasi,
        page: nextPage - 1,
        size: nextSize,
      })
      setItems(data.items)
      setTotal(data.total)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat Foto Agunan')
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
  }, [q, range, submitterId, tampilkanNonaktif, klasifikasi, page, size])

  const columns: ColumnsType<FotoListItem> = [
    { title: 'Nama Debitur', dataIndex: 'namaDebitur' },
    {
      title: 'Waktu submit',
      dataIndex: 'submittedAt',
      render: (value: string) => formatWib(value),
    },
    { title: 'Submitter', dataIndex: 'submitterName' },
    { title: 'No. Polisi', dataIndex: 'nomorPolisi', render: (value: string | null) => value || '—' },
    {
      title: 'Klasifikasi',
      dataIndex: 'klasifikasi',
      render: (value: string) =>
        value === 'FINAL' ? <Tag color="green">Final</Tag> : <Tag>Mentah</Tag>,
    },
    {
      title: 'Aksi',
      render: (_, row) => (
        <Button type="link" onClick={() => navigate(`/pengajuan/bap/foto/${row.id}`)}>
          Kelola
        </Button>
      ),
    },
  ]

  return (
    <Space direction="vertical" size="middle" style={{ width: '100%' }}>
      <Space wrap>
        <Input.Search
          allowClear
          placeholder="Cari nama atau nopol"
          style={{ width: 240 }}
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
          placeholder="Klasifikasi"
          style={{ width: 160 }}
          options={[
            { value: 'MENTAH', label: 'Mentah' },
            { value: 'FINAL', label: 'Final' },
          ]}
          onChange={(value) => {
            setPage(1)
            setKlasifikasi(value)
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
      </Space>
      <Table
        rowKey="id"
        loading={loading}
        columns={columns}
        dataSource={items}
        onRow={(row) => ({
          onDoubleClick: () => navigate(`/pengajuan/bap/foto/${row.id}`),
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
