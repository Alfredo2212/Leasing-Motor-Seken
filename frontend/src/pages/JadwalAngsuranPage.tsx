import { useEffect, useMemo, useState } from 'react'
import { App, Button, Input, Space, Table, Tag, Typography } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { listKredit, type KreditListItem } from '../api/kredit'
import { JadwalNotebookPreview } from '../components/JadwalNotebookPreview'

const { Title, Text } = Typography

function formatRp(n: number | null | undefined): string {
  if (n == null || Number.isNaN(n)) return '—'
  return n.toLocaleString('id-ID')
}

/** Menu Jadwal Angsuran — list kredit ACTIVE + detail jadwal resmi. */
export function JadwalAngsuranPage() {
  const { message } = App.useApp()
  const [rows, setRows] = useState<KreditListItem[]>([])
  const [loading, setLoading] = useState(false)
  const [q, setQ] = useState('')
  const [detailLoanId, setDetailLoanId] = useState<number | null>(null)
  const [detailOpen, setDetailOpen] = useState(false)

  const load = async () => {
    setLoading(true)
    try {
      const all = await listKredit()
      setRows(all.filter((r) => r.status === 'ACTIVE'))
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat daftar kredit')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
  }, [])

  const filtered = useMemo(() => {
    const needle = q.trim().toLowerCase()
    if (!needle) return rows
    return rows.filter((r) => {
      const hay = [
        r.nomorKontrak,
        r.noReferensiInternal,
        r.nomorRekeningKredit,
        r.debtorCif,
        r.debtorNama,
        r.productKode,
      ]
        .filter(Boolean)
        .join(' ')
        .toLowerCase()
      return hay.includes(needle)
    })
  }, [rows, q])

  const openDetail = (row: KreditListItem) => {
    setDetailLoanId(row.id)
    setDetailOpen(true)
  }

  const columns: ColumnsType<KreditListItem> = [
    {
      title: 'Nomor Kontrak',
      dataIndex: 'nomorKontrak',
      render: (v: string | null) => v ?? '—',
    },
    { title: 'No. Ref', dataIndex: 'noReferensiInternal' },
    {
      title: 'No. Rekening',
      dataIndex: 'nomorRekeningKredit',
      render: (v: string | null) => v ?? '—',
    },
    {
      title: 'Nasabah',
      render: (_, r) => `${r.debtorCif ?? '—'} — ${r.debtorNama ?? '—'}`,
    },
    {
      title: 'Produk',
      dataIndex: 'productKode',
      render: (v: string | null) => v ?? '—',
    },
    {
      title: 'Plafon',
      dataIndex: 'plafon',
      align: 'right',
      render: (v: number | null) => formatRp(v),
    },
    {
      title: 'Tenor',
      dataIndex: 'tenorBulan',
      align: 'center',
      render: (v: number | null) => (v != null ? `${v} bln` : '—'),
    },
    {
      title: 'Status',
      dataIndex: 'status',
      render: (v: string) => <Tag color="green">{v}</Tag>,
    },
    {
      title: 'Aksi',
      fixed: 'right',
      width: 100,
      render: (_, row) => (
        <Button type="link" size="small" onClick={() => openDetail(row)}>
          Detail
        </Button>
      ),
    },
  ]

  return (
    <div style={{ padding: 24 }}>
      <Title level={3} style={{ marginTop: 0 }}>
        Jadwal Angsuran
      </Title>
      <Text type="secondary">
        Kredit ACTIVE setelah otorisasi Setuju. Detail menampilkan jadwal resmi dari database
        (bukan estimasi preview).
      </Text>

      <Space style={{ marginTop: 16, marginBottom: 12, width: '100%' }} wrap>
        <Input.Search
          allowClear
          placeholder="Cari no kontrak / no ref / rekening / CIF / nama"
          value={q}
          onChange={(e) => setQ(e.target.value)}
          onSearch={setQ}
          style={{ width: 360, maxWidth: '100%' }}
        />
        <Button onClick={() => void load()}>Muat ulang</Button>
      </Space>

      <Table
        rowKey="id"
        loading={loading}
        columns={columns}
        dataSource={filtered}
        pagination={{ pageSize: 20, showSizeChanger: true }}
        scroll={{ x: 960 }}
        locale={{ emptyText: 'Tidak ada kredit ACTIVE' }}
      />

      <JadwalNotebookPreview
        mode="live"
        open={detailOpen}
        loanId={detailLoanId}
        onClose={() => {
          setDetailOpen(false)
          setDetailLoanId(null)
        }}
      />
    </div>
  )
}
