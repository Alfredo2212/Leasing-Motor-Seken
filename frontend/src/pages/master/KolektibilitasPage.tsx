import { useEffect, useState } from 'react'
import { Button, InputNumber, Select, Space, Table, Typography, message } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { ClusterOutlined } from '@ant-design/icons'
import {
  getKolektibilitas,
  updateKolektibilitas,
  type KolekRow,
} from '../../api/parameter'
import { SettingPageLayout } from '../setting/SettingPageLayout'
import styles from '../setting/SettingPage.module.css'

const { Text } = Typography

const URUTAN = ['P-B-D', 'P-D-B', 'B-P-D', 'B-D-P', 'D-P-B', 'D-B-P'].map((v) => ({
  value: v,
  label: v,
}))

export function KolektibilitasPage() {
  const [kolekRows, setKolekRows] = useState<KolekRow[]>([])
  const [loading, setLoading] = useState(false)
  const [saving, setSaving] = useState(false)

  const load = async () => {
    setLoading(true)
    try {
      const kolek = await getKolektibilitas()
      setKolekRows(kolek.rows)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat pengaturan kolektibilitas')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
  }, [])

  const updateKolekCell = (kol: number, patch: Partial<KolekRow>) => {
    setKolekRows((prev) => prev.map((r) => (r.kol === kol ? { ...r, ...patch } : r)))
  }

  const onSave = async () => {
    try {
      setSaving(true)
      const payload = {
        rows: kolekRows.map((r) => ({
          ...r,
          hariMax: r.kol === 5 ? null : r.hariMax,
        })),
      }
      const result = await updateKolektibilitas(payload)
      message.success(result.message)
      setKolekRows(result.data.rows)
    } catch (err) {
      if (err instanceof Error) message.error(err.message)
    } finally {
      setSaving(false)
    }
  }

  const columns: ColumnsType<KolekRow> = [
    { title: 'KOL', dataIndex: 'kol', width: 70 },
    {
      title: 'Hari min',
      dataIndex: 'hariMin',
      width: 120,
      render: (_, row) => (
        <InputNumber
          min={0}
          value={row.hariMin}
          onChange={(v) => updateKolekCell(row.kol, { hariMin: v == null ? 0 : Number(v) })}
        />
      ),
    },
    {
      title: 'Hari max',
      dataIndex: 'hariMax',
      width: 120,
      render: (_, row) =>
        row.kol === 5 ? (
          <Text type="secondary">∞ (≥ {row.hariMin})</Text>
        ) : (
          <InputNumber
            min={0}
            value={row.hariMax ?? undefined}
            onChange={(v) => updateKolekCell(row.kol, { hariMax: v == null ? null : Number(v) })}
          />
        ),
    },
    {
      title: 'PPKA %',
      dataIndex: 'ppkaPct',
      width: 120,
      render: (_, row) => (
        <InputNumber
          min={0}
          step={0.1}
          value={row.ppkaPct ?? undefined}
          placeholder="isi SA"
          onChange={(v) => updateKolekCell(row.kol, { ppkaPct: v == null ? null : Number(v) })}
        />
      ),
    },
    {
      title: 'Urutan potong',
      dataIndex: 'urutanPemotongan',
      width: 140,
      render: (_, row) => (
        <Select
          style={{ width: 120 }}
          options={URUTAN}
          value={row.urutanPemotongan}
          onChange={(v) => updateKolekCell(row.kol, { urutanPemotongan: v })}
        />
      ),
    },
  ]

  return (
    <SettingPageLayout
      crumbs={[
        { label: 'Dashboard', to: '/' },
        { label: 'Master', to: '/master' },
        { label: 'Pengaturan Kolektibilitas' },
      ]}
      title="Pengaturan Kolektibilitas"
      description="Band hari KOL1–5, persen PPKA, dan urutan pemotongan P/B/D"
      icon={<ClusterOutlined />}
    >
      <div className={styles.panel}>
        <Space direction="vertical" style={{ width: '100%' }} size="middle">
          <Text type="secondary">
            5 baris tetap KOL1–5. Band hari harus MECE menutup 0…∞ (KOL5 = ∞). Tidak bisa
            tambah/hapus baris.
          </Text>
          <Table
            rowKey="kol"
            loading={loading}
            pagination={false}
            dataSource={kolekRows}
            columns={columns}
            size="small"
          />
          <Button type="primary" loading={saving} onClick={() => void onSave()}>
            Simpan
          </Button>
        </Space>
      </div>
    </SettingPageLayout>
  )
}
