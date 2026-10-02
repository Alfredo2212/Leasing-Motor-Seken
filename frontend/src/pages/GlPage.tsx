import { useEffect, useState } from 'react'
import { Alert, App, Button, Space, Table, Tag, Typography } from 'antd'
import { getNeraca, listGl, type GlRow, type NeracaCheck } from '../api/pembukuan'

const { Title, Paragraph, Text } = Typography

function formatRp(n: number | null | undefined) {
  if (n == null) return '—'
  return new Intl.NumberFormat('id-ID').format(n)
}

export function GlPage() {
  const { message } = App.useApp()
  const [rows, setRows] = useState<GlRow[]>([])
  const [neraca, setNeraca] = useState<NeracaCheck | null>(null)
  const [loading, setLoading] = useState(false)

  const load = async () => {
    setLoading(true)
    try {
      const [gl, n] = await Promise.all([listGl(), getNeraca()])
      setRows(gl)
      setNeraca(n)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat GL')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
  }, [])

  return (
    <div>
      <Title level={3} style={{ marginTop: 0 }}>
        Laporan Buku Besar
      </Title>
      <Paragraph type="secondary">
        Saldo berjalan per leaf. Cek neraca:{' '}
        <Text strong>Σ Aset = Σ Kewajiban + Σ Modal efektif</Text> (Modal + Pendapatan − Beban).
      </Paragraph>

      {neraca && (
        <Alert
          type={neraca.balanced ? 'success' : 'error'}
          showIcon
          style={{ marginBottom: 16, maxWidth: 720 }}
          message={neraca.balanced ? 'Neraca klop' : 'Neraca tidak seimbang'}
          description={
            <span>
              Aset {formatRp(neraca.totalAset)} · Kewajiban {formatRp(neraca.kewajiban)} · Modal
              efektif {formatRp(neraca.modalEfektif)} · Selisih {formatRp(neraca.selisih)}
            </span>
          }
        />
      )}

      <Space style={{ marginBottom: 16 }}>
        <Button type="primary" loading={loading} onClick={() => void load()}>
          Muat ulang
        </Button>
      </Space>

      <Table
        rowKey="coaId"
        loading={loading}
        dataSource={rows}
        size="small"
        pagination={{ pageSize: 50 }}
        columns={[
          { title: 'Kode', dataIndex: 'kode', width: 100 },
          { title: 'Nama', dataIndex: 'nama', ellipsis: true },
          {
            title: 'Root',
            dataIndex: 'rootLabel',
            width: 110,
            render: (v: string) => <Tag>{v}</Tag>,
          },
          {
            title: 'Debet',
            dataIndex: 'saldoDebet',
            align: 'right',
            render: formatRp,
          },
          {
            title: 'Kredit',
            dataIndex: 'saldoKredit',
            align: 'right',
            render: formatRp,
          },
          {
            title: 'Saldo',
            dataIndex: 'saldo',
            align: 'right',
            render: formatRp,
          },
        ]}
      />
    </div>
  )
}
