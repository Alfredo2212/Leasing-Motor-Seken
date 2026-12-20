import { useEffect, useState } from 'react'
import {
  Alert,
  Button,
  Form,
  InputNumber,
  Select,
  Space,
  Table,
  Typography,
  App,
} from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { listCoaLeaves, type CoaNode } from '../../api/coa'
import {
  getKolektibilitas,
  getKolektibilitasPpka,
  updateKolektibilitas,
  updateKolektibilitasPpka,
  type KolekRow,
  type KolektibilitasPpka,
} from '../../api/parameter'
import styles from '../setting/SettingPage.module.css'

const { Title, Text } = Typography

const URUTAN = ['P-B-D', 'P-D-B', 'B-P-D', 'B-D-P', 'D-P-B', 'D-B-P'].map((v) => ({
  value: v,
  label: v,
}))

type PpkaFormValues = {
  coaAsetPencadanganId?: number | null
  coaBebanPencadanganId?: number | null
  coaPendapatanPemulihanId?: number | null
}

export function KolektibilitasPage() {
  const { message } = App.useApp()
  const [kolekRows, setKolekRows] = useState<KolekRow[]>([])
  const [ppka, setPpka] = useState<KolektibilitasPpka | null>(null)
  const [leaves, setLeaves] = useState<CoaNode[]>([])
  const [loading, setLoading] = useState(false)
  const [saving, setSaving] = useState(false)
  const [savingPpka, setSavingPpka] = useState(false)
  const [ppkaForm] = Form.useForm<PpkaFormValues>()

  const load = async () => {
    setLoading(true)
    try {
      const [kolek, mapping, leafList] = await Promise.all([
        getKolektibilitas(),
        getKolektibilitasPpka(),
        listCoaLeaves(),
      ])
      setKolekRows(kolek.rows)
      setPpka(mapping)
      setLeaves(leafList)
      ppkaForm.setFieldsValue({
        coaAsetPencadanganId: mapping.coaAsetPencadanganId,
        coaBebanPencadanganId: mapping.coaBebanPencadanganId,
        coaPendapatanPemulihanId: mapping.coaPendapatanPemulihanId,
      })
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

  const onSavePpka = async () => {
    const values = await ppkaForm.validateFields()
    setSavingPpka(true)
    try {
      const res = await updateKolektibilitasPpka({
        coaAsetPencadanganId: values.coaAsetPencadanganId ?? null,
        coaBebanPencadanganId: values.coaBebanPencadanganId ?? null,
        coaPendapatanPemulihanId: values.coaPendapatanPemulihanId ?? null,
      })
      setPpka(res.ppka)
      message.success(res.message)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal menyimpan mapping PPKA')
    } finally {
      setSavingPpka(false)
    }
  }

  const leafOptions = leaves
    .filter((l) => !l.khasanah)
    .map((l) => ({
      value: l.id,
      label: `${l.kode} — ${l.nama}`,
    }))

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
    <div className={styles.panel}>
      <Space direction="vertical" style={{ width: '100%' }} size="middle">
        <Text type="secondary">
          5 baris tetap KOL1–5. Band hari harus MECE menutup 0…∞ (KOL5 = ∞). Tidak bisa
          tambah/hapus baris. Mapping COA PPKA 3 leaf juga diatur di halaman ini.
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

        {ppka && (
          <Alert
            type={ppka.lengkap ? 'success' : 'warning'}
            showIcon
            message={
              ppka.lengkap
                ? 'Mapping PPKA lengkap — gate dropping boleh lanjut.'
                : 'Mapping PPKA belum lengkap — Ajukan Dropping akan ditolak: COA Belum diatur'
            }
          />
        )}

        <Title level={5} style={{ marginBottom: 0 }}>
          Mapping PPKA (fix)
        </Title>
        <Form form={ppkaForm} layout="vertical" style={{ maxWidth: 480 }}>
          <Form.Item name="coaAsetPencadanganId" label="COA Aset Pencadangan PPKA">
            <Select
              allowClear
              options={leafOptions}
              placeholder="Pilih leaf"
              showSearch
              optionFilterProp="label"
            />
          </Form.Item>
          <Form.Item name="coaBebanPencadanganId" label="COA Beban Pencadangan PPKA">
            <Select
              allowClear
              options={leafOptions}
              placeholder="Pilih leaf"
              showSearch
              optionFilterProp="label"
            />
          </Form.Item>
          <Form.Item name="coaPendapatanPemulihanId" label="COA Pendapatan Pemulihan PPKA">
            <Select
              allowClear
              options={leafOptions}
              placeholder="Pilih leaf"
              showSearch
              optionFilterProp="label"
            />
          </Form.Item>
          <Space>
            <Button type="primary" loading={savingPpka} onClick={() => void onSavePpka()}>
              Simpan PPKA
            </Button>
            <Text type="secondary">Boleh kosong sementara; gate drop wajib ketiga leaf.</Text>
          </Space>
        </Form>
      </Space>
    </div>
  )
}
