import { useEffect, useState } from 'react'
import {
  Button,
  Checkbox,
  Form,
  InputNumber,
  Select,
  Space,
  Table,
  Tabs,
  Typography,
  message,
} from 'antd'
import type { ColumnsType } from 'antd/es/table'
import {
  getAutoDebet,
  getHariLibur,
  getJto,
  getKolektibilitas,
  getPelunasan,
  updateAutoDebet,
  updateHariLibur,
  updateJto,
  updateKolektibilitas,
  updatePelunasan,
  type KolekRow,
} from '../api/parameter'

const { Title, Text, Paragraph } = Typography

const MODE_DENDA = [
  { value: 'SISA_PB', label: 'Denda tergantung sisa pokok + bunga' },
  { value: 'FULL_SAMPAI_SALAH_SATU_NOL', label: 'Denda full sampai pokok/bunga 0' },
  { value: 'FULL_SAMPAI_KEDUANYA_NOL', label: 'Denda full sampai pokok & bunga 0' },
]

const MODE_JTO = [
  { value: 'HITUNG_LIBUR_NORMAL', label: 'Hitung tunggak di hari libur' },
  { value: 'WADAH_TUNGGAK_LIBUR', label: 'Wadah hari tunggak libur' },
]

const MODE_BUNGA = [
  { value: 'BUNGA_SAMPAI_JTO_LEWAT', label: 'Mode 1 — bunga sampai JTO terakhir yang sudah lewat' },
  { value: 'BUNGA_SAMPAI_AKHIR_KONTRAK', label: 'Mode 2 — bunga sampai akhir kontrak' },
  { value: 'BUNGA_PROPORSIONAL', label: 'Mode 3 — bunga proporsional (periode berjalan)' },
]

const URUTAN = ['P-B-D', 'P-D-B', 'B-P-D', 'B-D-P', 'D-P-B', 'D-B-P'].map((v) => ({
  value: v,
  label: v,
}))

const HARI_MINGGU = [
  { value: 1, label: 'Senin' },
  { value: 2, label: 'Selasa' },
  { value: 3, label: 'Rabu' },
  { value: 4, label: 'Kamis' },
  { value: 5, label: 'Jumat' },
  { value: 6, label: 'Sabtu' },
  { value: 7, label: 'Minggu' },
]

