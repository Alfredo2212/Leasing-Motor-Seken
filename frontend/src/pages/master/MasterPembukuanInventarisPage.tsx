import { useEffect, useState } from 'react'
import { Alert, App, Button, Form, Select, Space, Typography } from 'antd'
import {
  getMasterPembukuanInventaris,
  listCoaParentsL2L4,
  updateMasterPembukuanInventaris,
  type CoaNode,
  type MasterPembukuanInventaris,
} from '../../api/masterPembukuan'

const { Paragraph } = Typography

/** Master Pembukuan — tab Inventaris: induk COA L2–L4 Berwujud & Tidak Berwujud. */
export function MasterPembukuanInventarisPage() {
  const { message } = App.useApp()
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [parents, setParents] = useState<CoaNode[]>([])
  const [data, setData] = useState<MasterPembukuanInventaris | null>(null)
  const [berwujudCoaId, setBerwujudCoaId] = useState<number | null>(null)
  const [tidakBerwujudCoaId, setTidakBerwujudCoaId] = useState<number | null>(null)

  useEffect(() => {
    let cancelled = false
    const load = async () => {
      setLoading(true)
      try {
        const [parentList, inventaris] = await Promise.all([
          listCoaParentsL2L4(),
          getMasterPembukuanInventaris(),
        ])
        if (cancelled) return
        setParents(parentList)
        setData(inventaris)
        setBerwujudCoaId(inventaris.berwujudCoaId)
        setTidakBerwujudCoaId(inventaris.tidakBerwujudCoaId)
      } catch (err) {
        if (!cancelled) {
          message.error(err instanceof Error ? err.message : 'Gagal memuat Master Inventaris')
        }
      } finally {
        if (!cancelled) setLoading(false)
      }
    }
    void load()
    return () => {
      cancelled = true
    }
  }, [message])

  const parentOptions = parents.map((p) => ({
    value: p.id,
    label: `${p.kode} — ${p.nama} (L${p.level})`,
  }))

  const onSave = async () => {
    setSaving(true)
    try {
      const res = await updateMasterPembukuanInventaris({
        berwujudCoaId,
        tidakBerwujudCoaId,
      })
      setData(res.inventaris)
      setBerwujudCoaId(res.inventaris.berwujudCoaId)
      setTidakBerwujudCoaId(res.inventaris.tidakBerwujudCoaId)
      message.success(res.message)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan Master Inventaris')
    } finally {
      setSaving(false)
    }
  }

  const bothLengkap = Boolean(data?.berwujudLengkap && data?.tidakBerwujudLengkap)

  return (
    <div>
      <Paragraph type="secondary">
        Pilih induk COA L2–L4 untuk Inventaris Berwujud dan Tidak Berwujud. Saat transaksi, pilihan
        Debet Pair 1 terbatas pada leaf di bawah induk yang sesuai. Mode amortisasi: Amor flat.
      </Paragraph>
      <Alert
        type={bothLengkap ? 'success' : 'warning'}
        showIcon
        style={{ marginBottom: 16 }}
        message={
          bothLengkap
            ? 'COA Inventaris lengkap — Berwujud dan Tidak Berwujud sudah diatur.'
            : 'COA Inventaris belum lengkap — isi induk per jenis. Transaksi jenis yang belum diatur akan ditolak: COA Belum diatur'
        }
      />
      <Alert
        type="info"
        showIcon
        style={{ marginBottom: 16 }}
        message="COA Berwujud dan Tidak Berwujud tidak boleh overlap (bukan induk/turunan satu sama lain, dan pohon leaf-nya tidak boleh beririsan)."
      />
      <Form layout="vertical" style={{ maxWidth: 520 }}>
        <Form.Item
          label="COA Inventaris Berwujud (induk L2–L4)"
          extra="Simpan parsial diizinkan; transaksi Berwujud hanya aktif setelah induk ini terisi."
        >
          <Select
            allowClear
            showSearch
            optionFilterProp="label"
            options={parentOptions}
            value={berwujudCoaId ?? undefined}
            placeholder="Pilih induk L2–L4"
            onChange={(v) => setBerwujudCoaId(v ?? null)}
            loading={loading}
          />
        </Form.Item>
        <Form.Item
          label="COA Inventaris Tidak Berwujud (induk L2–L4)"
          extra="Anak leaf (turunan L5) dipilih saat transaksi Inventaris."
        >
          <Select
            allowClear
            showSearch
            optionFilterProp="label"
            options={parentOptions}
            value={tidakBerwujudCoaId ?? undefined}
            placeholder="Pilih induk L2–L4"
            onChange={(v) => setTidakBerwujudCoaId(v ?? null)}
            loading={loading}
          />
        </Form.Item>
      </Form>
      <Space style={{ marginTop: 8 }}>
        <Button type="primary" loading={saving} onClick={() => void onSave()}>
          Simpan
        </Button>
      </Space>
    </div>
  )
}
