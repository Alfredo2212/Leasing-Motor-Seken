import { useEffect, useState } from 'react'
import { Alert, Table, Typography, message } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { listCoaRoots, type CoaNode } from '../api/coa'

const { Title, Paragraph, Text } = Typography

export function CoaPage() {
  const [rows, setRows] = useState<CoaNode[]>([])
  const [loading, setLoading] = useState(false)

  useEffect(() => {
    let cancelled = false
    ;(async () => {
      setLoading(true)
      try {
        const data = await listCoaRoots()
        if (!cancelled) setRows(data)
      } catch (err) {
        message.error(err instanceof Error ? err.message : 'Gagal memuat COA')
      } finally {
        if (!cancelled) setLoading(false)
      }
    })()
    return () => {
      cancelled = true
    }
  }, [])

  const columns: ColumnsType<CoaNode> = [
    { title: 'Kode', dataIndex: 'kode', width: 100 },
    { title: 'Nama', dataIndex: 'nama', width: 140 },
    { title: 'Level', dataIndex: 'level', width: 80 },
    {
      title: 'Terkunci',
      dataIndex: 'rootLocked',
      width: 100,
      render: (v: boolean) => (v ? 'Ya' : 'Tidak'),
    },
    { title: 'Keterangan', dataIndex: 'keterangan', ellipsis: true },
  ]

  return (
    <div>
      <Title level={3} style={{ marginTop: 0 }}>
        Master — Chart of Account
      </Title>
      <Paragraph type="secondary">
        Seed 5 root terkunci. CRUD anak level 2–5 dan mapping penuh dilanjutkan di Module 6.
      </Paragraph>
      <Alert
        type="info"
        showIcon
        style={{ marginBottom: 16 }}
        message="Root tidak dapat dihapus / diubah kode & nama."
      />
      <Table
        rowKey="id"
        loading={loading}
        columns={columns}
        dataSource={rows}
        pagination={false}
        size="middle"
      />
      {rows.length > 0 ? (
        <Text type="secondary" style={{ display: 'block', marginTop: 12 }}>
          Total root: {rows.length}
        </Text>
      ) : null}
    </div>
  )
}