export function ParameterPage() {
  const [autoForm] = Form.useForm()
  const [jtoForm] = Form.useForm()
  const [liburForm] = Form.useForm()
  const [pelunasanForm] = Form.useForm()
  const [kolekRows, setKolekRows] = useState<KolekRow[]>([])
  const [saving, setSaving] = useState(false)

  const loadAll = async () => {
    try {
      const [auto, jto, libur, kolek, pelunasan] = await Promise.all([
        getAutoDebet(),
        getJto(),
        getHariLibur(),
        getKolektibilitas(),
        getPelunasan(),
      ])
      autoForm.setFieldsValue(auto)
      jtoForm.setFieldsValue(jto)
      liburForm.setFieldsValue({
        liburFixDays: libur.liburFixDays,
        liburTambahan: libur.liburTambahan ?? [],
        hariMasukOverride: libur.hariMasukOverride ?? [],
      })
      setKolekRows(kolek.rows)
      pelunasanForm.setFieldsValue(pelunasan)
    } catch (err) {
      message.error(err instanceof Error ? err.message : 'Gagal memuat parameter')
    }
  }

  useEffect(() => {
    void loadAll()
  }, [])

  const saveAuto = async () => {
    try {
      const values = await autoForm.validateFields()
      setSaving(true)
      const result = await updateAutoDebet(values)
      message.success(result.message)
      autoForm.setFieldsValue(result.data)
    } catch (err) {
      if (err instanceof Error) message.error(err.message)
    } finally {
      setSaving(false)
    }
  }

  const saveJto = async () => {
    try {
      const values = await jtoForm.validateFields()
      setSaving(true)
      const result = await updateJto(values)
      message.success(result.message)
      jtoForm.setFieldsValue(result.data)
    } catch (err) {
      if (err instanceof Error) message.error(err.message)
    } finally {
      setSaving(false)
    }
  }

  const saveLibur = async () => {
    try {
      const values = await liburForm.validateFields()
      setSaving(true)
      const result = await updateHariLibur({
        liburFixDays: values.liburFixDays ?? [],
        liburTambahan: values.liburTambahan ?? [],
        hariMasukOverride: values.hariMasukOverride ?? [],
      })
      message.success(result.message)
      liburForm.setFieldsValue({
        liburFixDays: result.data.liburFixDays,
        liburTambahan: result.data.liburTambahan,
        hariMasukOverride: result.data.hariMasukOverride,
      })
    } catch (err) {
      if (err instanceof Error) message.error(err.message)
    } finally {
      setSaving(false)
    }
  }

  const saveKolek = async () => {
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

  const savePelunasan = async () => {
    try {
      const values = await pelunasanForm.validateFields()
      setSaving(true)
      const result = await updatePelunasan(values)
      message.success(result.message)
      pelunasanForm.setFieldsValue(result.data)
    } catch (err) {
      if (err instanceof Error) message.error(err.message)
    } finally {
      setSaving(false)
    }
  }

  const updateKolekCell = (kol: number, patch: Partial<KolekRow>) => {
    setKolekRows((prev) => prev.map((r) => (r.kol === kol ? { ...r, ...patch } : r)))
  }

  const kolekColumns: ColumnsType<KolekRow> = [
    { title: 'KOL', dataIndex: 'kol', width: 70 },
    {
      title: 'Hari min',
      dataIndex: 'hariMin',
      width: 110,
      render: (_, row) => (
        <InputNumber
          min={0}
          value={row.hariMin}
          onChange={(v) => updateKolekCell(row.kol, { hariMin: Number(v ?? 0) })}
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
    <div>
      <Title level={3} style={{ marginTop: 0 }}>
        Master — Parameter
      </Title>
      <Paragraph type="secondary">
        Pengaturan global: Auto Debet, JTO, Hari Libur, Kolektibilitas, dan Pelunasan Dipercepat.
        Engine EOD skeleton ada di Pembukuan → EOD (Section 4B.1); auto debet/tunggak menyusul.
      </Paragraph>

      <Tabs
        items={[
          {
            key: 'auto-debet',
            label: 'Auto Debet',
            children: (
              <Form form={autoForm} layout="vertical" style={{ maxWidth: 520 }}>
                <Form.Item
                  name="threshDendaPct"
                  label="% Thresh denda (per hari)"
                  rules={[{ required: true, message: 'Thresh denda wajib diisi' }]}
                >
                  <InputNumber min={0} step={0.1} style={{ width: '100%' }} />
                </Form.Item>
                <Form.Item
                  name="modeDenda"
                  label="Mode denda"
                  rules={[{ required: true, message: 'Mode denda wajib diisi' }]}
                >
                  <Select options={MODE_DENDA} />
                </Form.Item>
                <Text type="secondary">
                  Urutan pemotongan P/B/D diatur di tab Kolektibilitas.
                </Text>
                <div style={{ marginTop: 16 }}>
                  <Button type="primary" loading={saving} onClick={() => void saveAuto()}>
                    Simpan Auto Debet
                  </Button>
                </div>
              </Form>
            ),
          },
          {
            key: 'jto',
            label: 'JTO',
            children: (
              <Form form={jtoForm} layout="vertical" style={{ maxWidth: 520 }}>
                <Form.Item
                  name="modeJto"
                  label="Mode JTO"
                  rules={[{ required: true, message: 'Mode JTO wajib diisi' }]}
                >
                  <Select options={MODE_JTO} />
                </Form.Item>
                <Text type="secondary">
                  Default seed: HITUNG_LIBUR_NORMAL. Ganti mode diblok jika masih ada hari tunggak
                  libur (hook siap; data angsuran belum ada).
                </Text>
                <div style={{ marginTop: 16 }}>
                  <Button type="primary" loading={saving} onClick={() => void saveJto()}>
                    Simpan JTO
                  </Button>
                </div>
              </Form>
            ),
          },
          {
            key: 'hari-libur',
            label: 'Hari Libur',
            children: (
              <Form form={liburForm} layout="vertical" style={{ maxWidth: 640 }}>
                <Form.Item name="liburFixDays" label="Libur fix (pola minggu)">
                  <Checkbox.Group options={HARI_MINGGU} />
                </Form.Item>
                <Form.Item
                  name="liburTambahan"
                  label="Libur tambahan"
                  extra="Ketik tanggal YYYY-MM-DD lalu Enter (bisa banyak)."
                >
                  <Select mode="tags" tokenSeparators={[',']} placeholder="contoh 2026-03-01" />
                </Form.Item>
                <Form.Item
                  name="hariMasukOverride"
                  label="Hari masuk override"
                  extra="Tanggal yang biasanya libur fix tetap masuk kerja."
                >
                  <Select mode="tags" tokenSeparators={[',']} placeholder="contoh 2026-08-08" />
                </Form.Item>
                <Button type="primary" loading={saving} onClick={() => void saveLibur()}>
                  Simpan Hari Libur
                </Button>
              </Form>
            ),
          },
          {
            key: 'kolek',
            label: 'Kolektibilitas',
            children: (
              <Space direction="vertical" style={{ width: '100%' }} size="middle">
                <Text type="secondary">
                  5 baris tetap KOL1–5. Band hari harus MECE menutup 0…∞ (KOL5 = ∞). Tidak bisa
                  tambah/hapus baris.
                </Text>
                <Table
                  rowKey="kol"
                  pagination={false}
                  dataSource={kolekRows}
                  columns={kolekColumns}
                  size="small"
                />
                <Button type="primary" loading={saving} onClick={() => void saveKolek()}>
                  Simpan Kolektibilitas
                </Button>
              </Space>
            ),
          },
          {
            key: 'pelunasan',
            label: 'Pelunasan Dipercepat',
            children: (
              <Form form={pelunasanForm} layout="vertical" style={{ maxWidth: 560 }}>
                <Form.Item
                  name="modeBunga"
                  label="Mode bunga"
                  rules={[{ required: true, message: 'Mode bunga wajib diisi' }]}
                >
                  <Select options={MODE_BUNGA} />
                </Form.Item>
                <Form.Item
                  name="penaltyPctDefault"
                  label="Penalty % default"
                  rules={[{ required: true, message: 'Penalty % wajib diisi' }]}
                  extra="Label UI: penalty (bukan fee)."
                >
                  <InputNumber min={0} step={0.1} style={{ width: '100%' }} />
                </Form.Item>
                <Button type="primary" loading={saving} onClick={() => void savePelunasan()}>
                  Simpan Pelunasan
                </Button>
              </Form>
            ),
          },
        ]}
      />
    </div>
  )
}
