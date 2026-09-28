import { useEffect, useState } from 'react'
import { Alert, Button, Form, Select, Space, Table, Typography, message } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import {
  getMasterTellerMapping,
  listCoaLeaves,
  listMasterTellerUsers,
  updateMasterTellerMapping,
  type CoaNode,
  type MasterTellerMapping,
  type MasterTellerMappingItem,
  type MasterTellerUserOption,
} from '../api/coa'

const { Title, Paragraph, Text } = Typography

type RowForm = {
  mappingCode: string
  coaDebitId?: number | null
  coaCreditId?: number | null
}

export function MasterTellerPage() {
  const [users, setUsers] = useState<MasterTellerUserOption[]>([])
  const [userId, setUserId] = useState<number | null>(null)
  const [mapping, setMapping] = useState<MasterTellerMapping | null>(null)
  const [leaves, setLeaves] = useState<CoaNode[]>([])
  const [rows, setRows] = useState<RowForm[]>([])
  const [saving, setSaving] = useState(false)
  const [loading, setLoading] = useState(false)

  useEffect(() => {
    void (async () => {
      try {
        const [userList, leafList] = await Promise.all([
          listMasterTellerUsers(),
          listCoaLeaves(),
        ])
        setUsers(userList)
        setLeaves(leafList)
        const sa = userList.find((u) => u.username === 'admin') ?? userList[0]
        if (sa) {
          setUserId(sa.id)
        }
      } catch (err) {
        message.error(err instanceof Error ? err.message : 'Gagal memuat Master Teller')
      }
    })()
  }, [])

  useEffect(() => {
    if (userId == null) return
    void loadMapping(userId)
  }, [userId])

  const loadMapping = async (id: number) => {
    setLoading(true)
    try {
      const data = await getMasterTellerMapping(id)
      setMapping(data)
      setRows(
        data.mappings.map((m) => ({
          mappingCode: m.mappingCode,
          coaDebitId: m.coaDebitId,
          coaCreditId: m.coaCreditId,
        })),
      )
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat mapping')
    } finally {
      setLoading(false)
    }
  }

  const leafOptions = leaves.map((l) => ({
    value: l.id,
    label: `${l.kode} — ${l.nama}`,
  }))

  const setoranLengkap =
    mapping?.mappings
      .filter((m) => m.mappingCode === 'SETORAN_TUNAI' || m.mappingCode === 'SETORAN_TRANSFER')
      .every((m) => m.lengkap) ?? false

  const onSave = async () => {
    if (userId == null) return
    setSaving(true)
    try {
      const res = await updateMasterTellerMapping(
        userId,
        rows.map((r) => ({
          mappingCode: r.mappingCode,
          coaDebitId: r.coaDebitId ?? null,
          coaCreditId: r.coaCreditId ?? null,
        })),
      )
      setMapping(res.mapping)
      setRows(
        res.mapping.mappings.map((m) => ({
          mappingCode: m.mappingCode,
          coaDebitId: m.coaDebitId,
          coaCreditId: m.coaCreditId,
        })),
      )
      message.success(res.message)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan')
    } finally {
      setSaving(false)
    }
  }

  const updateRow = (code: string, patch: Partial<RowForm>) => {
    setRows((prev) => prev.map((r) => (r.mappingCode === code ? { ...r, ...patch } : r)))
  }

  const columns: ColumnsType<MasterTellerMappingItem> = [
    {
      title: 'Jenis transaksi',
      dataIndex: 'label',
      width: 200,
      render: (label: string, row) => (
        <Space>
          <Text>{label}</Text>
          <Text type={row.lengkap ? 'success' : 'warning'}>
            {row.lengkap ? 'Lengkap' : 'Belum'}
          </Text>
        </Space>
      ),
    },
    {
      title: 'COA Debet',
      key: 'debit',
      render: (_, row) => {
        const formRow = rows.find((r) => r.mappingCode === row.mappingCode)
        return (
          <Select
            allowClear
            style={{ width: '100%', minWidth: 220 }}
            options={leafOptions}
            value={formRow?.coaDebitId ?? undefined}
            placeholder="Pilih leaf"
            onChange={(v) => updateRow(row.mappingCode, { coaDebitId: v ?? null })}
          />
        )
      },
    },
    {
      title: 'COA Kredit',
      key: 'credit',
      render: (_, row) => {
        const formRow = rows.find((r) => r.mappingCode === row.mappingCode)
        return (
          <Select
            allowClear
            style={{ width: '100%', minWidth: 220 }}
            options={leafOptions}
            value={formRow?.coaCreditId ?? undefined}
            placeholder="Pilih leaf"
            onChange={(v) => updateRow(row.mappingCode, { coaCreditId: v ?? null })}
          />
        )
      },
    },
  ]

  return (
    <div>
      <Title level={3} style={{ marginTop: 0 }}>
        Master — Master Teller
      </Title>
      <Paragraph type="secondary">
        Pull-forward Section 4A.1.2: mapping COA per user untuk gate setoran. Jurnal AUTO GL =
        Module 6.
      </Paragraph>
      <Alert
        type="info"
        showIcon
        style={{ marginBottom: 16 }}
        message="Reversal memakai mirror otomatis (Debet↔Kredit) dari mapping Setoran sesuai metode asal."
      />
      <Alert
        type={setoranLengkap ? 'success' : 'warning'}
        showIcon
        style={{ marginBottom: 16 }}
        message={
          setoranLengkap
            ? 'Mapping Setoran TUNAI + TRANSFER lengkap — gate setoran boleh lanjut.'
            : 'Mapping Setoran belum lengkap — setoran akan ditolak: COA Belum diatur'
        }
      />

      <Form layout="inline" style={{ marginBottom: 16 }}>
        <Form.Item label="User">
          <Select
            style={{ minWidth: 280 }}
            value={userId ?? undefined}
            options={users.map((u) => ({
              value: u.id,
              label: `${u.fullName} (${u.username})${u.active ? '' : ' [nonaktif]'}`,
            }))}
            onChange={(v) => setUserId(v)}
            placeholder="Pilih user"
          />
        </Form.Item>
      </Form>

      <Table
        rowKey="mappingCode"
        loading={loading}
        pagination={false}
        size="small"
        columns={columns}
        dataSource={mapping?.mappings ?? []}
      />

      <Space style={{ marginTop: 16 }}>
        <Button type="primary" loading={saving} disabled={userId == null} onClick={() => void onSave()}>
          Simpan
        </Button>
        <Text type="secondary">Boleh simpan parsial; transaksi tetap di-gate per jenis yang dipakai.</Text>
      </Space>
    </div>
  )
}
