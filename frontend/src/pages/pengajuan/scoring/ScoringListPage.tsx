import { useCallback, useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { App, Button, DatePicker, Dropdown, Input, Select, Space, Table, Typography } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import {
  DeleteOutlined,
  DownOutlined,
  FolderOpenOutlined,
  FundProjectionScreenOutlined,
  PlusOutlined,
  PrinterOutlined,
} from '@ant-design/icons'
import type dayjs from 'dayjs'
import {
  deleteScoring,
  listScoring,
  type ScoringListItem,
  type ScoringPdfJenis,
  type ScoringStatus,
} from '../../../api/scoring'
import { SettingPageLayout } from '../../setting/SettingPageLayout'
import styles from '../../setting/SettingPage.module.css'
import {
  cetakScoringPdf,
  fmtRupiah,
  fmtSkor,
  fmtTanggal,
  KesimpulanTag,
  PDF_SCORING,
  StatusScoringTag,
} from './scoringUi'

const { Text } = Typography

/** Pengajuan Kredit → Scoring: daftar semua scoring (tanpa filter cabang). */
export function ScoringListPage() {
  const { message, modal } = App.useApp()
  const navigate = useNavigate()
  const [items, setItems] = useState<ScoringListItem[]>([])
  const [total, setTotal] = useState(0)
  const [page, setPage] = useState(1)
  const [size, setSize] = useState(20)
  const [loading, setLoading] = useState(false)
  const [q, setQ] = useState('')
  const [status, setStatus] = useState<ScoringStatus | undefined>()
  const [range, setRange] = useState<[dayjs.Dayjs, dayjs.Dayjs] | null>(null)

  const load = useCallback(async () => {
    setLoading(true)
    try {
      const data = await listScoring({
        q: q.trim() || undefined,
        status,
        from: range?.[0].format('YYYY-MM-DD'),
        to: range?.[1].format('YYYY-MM-DD'),
        page: page - 1,
        size,
      })
      setItems(data.items)
      setTotal(data.total)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat daftar Scoring')
    } finally {
      setLoading(false)
    }
  }, [q, status, range, page, size, message])

  useEffect(() => {
    void load()
  }, [load])

  const buka = (row: ScoringListItem) => navigate(`/pengajuan/scoring/${row.id}`)

  const hapus = (row: ScoringListItem) =>
    modal.confirm({
      title: 'Hapus scoring?',
      content: `Draft ${row.nomorScoring} atas nama ${row.namaPemohon} akan dihapus permanen. Nomor scoring ini tidak dipakai ulang.`,
      okText: 'Hapus',
      cancelText: 'Batal',
      okButtonProps: { danger: true },
      onOk: async () => {
        try {
          await deleteScoring(row.id)
          message.success(`Scoring ${row.nomorScoring} dihapus`)
          if (items.length === 1 && page > 1) {
            setPage(page - 1)
          } else {
            await load()
          }
        } catch (err) {
          message.error(err instanceof Error ? err.message : 'Gagal menghapus Scoring')
          throw err
        }
      },
    })

  const cetak = async (row: ScoringListItem, jenis: ScoringPdfJenis) => {
    try {
      await cetakScoringPdf(row.id, jenis)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat PDF Scoring')
    }
  }

  const columns: ColumnsType<ScoringListItem> = [
    { title: 'Nomor Scoring', dataIndex: 'nomorScoring', key: 'nomor', width: 150 },
    { title: 'Nama Pemohon', dataIndex: 'namaPemohon', key: 'nama' },
    {
      title: 'Nominal Permohonan',
      dataIndex: 'nominalPermohonan',
      key: 'nominal',
      align: 'right',
      width: 180,
      render: (v: number | null) => fmtRupiah(v),
    },
    {
      title: 'Total Skor',
      dataIndex: 'totalSkor',
      key: 'skor',
      align: 'right',
      width: 100,
      render: (v: number | null) => fmtSkor(v),
    },
    {
      title: 'Kesimpulan',
      dataIndex: 'kesimpulan',
      key: 'kesimpulan',
      width: 140,
      render: (v: string | null) => <KesimpulanTag kesimpulan={v} />,
    },
    {
      title: 'Status',
      dataIndex: 'status',
      key: 'status',
      width: 90,
      render: (v: ScoringStatus) => <StatusScoringTag status={v} />,
    },
    {
      title: 'Tanggal',
      dataIndex: 'createdAt',
      key: 'tanggal',
      width: 130,
      render: (v: string) => fmtTanggal(v),
    },
    {
      title: 'Aksi',
      key: 'aksi',
      width: 230,
      render: (_, row) => (
        <Space size={0} wrap>
          <Button type="link" size="small" icon={<FolderOpenOutlined />} onClick={() => buka(row)}>
            Buka
          </Button>
          {row.status === 'DRAFT' ? (
            <Button
              type="link"
              size="small"
              danger
              icon={<DeleteOutlined />}
              onClick={() => hapus(row)}
            >
              Hapus
            </Button>
          ) : (
            <Dropdown
              trigger={['click']}
              menu={{
                items: PDF_SCORING.map((p) => ({ key: p.jenis, label: p.label })),
                onClick: ({ key }) => void cetak(row, key as ScoringPdfJenis),
              }}
            >
              <Button type="link" size="small" icon={<PrinterOutlined />}>
                Cetak <DownOutlined />
              </Button>
            </Dropdown>
          )}
        </Space>
      ),
    },
  ]

  return (
    <SettingPageLayout
      crumbs={[
        { label: 'Dashboard', to: '/' },
        { label: 'Pengajuan Kredit', to: '/pengajuan' },
        { label: 'Scoring' },
      ]}
      title="Scoring"
      description="Penilaian kelayakan kredit konsumsi dengan metode 5C"
      icon={<FundProjectionScreenOutlined />}
      actions={
        <Button
          type="primary"
          icon={<PlusOutlined />}
          onClick={() => navigate('/pengajuan/scoring/baru')}
        >
          Tambah Scoring
        </Button>
      }
    >
      <div className={styles.panel}>
        <Space direction="vertical" size="middle" style={{ width: '100%' }}>
          <Space wrap>
            <Input.Search
              allowClear
              placeholder="Cari nomor scoring atau nama pemohon"
              style={{ width: 300 }}
              onSearch={(value) => {
                setPage(1)
                setQ(value)
              }}
            />
            <Select<ScoringStatus>
              allowClear
              placeholder="Semua status"
              style={{ width: 160 }}
              value={status}
              options={[
                { value: 'DRAFT', label: 'Draft' },
                { value: 'FINAL', label: 'Final' },
              ]}
              onChange={(value) => {
                setPage(1)
                setStatus(value)
              }}
            />
            <DatePicker.RangePicker
              format="DD/MM/YYYY"
              placeholder={['Tanggal awal', 'Tanggal akhir']}
              onChange={(values) => {
                setPage(1)
                setRange(values && values[0] && values[1] ? [values[0], values[1]] : null)
              }}
            />
          </Space>
          <Text type="secondary">
            Tanggal = tanggal scoring dibuat. Draft masih dapat diubah dan dihapus; scoring Final
            terkunci dan dapat dicetak. Dobel-klik baris untuk membuka.
          </Text>
          <Table<ScoringListItem>
            rowKey="id"
            size="middle"
            loading={loading}
            columns={columns}
            dataSource={items}
            locale={{ emptyText: 'Belum ada scoring' }}
            onRow={(row) => ({
              onDoubleClick: () => buka(row),
              style: { cursor: 'pointer' },
            })}
            pagination={{
              current: page,
              pageSize: size,
              total,
              showSizeChanger: true,
              pageSizeOptions: [10, 20, 50, 100],
              showTotal: (count, r) => `${r[0]}–${r[1]} dari ${count} data`,
              onChange: (nextPage, nextSize) => {
                setPage(nextPage)
                setSize(nextSize)
              },
            }}
          />
        </Space>
      </div>
    </SettingPageLayout>
  )
}
