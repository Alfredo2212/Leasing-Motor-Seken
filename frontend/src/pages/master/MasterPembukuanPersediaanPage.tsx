import { useEffect, useState } from 'react'
import { Alert, App, Button, Form, Select, Space, Typography } from 'antd'
import {
  getMasterPembukuanPersediaan,
  listCoaParentsL2L4,
  updateMasterPembukuanPersediaan,
  type CoaNode,
  type MasterPembukuanPersediaan,
} from '../../api/masterPembukuan'

const { Paragraph } = Typography

/** Master Pembukuan — tab Persediaan: induk COA L2–L4 Kendaraan & Lainnya. */
export function MasterPembukuanPersediaanPage() {
  const { message } = App.useApp()
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [parents, setParents] = useState<CoaNode[]>([])
  const [data, setData] = useState<MasterPembukuanPersediaan | null>(null)
  const [kendaraanCoaId, setKendaraanCoaId] = useState<number | null>(null)
  const [lainnyaCoaId, setLainnyaCoaId] = useState<number | null>(null)

  useEffect(() => {
    let cancelled = false
    const load = async () => {
      setLoading(true)
      try {
        const [parentList, persediaan] = await Promise.all([
          listCoaParentsL2L4(),
          getMasterPembukuanPersediaan(),
        ])
        if (cancelled) return
        setParents(parentList)
        setData(persediaan)
        setKendaraanCoaId(persediaan.kendaraanCoaId)
        setLainnyaCoaId(persediaan.lainnyaCoaId)
      } catch (err) {
        if (!cancelled) {
          message.error(err instanceof Error ? err.message : 'Gagal memuat Master Persediaan')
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
      const res = await updateMasterPembukuanPersediaan({
        kendaraanCoaId,
        lainnyaCoaId,
      })
      setData(res.persediaan)
      setKendaraanCoaId(res.persediaan.kendaraanCoaId)
      setLainnyaCoaId(res.persediaan.lainnyaCoaId)
      message.success(res.message)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan Master Persediaan')
    } finally {
      setSaving(false)
    }
  }

  const bothLengkap = Boolean(data?.kendaraanLengkap && data?.lainnyaLengkap)

  return (
    <div>
      <Paragraph type="secondary">
        Pilih induk COA L2–L4 untuk Persediaan Kendaraan dan Lainnya. Saat create, pilihan Debet
        terbatas pada leaf di bawah induk yang sesuai jenis tab.
      </Paragraph>
      <Alert
        type={bothLengkap ? 'success' : 'warning'}
        showIcon
        style={{ marginBottom: 16 }}
        message={
          bothLengkap
            ? 'COA Persediaan lengkap — Kendaraan dan Lainnya sudah diatur.'
            : 'COA Persediaan belum lengkap — isi induk per jenis. Create jenis yang belum diatur akan ditolak: COA Belum diatur'
        }
      />
      <Alert
        type="info"
        showIcon
        style={{ marginBottom: 16 }}
        message="COA Kendaraan dan Lainnya tidak boleh overlap (bukan induk/turunan satu sama lain, dan pohon leaf-nya tidak boleh beririsan)."
      />
      <Form layout="vertical" style={{ maxWidth: 520 }}>
        <Form.Item
          label="COA Persediaan Kendaraan (induk L2–L4)"
          extra="Simpan parsial diizinkan; create Kendaraan hanya aktif setelah induk ini terisi."
        >
          <Select
            allowClear
            showSearch
            optionFilterProp="label"
            options={parentOptions}
            value={kendaraanCoaId ?? undefined}
            placeholder="Pilih induk L2–L4"
            onChange={(v) => setKendaraanCoaId(v ?? null)}
            loading={loading}
          />
        </Form.Item>
        <Form.Item
          label="COA Persediaan Lainnya (induk L2–L4)"
          extra="Anak leaf (turunan L5) dipilih saat create Persediaan."
        >
          <Select
            allowClear
            showSearch
            optionFilterProp="label"
            options={parentOptions}
            value={lainnyaCoaId ?? undefined}
            placeholder="Pilih induk L2–L4"
            onChange={(v) => setLainnyaCoaId(v ?? null)}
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
