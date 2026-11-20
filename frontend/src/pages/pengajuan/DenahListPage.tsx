import { EnvironmentOutlined } from '@ant-design/icons'
import { App, Input, Table, Tag } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { listDenah, type DenahListItem } from '../../api/denah'
import { SettingPageLayout } from '../setting/SettingPageLayout'

export function DenahListPage() {
  const { message } = App.useApp()
  const navigate = useNavigate()
  const [q, setQ] = useState('')
  const [rows, setRows] = useState<DenahListItem[]>([])
  const [loading, setLoading] = useState(false)

  useEffect(() => {
    const handle = window.setTimeout(() => {
      setLoading(true)
      void listDenah(q)
        .then(setRows)
        .catch((err: unknown) => {
          message.error(err instanceof Error ? err.message : 'Gagal memuat daftar denah')
        })
        .finally(() => setLoading(false))
    }, 250)
    return () => window.clearTimeout(handle)
  }, [q, message])

  const columns: ColumnsType<DenahListItem> = [
    { title: 'CIF', dataIndex: 'cif', width: 120 },
    { title: 'Nama nasabah', dataIndex: 'namaLengkap' },
    {
      title: 'Status',
      dataIndex: 'aktif',
      width: 120,
      render: (aktif: boolean) =>
        aktif ? <Tag color="green">Aktif</Tag> : <Tag>Nonaktif</Tag>,
    },
  ]

  return (
    <SettingPageLayout
      crumbs={[
        { label: 'Dashboard', to: '/' },
        { label: 'Pengajuan Kredit', to: '/pengajuan' },
        { label: 'Denah Lokasi' },
      ]}
      title="Denah Lokasi"
      description="Daftar nasabah. Dobel-klik baris untuk membuka denah."
      icon={<EnvironmentOutlined />}
    >
      <Input.Search
        allowClear
        placeholder="Cari CIF, NIK, atau nama"
        value={q}
        onChange={(event) => setQ(event.target.value)}
        style={{ maxWidth: 360, marginBottom: 16 }}
      />
      <Table
        rowKey="debiturId"
        loading={loading}
        columns={columns}
        dataSource={rows}
        pagination={{ pageSize: 20, showSizeChanger: true }}
        onRow={(row) => ({
          onDoubleClick: () => navigate(`/pengajuan/denah/${row.debiturId}`),
          style: { cursor: 'pointer' },
        })}
      />
    </SettingPageLayout>
  )
}
