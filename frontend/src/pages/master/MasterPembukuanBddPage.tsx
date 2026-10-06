import { useEffect, useState } from 'react'
import { Alert, App, Button, Form, Select, Space, Typography } from 'antd'
import {
  getMasterPembukuanBdd,
  listCoaParentsL2L4,
  updateMasterPembukuanBdd,
  type CoaNode,
  type MasterPembukuanBdd,
} from '../../api/masterPembukuan'

const { Paragraph } = Typography

/** Master Pembukuan — tab BDD: induk COA L2–L4. */
export function MasterPembukuanBddPage() {
  const { message } = App.useApp()
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [parents, setParents] = useState<CoaNode[]>([])
  const [data, setData] = useState<MasterPembukuanBdd | null>(null)
  const [bddCoaId, setBddCoaId] = useState<number | null>(null)

  useEffect(() => {
    let cancelled = false
    const load = async () => {
      setLoading(true)
      try {
        const [parentList, bdd] = await Promise.all([
          listCoaParentsL2L4(),
          getMasterPembukuanBdd(),
        ])
        if (cancelled) return
        setParents(parentList)
        setData(bdd)
        setBddCoaId(bdd.bddCoaId)
      } catch (err) {
        if (!cancelled) {
          message.error(err instanceof Error ? err.message : 'Gagal memuat Master BDD')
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
      const res = await updateMasterPembukuanBdd({ bddCoaId })
      setData(res.bdd)
      setBddCoaId(res.bdd.bddCoaId)
      message.success(res.message)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan Master BDD')
    } finally {
      setSaving(false)
    }
  }

  return (
    <div>
      <Paragraph type="secondary">
        Pilih induk COA L2–L4 untuk BDD. Saat transaksi, pilihan Debet Pair 1 terbatas pada leaf di
        bawah induk ini. Mode amortisasi: Amor flat.
      </Paragraph>
      <Alert
        type={data?.lengkap ? 'success' : 'warning'}
        showIcon
        style={{ marginBottom: 16 }}
        message={
          data?.lengkap
            ? 'COA BDD lengkap — transaksi BDD memakai leaf di bawah induk yang dipilih.'
            : 'COA BDD belum diatur — transaksi BDD akan ditolak: COA Belum diatur'
        }
      />
      <Form layout="vertical" style={{ maxWidth: 520 }}>
        <Form.Item
          label="COA BDD (induk L2–L4)"
          extra="Anak leaf (turunan L5) dipilih saat transaksi BDD."
        >
          <Select
            allowClear
            showSearch
            optionFilterProp="label"
            options={parentOptions}
            value={bddCoaId ?? undefined}
            placeholder="Pilih induk L2–L4"
            onChange={(v) => setBddCoaId(v ?? null)}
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
